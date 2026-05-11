package edu.auk.sdt202.sat.solver;

import edu.auk.sdt202.sat.core.Assignment;
import edu.auk.sdt202.sat.core.Clause;
import edu.auk.sdt202.sat.core.CnfFormula;
import edu.auk.sdt202.sat.core.Literal;

import java.util.*;

import static edu.auk.sdt202.sat.solver.SolverStepListener.EventType.*;


public class CdclSolver implements SatSolver {

    private static final double DECAY = 0.95;
    private static final double BUMP  = 1.0;

    private final SolverStepListener listener;

    public CdclSolver() { this(null); }

    public CdclSolver(SolverStepListener listener) { this.listener = listener; }

    private void emit(SolverStepListener.EventType type, int variable, Boolean value) {
        if (listener != null) listener.onStep(type, variable, value);
    }

    private final List<Clause> learnedClauses = new ArrayList<>();
    private double[] activity;
    private double activityIncrement = BUMP;

    
    private final List<Literal> trail = new ArrayList<>();
    
    private int[] level;
    
    private int[] antecedent;
    private int currentLevel;

    @Override
    public SatResult solve(CnfFormula formula) {
        SolverStats stats = new SolverStats();
        long start = System.currentTimeMillis();

        int n = formula.numVariables();
        Assignment a = new Assignment(n);
        activity = new double[n + 1];
        level = new int[n + 1];
        antecedent = new int[n + 1];
        Arrays.fill(antecedent, -1);
        currentLevel = 0;

        learnedClauses.clear();
        trail.clear();

        
        List<Clause> allClauses = new ArrayList<>(formula.clauses());

        int lubyIndex = 0;
        int restartLimit = luby(lubyIndex) * 100;
        int conflictsSinceRestart = 0;

        
        int conflict = unitPropagate(allClauses, a, -1);
        if (conflict != -1) {
            stats.setElapsedMillis(System.currentTimeMillis() - start);
            return SatResult.unsat(stats);
        }

        while (true) {
            if (listener != null && listener.isCancelled()) {
                stats.setElapsedMillis(System.currentTimeMillis() - start);
                return SatResult.unsat(stats);
            }

            int branchVar = pickBranchVsids(n, a);
            if (branchVar == -1) {
                stats.setElapsedMillis(System.currentTimeMillis() - start);
                return allClausesSatisfied(allClauses, a)
                        ? SatResult.sat(a, stats)
                        : SatResult.unsat(stats);
            }

            
            currentLevel++;
            stats.incDecisions();
            decide(branchVar, true, a);

            while (true) {
                if (listener != null && listener.isCancelled()) {
                    stats.setElapsedMillis(System.currentTimeMillis() - start);
                    return SatResult.unsat(stats);
                }

                int conflictIdx = unitPropagate(allClauses, a, -1);
                if (conflictIdx == -1) break; 

                emit(CONFLICT, -1, null);
                stats.incConflicts();
                conflictsSinceRestart++;

                if (currentLevel == 0) {
                    stats.setElapsedMillis(System.currentTimeMillis() - start);
                    return SatResult.unsat(stats);
                }

                Clause learned = analyzeConflict(allClauses, a, conflictIdx);
                int assertionLevel = computeAssertionLevel(learned, a);

                learnedClauses.add(learned);
                allClauses.add(learned);
                stats.incLearnedClauses();
                emit(LEARN_CLAUSE, -1, null);

                bumpActivity(learned);
                decayActivity();

                int levelsToPop = currentLevel - assertionLevel;
                emit(BACKTRACK, levelsToPop, null);
                backjump(assertionLevel, a);
                stats.incBacktracks();

                
                Literal unit = unitLiteralAt(learned, a);
                if (unit != null) {
                    int clauseIdx = allClauses.size() - 1;
                    if (!assignLiteral(unit, a, clauseIdx)) {
                        stats.setElapsedMillis(System.currentTimeMillis() - start);
                        return SatResult.unsat(stats);
                    }
                    stats.incPropagations();
                }

                
                if (conflictsSinceRestart >= restartLimit) {
                    if (currentLevel > 0) emit(BACKTRACK, currentLevel, null);
                    conflictsSinceRestart = 0;
                    lubyIndex++;
                    restartLimit = luby(lubyIndex) * 100;
                    backjump(0, a);
                }
            }
        }
    }

    
    private int unitPropagate(List<Clause> clauses, Assignment a, @SuppressWarnings("unused") int hint) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int i = 0; i < clauses.size(); i++) {
                Clause c = clauses.get(i);
                int unassigned = 0;
                Literal unitLit = null;
                boolean satisfied = false;

                for (Literal lit : c.literals()) {
                    Boolean val = a.evaluate(lit);
                    if (Boolean.TRUE.equals(val)) { satisfied = true; break; }
                    if (val == null) { unassigned++; unitLit = lit; }
                }

                if (satisfied) continue;
                if (unassigned == 0) return i; 
                if (unassigned == 1) {
                    if (!assignLiteral(unitLit, a, i)) return i;
                    changed = true;
                }
            }
        }
        return -1;
    }

    private void decide(int variable, boolean value, Assignment a) {
        a.assign(variable, value);
        level[variable] = currentLevel;
        antecedent[variable] = -1;
        trail.add(value ? Literal.pos(variable) : Literal.neg(variable));
        emit(DECISION, variable, value);
    }

    private boolean assignLiteral(Literal lit, Assignment a, int clauseIdx) {
        boolean val = !lit.negated();
        if (a.isAssigned(lit.variable())) {
            return a.value(lit.variable()) == val;
        }
        a.assign(lit.variable(), val);
        level[lit.variable()] = currentLevel;
        antecedent[lit.variable()] = clauseIdx;
        trail.add(val ? Literal.pos(lit.variable()) : Literal.neg(lit.variable()));
        emit(PROPAGATION, lit.variable(), val);
        return true;
    }

    

    private Clause analyzeConflict(List<Clause> clauses, Assignment a, int conflictIdx) {
        Set<Literal> conflictSet = new HashSet<>(clauses.get(conflictIdx).literals());

        
        for (int i = trail.size() - 1; i >= 0; i--) {
            Literal trailLit = trail.get(i);
            if (level[trailLit.variable()] < currentLevel) break;

            int atCurrent = (int) conflictSet.stream()
                    .filter(l -> level[l.variable()] == currentLevel)
                    .count();
            if (atCurrent <= 1) break;

            
            Literal inSet = findInSet(conflictSet, trailLit.variable());
            if (inSet == null) continue;

            int ante = antecedent[trailLit.variable()];
            if (ante == -1) continue;

            conflictSet.remove(inSet);
            for (Literal l : clauses.get(ante).literals()) {
                if (l.variable() != trailLit.variable()) conflictSet.add(l);
            }
        }

        return new Clause(new ArrayList<>(conflictSet));
    }

    private Literal findInSet(Set<Literal> set, int variable) {
        for (Literal l : set) {
            if (l.variable() == variable) return l;
        }
        return null;
    }

    private int computeAssertionLevel(Clause learned, Assignment a) {
        int max1 = 0, max2 = 0;
        for (Literal lit : learned.literals()) {
            int lv = level[lit.variable()];
            if (lv > max1) { max2 = max1; max1 = lv; }
            else if (lv > max2) { max2 = lv; }
        }
        return max2;
    }

    private void backjump(int targetLevel, Assignment a) {
        for (int i = trail.size() - 1; i >= 0; i--) {
            Literal lit = trail.get(i);
            if (level[lit.variable()] <= targetLevel) break;
            a.unassign(lit.variable());
            level[lit.variable()] = 0;
            antecedent[lit.variable()] = -1;
            trail.remove(i);
        }
        currentLevel = targetLevel;
    }

    private Literal unitLiteralAt(Clause clause, Assignment a) {
        Literal unit = null;
        for (Literal lit : clause.literals()) {
            Boolean value = a.evaluate(lit);
            if (Boolean.TRUE.equals(value)) return null;
            if (value == null) {
                if (unit != null) return null;
                unit = lit;
            }
        }
        return unit;
    }

    private boolean allClausesSatisfied(List<Clause> clauses, Assignment a) {
        for (Clause clause : clauses) {
            boolean satisfied = false;
            for (Literal lit : clause.literals()) {
                if (Boolean.TRUE.equals(a.evaluate(lit))) {
                    satisfied = true;
                    break;
                }
            }
            if (!satisfied) return false;
        }
        return true;
    }

    
    private int pickBranchVsids(int n, Assignment a) {
        int best = -1;
        double bestAct = -1;
        for (int v = 1; v <= n; v++) {
            if (!a.isAssigned(v) && activity[v] > bestAct) {
                bestAct = activity[v];
                best = v;
            }
        }
        return best;
    }

    private void bumpActivity(Clause learned) {
        for (Literal lit : learned.literals()) {
            activity[lit.variable()] += activityIncrement;
        }
    }

    private void decayActivity() {
        activityIncrement /= DECAY;
        
        if (activityIncrement > 1e100) {
            for (int i = 0; i < activity.length; i++) activity[i] *= 1e-100;
            activityIncrement *= 1e-100;
        }
    }

    
    private static int luby(int i) {
        int size = 1, seq = 0;
        while (size < i + 1) { seq++; size = 2 * size + 1; }
        while (size != i + 1) {
            size = (size - 1) / 2;
            seq--;
            i = i % (size + 1);
        }
        return 1 << seq;
    }
}
