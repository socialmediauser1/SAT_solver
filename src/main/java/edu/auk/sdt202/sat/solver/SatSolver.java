package edu.auk.sdt202.sat.solver;

import edu.auk.sdt202.sat.core.CnfFormula;


public interface SatSolver {
    SatResult solve(CnfFormula formula);
}
