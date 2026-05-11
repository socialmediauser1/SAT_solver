package edu.auk.sdt202.sat.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;


public final class CnfFormula {

    private final List<Clause> clauses;
    private int numVariables;

    public CnfFormula(int numVariables) {
        this.numVariables = numVariables;
        this.clauses = new ArrayList<>();
    }

    public void addClause(Clause clause) {
        clauses.add(clause);
    }

    
    public void addClause(int... signedInts) {
        addClause(Clause.of(signedInts));
    }

    public List<Clause> clauses() { return Collections.unmodifiableList(clauses); }

    public int numVariables() { return numVariables; }

    
    public int allocateVariable() {
        return ++numVariables;
    }

    @Override
    public String toString() {
        return clauses.stream().map(Clause::toString).collect(Collectors.joining(" ∧ "));
    }
}
