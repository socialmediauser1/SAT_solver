package edu.auk.sdt202.sat;

import edu.auk.sdt202.sat.core.Clause;
import edu.auk.sdt202.sat.core.CnfFormula;
import edu.auk.sdt202.sat.scheduling.Course;
import edu.auk.sdt202.sat.scheduling.Room;
import edu.auk.sdt202.sat.scheduling.ScheduleDecoder;
import edu.auk.sdt202.sat.scheduling.ScheduleMoveValidator;
import edu.auk.sdt202.sat.scheduling.SchedulePreferenceOptimizer;
import edu.auk.sdt202.sat.scheduling.SchedulingEncoder;
import edu.auk.sdt202.sat.scheduling.SchedulingInstance;
import edu.auk.sdt202.sat.scheduling.TimeSlot;
import edu.auk.sdt202.sat.solver.CdclSolver;
import edu.auk.sdt202.sat.solver.DpllSolver;
import edu.auk.sdt202.sat.solver.SatResult;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static edu.auk.sdt202.sat.DpllSolverTest.*;
import static org.junit.jupiter.api.Assertions.*;


class CdclSolverTest {

    private final CdclSolver cdcl = new CdclSolver();
    private final DpllSolver dpll = new DpllSolver();

    @Test
    void emptyFormula_isSat() {
        assertTrue(cdcl.solve(new CnfFormula(0)).isSat());
    }

    @Test
    void singleEmptyClause_isUnsat() {
        CnfFormula f = new CnfFormula(1);
        f.addClause(new Clause(List.of()));
        assertFalse(cdcl.solve(f).isSat());
    }

    @Test
    void unitClause_isSatWithCorrectModel() {
        CnfFormula f = new CnfFormula(1);
        f.addClause(1);
        SatResult r = cdcl.solve(f);
        assertTrue(r.isSat());
        assertTrue(r.model().value(1));
    }

    @Test
    void contradictoryUnitClauses_isUnsat() {
        CnfFormula f = new CnfFormula(1);
        f.addClause(1);
        f.addClause(-1);
        assertFalse(cdcl.solve(f).isSat());
    }

    @Test
    void threeClauseFormula_isSatAndModelSatisfies() {
        CnfFormula f = new CnfFormula(2);
        f.addClause(1, 2);
        f.addClause(-1, 2);
        f.addClause(1, -2);
        SatResult r = cdcl.solve(f);
        assertTrue(r.isSat());
        assertTrue(satisfies(r.model(), f));
    }

    @Test
    void pigeonhole3Into2_isUnsat() {
        assertFalse(cdcl.solve(pigeonhole(3, 2)).isSat());
    }

    @Test
    void randomSmall3Sat_agreesWithDpllAndSatisfiesModel() {
        Random rng = new Random(123);
        for (int trial = 0; trial < 20; trial++) {
            int n = 5 + rng.nextInt(6);
            int m = n + rng.nextInt(n * 2);
            CnfFormula f = randomFormula(n, m, rng);
            SatResult rc = cdcl.solve(f);
            SatResult rd = dpll.solve(f);

            assertEquals(rd.isSat(), rc.isSat(), "CDCL and DPLL disagree on trial " + trial);
            if (rc.isSat()) assertTrue(satisfies(rc.model(), f));
        }
    }

    @Test
    void schedulingFormula_modelSatisfiesCnfAndTimetableRules() {
        SchedulingInstance inst = new SchedulingInstance(
                List.of(
                        new Course("CS101", "Intro to CS", "Kolesnikov", Set.of("BSCS-Y1"),
                                Set.of("Marchenko"), 2, 2, Map.of("Mon", 5, "Wed", 3), Map.of("305", 4)),
                        new Course("CS201", "Data Structures", "Kolesnikov", Set.of("BSCS-Y2"),
                                Set.of("Marchenko", "Sydor"), 2, 2, Map.of("Tue", 4, "Thu", 2), Map.of("305", 4)),
                        new Course("CS301", "Algorithms", "Petrenko", Set.of("BSCS-Y2", "BSCS-Y3"),
                                Set.of("Sydor"), 1, 2)),
                allStandardSlots());

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SatResult result = cdcl.solve(enc.formula());

        assertTrue(result.isSat());
        assertTrue(satisfies(result.model(), enc.formula()));
        List<ScheduleDecoder.Entry> entries =
                ScheduleDecoder.decodeFlat(inst, enc.map(), result.model());
        assertEquals(5, entries.size());
        assertTrue(ScheduleMoveValidator.validateComplete(inst, entries).accepted());
    }

    @Test
    void threeSimultaneousCourses_exceedTwoRooms_isUnsat() {
        SchedulingInstance inst = new SchedulingInstance(
                List.of(
                        new Course("C1", "C1 Name", "I1", Set.of("G1"), Set.of(), 1, 1),
                        new Course("C2", "C2 Name", "I2", Set.of("G2"), Set.of(), 1, 1),
                        new Course("C3", "C3 Name", "I3", Set.of("G3"), Set.of(), 1, 1)),
                List.of(new TimeSlot(1, "Mon 09:00", "Mon", 0)),
                List.of(new Room("R1"), new Room("R2")));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);

        assertFalse(cdcl.solve(enc.formula()).isSat());
    }

    @Test
    void optimizedScheduleWithCdcl_keepsRoomsValid() {
        SchedulingInstance inst = new SchedulingInstance(
                List.of(
                        new Course("CS301", "Algorithms", "Petrenko", Set.of("BSCS-Y2", "BSCS-Y3"),
                                Set.of("Sydor"), 1, 2),
                        new Course("CS201", "Data Structures", "Kolesnikov", Set.of("BSCS-Y2"),
                                Set.of("Marchenko", "Sydor"), 2, 2, Map.of("Tue", 4, "Thu", 2), Map.of("310", 5)),
                        new Course("CS101", "Intro to CS", "Kolesnikov", Set.of("BSCS-Y1"),
                                Set.of("Marchenko"), 2, 2, Map.of("Mon", 5, "Wed", 3), Map.of("305", 4, "301", 2)),
                        new Course("MATH101", "Calculus I", "Ivanova", Set.of("BSCS-Y1", "BSIT-Y1"),
                                Set.of(), 2, 2),
                        new Course("DB101", "Database Systems", "Petrenko", Set.of("BSCS-Y3"),
                                Set.of("Bondar"), 1, 2)),
                allStandardSlots());

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SchedulePreferenceOptimizer.Result result =
                SchedulePreferenceOptimizer.optimize(inst, enc, CdclSolver::new);

        assertTrue(result.satResult().isSat());
        assertTrue(ScheduleMoveValidator.validateComplete(inst, result.scheduledEntries()).accepted());
    }

    private static List<TimeSlot> allStandardSlots() {
        ArrayList<TimeSlot> all = new ArrayList<>();
        for (int d = 0; d < TimeSlot.DAYS.length; d++) {
            for (int p = 0; p < TimeSlot.PERIOD_LABELS.length; p++) {
                all.add(TimeSlot.of(d, p));
            }
        }
        return all;
    }
}
