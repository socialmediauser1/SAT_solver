package edu.auk.sdt202.sat.core;


public final class Assignment {

    private final Boolean[] values;

    public Assignment(int numVariables) {
        this.values = new Boolean[numVariables + 1];
    }

    private Assignment(Boolean[] values) {
        this.values = values.clone();
    }

    
    public void assign(int variable, boolean value) {
        values[variable] = value;
    }

    
    public void unassign(int variable) {
        values[variable] = null;
    }

    
    public boolean isAssigned(int variable) {
        return values[variable] != null;
    }

    

    public boolean value(int variable) {
        if (values[variable] == null)
            throw new IllegalStateException("Variable " + variable + " is not assigned");
        return values[variable];
    }

    
    public Boolean evaluate(Literal lit) {
        if (!isAssigned(lit.variable())) return null;
        boolean v = value(lit.variable());
        return lit.negated() ? !v : v;
    }

    
    public Assignment copy() {
        return new Assignment(values);
    }

    public int size() { return values.length - 1; }
}
