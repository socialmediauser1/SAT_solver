package edu.auk.sdt202.sat.io;

import edu.auk.sdt202.sat.core.Clause;
import edu.auk.sdt202.sat.core.CnfFormula;
import edu.auk.sdt202.sat.core.Literal;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;


public final class DimacsParser {

    private DimacsParser() {}

    
    public static CnfFormula parseFile(Path path) throws IOException {
        return parseString(Files.readString(path));
    }

    

    public static CnfFormula parseString(String input) {
        CnfFormula formula = null;
        List<Integer> currentClause = new ArrayList<>();

        for (String rawLine : input.split("\r?\n")) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("c")) continue;

            if (line.startsWith("p")) {
                String[] parts = line.split("\\s+");
                if (parts.length < 4 || !parts[1].equals("cnf"))
                    throw new IllegalArgumentException("Malformed problem line: " + line);
                int n, m;
                try {
                    n = Integer.parseInt(parts[2]);
                    m = Integer.parseInt(parts[3]);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Malformed variable/clause counts in: " + line);
                }
                if (n < 0 || m < 0)
                    throw new IllegalArgumentException("Negative counts in: " + line);
                formula = new CnfFormula(n);
                continue;
            }

            if (formula == null)
                throw new IllegalArgumentException("Clause data appears before problem line");

            for (String token : line.split("\\s+")) {
                if (token.isEmpty()) continue;
                int val;
                try { val = Integer.parseInt(token); }
                catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Non-integer token in clause: " + token);
                }
                if (val == 0) {
                    List<Literal> lits = new ArrayList<>();
                    for (int sv : currentClause) lits.add(Literal.of(sv));
                    formula.addClause(new Clause(lits));
                    currentClause.clear();
                } else {
                    currentClause.add(val);
                }
            }
        }

        if (formula == null)
            throw new IllegalArgumentException("No problem line (p cnf ...) found");

        return formula;
    }
}
