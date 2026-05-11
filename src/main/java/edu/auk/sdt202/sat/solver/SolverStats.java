package edu.auk.sdt202.sat.solver;


public final class SolverStats {

    private long decisions;
    private long propagations;
    private long pureLiteralAssignments;
    private long conflicts;
    private long learnedClauses;
    private long backtracks;
    private long elapsedMillis;

    public void incDecisions()              { decisions++; }
    public void incPropagations()           { propagations++; }
    public void incPureLiterals()           { pureLiteralAssignments++; }
    public void incConflicts()              { conflicts++; }
    public void incLearnedClauses()         { learnedClauses++; }
    public void incBacktracks()             { backtracks++; }

    public long decisions()                 { return decisions; }
    public long propagations()              { return propagations; }
    public long pureLiteralAssignments()    { return pureLiteralAssignments; }
    public long conflicts()                 { return conflicts; }
    public long learnedClauses()            { return learnedClauses; }
    public long backtracks()                { return backtracks; }
    public long elapsedMillis()             { return elapsedMillis; }

    public void setElapsedMillis(long ms)   { elapsedMillis = ms; }

    @Override
    public String toString() {
        return String.format(
            "decisions=%d  propagations=%d  pureLiterals=%d  conflicts=%d  learned=%d  backtracks=%d  time=%dms",
            decisions, propagations, pureLiteralAssignments, conflicts, learnedClauses, backtracks, elapsedMillis);
    }
}
