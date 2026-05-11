package edu.auk.sdt202.sat.core;

import java.util.Objects;


public final class Literal {

    private final int variable;
    private final boolean negated;

    private Literal(int variable, boolean negated) {
        if (variable <= 0) throw new IllegalArgumentException("Variable must be >= 1, got: " + variable);
        this.variable = variable;
        this.negated = negated;
    }

    

    public static Literal of(int signedInt) {
        if (signedInt == 0) throw new IllegalArgumentException("0 is not a valid literal");
        return new Literal(Math.abs(signedInt), signedInt < 0);
    }

    
    public static Literal pos(int variable) {
        return new Literal(variable, false);
    }

    
    public static Literal neg(int variable) {
        return new Literal(variable, true);
    }

    public int variable() { return variable; }

    public boolean negated() { return negated; }

    
    public Literal negate() {
        return new Literal(variable, !negated);
    }

    
    public int toDimacs() {
        return negated ? -variable : variable;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Literal l)) return false;
        return variable == l.variable && negated == l.negated;
    }

    @Override
    public int hashCode() {
        return Objects.hash(variable, negated);
    }

    @Override
    public String toString() {
        return negated ? "¬x" + variable : "x" + variable;
    }
}
