package edu.auk.sdt202.sat;

import edu.auk.sdt202.sat.core.CnfFormula;
import edu.auk.sdt202.sat.io.DimacsParser;
import edu.auk.sdt202.sat.io.DimacsWriter;
import org.junit.jupiter.api.Test;

import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.*;

class DimacsParserTest {

    @Test
    void roundTrip_preservesVariablesAndClauses() throws Exception {
        CnfFormula original = new CnfFormula(3);
        original.addClause(1, 2, -3);
        original.addClause(-1, 3);
        original.addClause(2);

        StringWriter sw = new StringWriter();
        DimacsWriter.write(original, sw);
        CnfFormula parsed = DimacsParser.parseString(sw.toString());

        assertEquals(original.numVariables(), parsed.numVariables());
        assertEquals(original.clauses().size(), parsed.clauses().size());
    }

    @Test
    void parseKnownInput_correctCounts() {
        String input = "p cnf 5 3\n1 -2 0\n3 4 5 0\n-1 -3 0\n";
        CnfFormula f = DimacsParser.parseString(input);
        assertEquals(5, f.numVariables());
        assertEquals(3, f.clauses().size());
    }

    @Test
    void commentLines_areIgnored() {
        String input = "c this is a comment\nc another comment\np cnf 2 1\n1 2 0\n";
        CnfFormula f = DimacsParser.parseString(input);
        assertEquals(2, f.numVariables());
        assertEquals(1, f.clauses().size());
    }

    @Test
    void malformedProblemLine_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> DimacsParser.parseString("p sat 3 2\n1 0\n"));
    }

    @Test
    void missingProblemLine_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> DimacsParser.parseString("1 -2 0\n"));
    }

    @Test
    void nonIntegerToken_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> DimacsParser.parseString("p cnf 2 1\n1 x 0\n"));
    }
}
