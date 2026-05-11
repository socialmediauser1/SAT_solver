package edu.auk.sdt202.sat.solver;

import edu.auk.sdt202.sat.core.Assignment;


public final class SatResult {

    public enum Status { SAT, UNSAT }

    private final Status status;
    private final Assignment model;
    private final SolverStats stats;

    private SatResult(Status status, Assignment model, SolverStats stats) {
        this.status = status;
        this.model = model;
        this.stats = stats;
    }

    public static SatResult sat(Assignment model, SolverStats stats) {
        return new SatResult(Status.SAT, model, stats);
    }

    public static SatResult unsat(SolverStats stats) {
        return new SatResult(Status.UNSAT, null, stats);
    }

    public boolean isSat()          { return status == Status.SAT; }
    public Status status()          { return status; }
    
    public Assignment model()       { return model; }
    public SolverStats stats()      { return stats; }
}
