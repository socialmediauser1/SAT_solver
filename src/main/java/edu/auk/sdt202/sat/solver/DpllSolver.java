package edu.auk.sdt202.sat.solver;

import edu.auk.sdt202.sat.core.Assignment;
import edu.auk.sdt202.sat.core.Clause;
import edu.auk.sdt202.sat.core.CnfFormula;
import edu.auk.sdt202.sat.core.Literal;

import java.util.HashMap;
import java.util.Map;

import static edu.auk.sdt202.sat.solver.SolverStepListener.EventType.*;


public class DpllSolver implements SatSolver {

    private final SolverStepListener listener;

    public DpllSolver() { this(null); }

    public DpllSolver(SolverStepListener listener) { this.listener = listener; }

    @Override
    public SatResult solve(CnfFormula formula) {
        SolverStats stats = new SolverStats();
        long start = System.currentTimeMillis();
        Assignment assignment = new Assignment(formula.numVariables());
        boolean sat = dpll(formula, assignment, stats);
        stats.setElapsedMillis(System.currentTimeMillis() - start);
        return sat ? SatResult.sat(assignment, stats) : SatResult.unsat(stats);
    }

    private boolean dpll(CnfFormula formula, Assignment a, SolverStats stats) {
        if (listener != null && listener.isCancelled()) return false;

        
        boolean propagated = true;
        while (propagated) {
            propagated = false;
            for (Clause clause : formula.clauses()) {
                ClauseStatus cs = evaluateClause(clause, a);
                if (cs == ClauseStatus.FALSIFIED) {
                    emit(CONFLICT, -1, null);
                    return false;
                }
                if (cs == ClauseStatus.UNIT) {
                    Literal unit = unitLiteral(clause, a);
                    boolean val = !unit.negated();
                    a.assign(unit.variable(), val);
                    emit(PROPAGATION, unit.variable(), val);
                    stats.incPropagations();
                    propagated = true;
                    break;
                }
            }
        }

        boolean allSat = true;
        for (Clause clause : formula.clauses()) {
            ClauseStatus cs = evaluateClause(clause, a);
            if (cs == ClauseStatus.FALSIFIED) { emit(CONFLICT, -1, null); return false; }
            if (cs != ClauseStatus.SATISFIED)  allSat = false;
        }
        if (allSat) return true;

        pureElimination(formula, a, stats);

        allSat = true;
        for (Clause clause : formula.clauses()) {
            ClauseStatus cs = evaluateClause(clause, a);
            if (cs == ClauseStatus.FALSIFIED) { emit(CONFLICT, -1, null); return false; }
            if (cs != ClauseStatus.SATISFIED)  allSat = false;
        }
        if (allSat) return true;

        int branchVar = pickBranchVariable(formula, a);
        if (branchVar == -1) return true;

        stats.incDecisions();

        
        emit(DECISION, branchVar, true);
        Assignment trueSnap = a.copy();
        trueSnap.assign(branchVar, true);
        if (dpll(formula, trueSnap, stats)) { copyInto(trueSnap, a); return true; }

        stats.incBacktracks();
        emit(BACKTRACK, 1, null);

        
        emit(DECISION, branchVar, false);
        Assignment falseSnap = a.copy();
        falseSnap.assign(branchVar, false);
        if (dpll(formula, falseSnap, stats)) { copyInto(falseSnap, a); return true; }

        emit(BACKTRACK, 1, null);
        return false;
    }

    private void pureElimination(CnfFormula formula, Assignment a, SolverStats stats) {
        Map<Integer, Boolean> polarity = new HashMap<>();
        Map<Integer, Boolean> mixed   = new HashMap<>();

        for (Clause clause : formula.clauses()) {
            if (evaluateClause(clause, a) == ClauseStatus.SATISFIED) continue;
            for (Literal lit : clause.literals()) {
                if (a.isAssigned(lit.variable()) || mixed.containsKey(lit.variable())) continue;
                Boolean seen = polarity.get(lit.variable());
                if (seen == null) {
                    polarity.put(lit.variable(), !lit.negated());
                } else if (seen != !lit.negated()) {
                    polarity.remove(lit.variable());
                    mixed.put(lit.variable(), true);
                }
            }
        }

        for (Map.Entry<Integer, Boolean> e : polarity.entrySet()) {
            if (!a.isAssigned(e.getKey())) {
                a.assign(e.getKey(), e.getValue());
                emit(PURE_LITERAL, e.getKey(), e.getValue());
                stats.incPureLiterals();
            }
        }
    }

    private int pickBranchVariable(CnfFormula formula, Assignment a) {
        Map<Integer, Integer> freq = new HashMap<>();
        for (Clause clause : formula.clauses()) {
            if (evaluateClause(clause, a) == ClauseStatus.SATISFIED) continue;
            for (Literal lit : clause.literals())
                if (!a.isAssigned(lit.variable())) freq.merge(lit.variable(), 1, Integer::sum);
        }
        return freq.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(-1);
    }

    private Literal unitLiteral(Clause clause, Assignment a) {
        for (Literal lit : clause.literals())
            if (!a.isAssigned(lit.variable())) return lit;
        throw new IllegalStateException("No unassigned literal in unit clause");
    }

    private void copyInto(Assignment src, Assignment dst) {
        for (int v = 1; v <= src.size(); v++)
            if (src.isAssigned(v)) dst.assign(v, src.value(v));
    }

    private void emit(SolverStepListener.EventType type, int variable, Boolean value) {
        if (listener != null) listener.onStep(type, variable, value);
    }

    ClauseStatus evaluateClause(Clause clause, Assignment a) {
        int unassigned = 0;
        for (Literal lit : clause.literals()) {
            Boolean val = a.evaluate(lit);
            if (val == null) { unassigned++; }
            else if (val)    { return ClauseStatus.SATISFIED; }
        }
        if (unassigned == 0) return ClauseStatus.FALSIFIED;
        if (unassigned == 1) return ClauseStatus.UNIT;
        return ClauseStatus.UNDECIDED;
    }

    enum ClauseStatus { SATISFIED, FALSIFIED, UNIT, UNDECIDED }
}
