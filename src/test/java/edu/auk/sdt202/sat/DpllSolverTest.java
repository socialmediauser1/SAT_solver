package edu.auk.sdt202.sat;

import edu.auk.sdt202.sat.core.Assignment;
import edu.auk.sdt202.sat.core.Clause;
import edu.auk.sdt202.sat.core.CnfFormula;
import edu.auk.sdt202.sat.core.Literal;
import edu.auk.sdt202.sat.solver.DpllSolver;
import edu.auk.sdt202.sat.solver.SatResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class DpllSolverTest {

    private final DpllSolver solver = new DpllSolver();

    @Test
    void emptyFormula_isSat() {
        SatResult r = solver.solve(new CnfFormula(0));
        assertTrue(r.isSat());
    }

    @Test
    void singleEmptyClause_isUnsat() {
        CnfFormula f = new CnfFormula(1);
        f.addClause(new Clause(List.of()));
        assertFalse(solver.solve(f).isSat());
    }

    @Test
    void unitClause_isSatWithCorrectModel() {
        CnfFormula f = new CnfFormula(1);
        f.addClause(1);
        SatResult r = solver.solve(f);
        assertTrue(r.isSat());
        assertTrue(r.model().value(1));
    }

    @Test
    void contradictoryUnitClauses_isUnsat() {
        CnfFormula f = new CnfFormula(1);
        f.addClause(1);
        f.addClause(-1);
        assertFalse(solver.solve(f).isSat());
    }

    @Test
    void threeClauseFormula_isSatAndModelSatisfies() {
        
        CnfFormula f = new CnfFormula(2);
        f.addClause(1, 2);
        f.addClause(-1, 2);
        f.addClause(1, -2);
        SatResult r = solver.solve(f);
        assertTrue(r.isSat());
        assertTrue(satisfies(r.model(), f));
    }

    @Test
    void pigeonhole3Into2_isUnsat() {
        
        CnfFormula f = pigeonhole(3, 2);
        assertFalse(solver.solve(f).isSat());
    }

    @Test
    void randomSmall3Sat_modelSatisfiesWhenSat() {
        Random rng = new Random(42);
        for (int trial = 0; trial < 20; trial++) {
            int n = 5 + rng.nextInt(6); 
            int m = n + rng.nextInt(n * 2);
            CnfFormula f = randomFormula(n, m, rng);
            SatResult r = solver.solve(f);
            if (r.isSat()) {
                assertTrue(satisfies(r.model(), f), "Model must satisfy formula");
            } else {
                assertTrue(bruteForceUnsat(n, f), "DPLL said UNSAT but brute force found a model");
            }
        }
    }

    

    static boolean satisfies(Assignment model, CnfFormula formula) {
        for (Clause clause : formula.clauses()) {
            boolean clauseSat = false;
            for (Literal lit : clause.literals()) {
                if (model.isAssigned(lit.variable())) {
                    boolean v = model.value(lit.variable());
                    if (!lit.negated() && v || lit.negated() && !v) { clauseSat = true; break; }
                }
            }
            if (!clauseSat) return false;
        }
        return true;
    }

    static boolean bruteForceUnsat(int n, CnfFormula formula) {
        for (int mask = 0; mask < (1 << n); mask++) {
            Assignment a = new Assignment(n);
            for (int v = 1; v <= n; v++) a.assign(v, ((mask >> (v - 1)) & 1) == 1);
            if (satisfies(a, formula)) return false;
        }
        return true;
    }

    static CnfFormula randomFormula(int n, int m, Random rng) {
        CnfFormula f = new CnfFormula(n);
        for (int i = 0; i < m; i++) {
            int[] lits = new int[3];
            for (int k = 0; k < 3; k++) {
                int v = rng.nextInt(n) + 1;
                lits[k] = rng.nextBoolean() ? v : -v;
            }
            f.addClause(lits);
        }
        return f;
    }

    
    static CnfFormula pigeonhole(int P, int H) {
        
        int n = P * H;
        CnfFormula f = new CnfFormula(n);

        
        for (int i = 1; i <= P; i++) {
            int[] lits = new int[H];
            for (int j = 1; j <= H; j++) lits[j - 1] = (i - 1) * H + j;
            f.addClause(lits);
        }

        
        for (int j = 1; j <= H; j++) {
            for (int i = 1; i <= P; i++) {
                for (int ip = i + 1; ip <= P; ip++) {
                    f.addClause(-((i - 1) * H + j), -((ip - 1) * H + j));
                }
            }
        }

        return f;
    }
}
