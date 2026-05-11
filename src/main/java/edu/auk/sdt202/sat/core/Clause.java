package edu.auk.sdt202.sat.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;


public final class Clause {

    private final List<Literal> literals;

    public Clause(List<Literal> literals) {
        this.literals = Collections.unmodifiableList(List.copyOf(literals));
    }

    public static Clause of(int... signedInts) {
        List<Literal> lits = Arrays.stream(signedInts)
                .mapToObj(Literal::of)
                .collect(Collectors.toList());
        return new Clause(lits);
    }

    public List<Literal> literals() { return literals; }

    public boolean isEmpty() { return literals.isEmpty(); }

    
    public boolean isUnit() { return literals.size() == 1; }

    @Override
    public String toString() {
        return literals.stream()
                .map(Literal::toString)
                .collect(Collectors.joining(" ∨ ", "(", ")"));
    }
}
