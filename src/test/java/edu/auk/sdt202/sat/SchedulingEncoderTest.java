package edu.auk.sdt202.sat;

import edu.auk.sdt202.sat.io.InstanceJsonIo;
import edu.auk.sdt202.sat.scheduling.*;
import edu.auk.sdt202.sat.solver.CdclSolver;
import edu.auk.sdt202.sat.solver.DpllSolver;
import edu.auk.sdt202.sat.solver.SatResult;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SchedulingEncoderTest {

    private final DpllSolver solver = new DpllSolver();

    @Test
    void twoCourseTwoSlot_noConflicts_isSat() {
        SchedulingInstance inst = instance(
            List.of(course("CS101", "Alice", Set.of("G1")),
                    course("CS102", "Bob",   Set.of("G2"))),
            List.of(slot(1, "Mon 09:00", "Mon", 0),
                    slot(2, "Mon 10:45", "Mon", 1)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SatResult r = solver.solve(enc.formula());
        assertTrue(r.isSat());

        Map<TimeSlot, List<Course>> timetable =
                ScheduleDecoder.decode(inst, enc.map(), r.model());

        
        long scheduled = timetable.values().stream().mapToLong(List::size).sum();
        assertEquals(4, scheduled);
        assertEquals(2, ScheduleDecoder.decodeFlat(inst, enc.map(), r.model()).size());

        
        assertTrue(DpllSolverTest.satisfies(r.model(), enc.formula()));
    }

    @Test
    void instructorOverload_isUnsat() {
        
        SchedulingInstance inst = instance(
            List.of(course("A", "Smith", Set.of()),
                    course("B", "Smith", Set.of()),
                    course("C", "Smith", Set.of())),
            List.of(slot(1, "Mon 09:00", "Mon", 0),
                    slot(2, "Mon 10:45", "Mon", 1)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        assertFalse(solver.solve(enc.formula()).isSat());
    }

    @Test
    void studentGroupClash_singleSlot_isUnsat() {
        
        SchedulingInstance inst = instance(
            List.of(course("CS101", "Alice", Set.of("BSCS-Y1")),
                    course("CS102", "Bob",   Set.of("BSCS-Y1"))),
            List.of(slot(1, "Mon 09:00", "Mon", 0),
                    slot(2, "Mon 10:45", "Mon", 1)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        assertFalse(solver.solve(enc.formula()).isSat());
    }

    @Test
    void oneSlotCourseWithSingleSlot_isSat() {
        SchedulingInstance inst = instance(
            List.of(course("CS101", "Alice", Set.of("G1"), 1, 1)),
            List.of(slot(1, "Mon 09:00", "Mon", 0)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SatResult r = solver.solve(enc.formula());

        assertTrue(r.isSat());
        Map<TimeSlot, List<Course>> timetable =
                ScheduleDecoder.decode(inst, enc.map(), r.model());
        assertEquals(1, timetable.values().stream().mapToLong(List::size).sum());
    }

    @Test
    void oneSlotStudentGroupClash_singleSlot_isUnsat() {
        SchedulingInstance inst = instance(
            List.of(course("CS101", "Alice", Set.of("BSCS-Y1"), 1, 1),
                    course("CS102", "Bob", Set.of("BSCS-Y1"), 1, 1)),
            List.of(slot(1, "Mon 09:00", "Mon", 0)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        assertFalse(solver.solve(enc.formula()).isSat());
    }

    @Test
    void doubleSlotCourseWithoutAdjacentSlots_isUnsat() {
        SchedulingInstance inst = instance(
            List.of(course("CS201", "Petrenko", Set.of("BSCS-Y2"))),
            List.of(slot(1, "Mon 09:00", "Mon", 0),
                    slot(2, "Tue 09:00", "Tue", 0)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);

        assertFalse(solver.solve(enc.formula()).isSat());
        assertTrue(enc.formula().clauses().stream().anyMatch(c -> c.literals().isEmpty()));
    }

    @Test
    void fridaySlots_areGeneratedAfterThursdayAndSupportAdjacency() {
        TimeSlot firstFriday = TimeSlot.of(4, 0);
        TimeSlot lastFriday = TimeSlot.of(4, TimeSlot.PERIOD_LABELS.length - 1);
        TimeSlot secondFriday = TimeSlot.of(4, 1);

        assertArrayEquals(new String[]{"Mon", "Tue", "Wed", "Thu", "Fri"}, TimeSlot.DAYS);
        assertEquals(29, firstFriday.id());
        assertEquals("Fri", firstFriday.day());
        assertEquals("Fri " + TimeSlot.PERIOD_LABELS[0], firstFriday.label());
        assertEquals(35, lastFriday.id());
        assertTrue(firstFriday.isAdjacentTo(secondFriday));
    }

    @Test
    void doubleSlotCourse_canOccupyFridayAdjacentSlots() {
        SchedulingInstance inst = instance(
            List.of(course("CS201", "Petrenko", Set.of("BSCS-Y2"))),
            List.of(slot(29, "Fri 09:00", "Fri", 0),
                    slot(30, "Fri 10:45", "Fri", 1)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SatResult r = solver.solve(enc.formula());

        assertTrue(r.isSat());
        Map<TimeSlot, List<Course>> timetable =
                ScheduleDecoder.decode(inst, enc.map(), r.model());
        assertEquals(2, timetable.values().stream().mapToLong(List::size).sum());
    }

    @Test
    void twiceWeeklyCourse_isScheduledTwice() {
        SchedulingInstance inst = instance(
            List.of(course("CS101", "Alice", Set.of("G1"), 2)),
            List.of(slot(1, "Mon 09:00", "Mon", 0),
                    slot(2, "Mon 10:45", "Mon", 1),
                    slot(3, "Tue 09:00", "Tue", 0),
                    slot(4, "Tue 10:45", "Tue", 1)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SatResult r = solver.solve(enc.formula());

        assertTrue(r.isSat());
        assertEquals(2, ScheduleDecoder.decodeFlat(inst, enc.map(), r.model()).size());
    }

    @Test
    void twiceWeeklyCourse_usesDifferentDays() {
        SchedulingInstance inst = instance(
            List.of(course("CS101", "Alice", Set.of("G1"), 2)),
            List.of(slot(1, "Mon 09:00", "Mon", 0),
                    slot(2, "Mon 10:45", "Mon", 1),
                    slot(3, "Tue 09:00", "Tue", 0),
                    slot(4, "Tue 10:45", "Tue", 1)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SatResult r = solver.solve(enc.formula());

        assertTrue(r.isSat());
        List<ScheduleDecoder.Entry> entries = ScheduleDecoder.decodeFlat(inst, enc.map(), r.model());
        assertEquals(2, entries.size());
        assertEquals(2, entries.stream().map(e -> e.slot().day()).distinct().count());
    }

    @Test
    void twiceWeeklyCourseWithOnlyOneDay_isUnsat() {
        SchedulingInstance inst = instance(
            List.of(course("CS101", "Alice", Set.of("G1"), 2)),
            List.of(slot(1, "Mon 09:00", "Mon", 0),
                    slot(2, "Mon 10:45", "Mon", 1)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);

        assertFalse(solver.solve(enc.formula()).isSat());
    }

    @Test
    void variableAndClauseCounts_matchHandComputed() {
        
        
        
        
        
        
        
        
        SchedulingInstance inst = instance(
            List.of(course("CS101", "Alice", Set.of("G1")),
                    course("CS102", "Bob",   Set.of("G2"))),
            List.of(slot(1, "Mon 09:00", "Mon", 0),
                    slot(2, "Mon 10:45", "Mon", 1)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        assertEquals(24, enc.formula().numVariables());
        assertEquals(50, enc.formula().clauses().size());
    }

    @Test
    void fullWeekTwiceWeeklyCourses_useCompactCardinalityEncoding() {
        SchedulingInstance inst = instance(
            List.of(course("CS101", "Alice", Set.of("G1"), 2),
                    course("CS201", "Bob", Set.of("G2"), 2),
                    course("CS301", "Carol", Set.of("G3"), 1)),
            allStandardSlots());

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);

        assertEquals(630, enc.map().totalVariables());
        assertTrue(enc.formula().numVariables() > enc.map().totalVariables());
        assertTrue(enc.formula().clauses().size() < 100_000,
                "Full-week schedules should not enumerate millions of cardinality clauses");
        assertTrue(solver.solve(enc.formula()).isSat());
    }

    @Test
    void sixSimultaneousCourses_fitInSixRooms() {
        SchedulingInstance inst = instance(
            List.of(course("C1", "I1", Set.of("G1")),
                    course("C2", "I2", Set.of("G2")),
                    course("C3", "I3", Set.of("G3")),
                    course("C4", "I4", Set.of("G4")),
                    course("C5", "I5", Set.of("G5")),
                    course("C6", "I6", Set.of("G6"))),
            List.of(slot(1, "Mon 09:00", "Mon", 0),
                    slot(2, "Mon 10:45", "Mon", 1)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SatResult r = solver.solve(enc.formula());

        assertTrue(r.isSat());
        List<ScheduleDecoder.Entry> entries = ScheduleDecoder.decodeFlat(inst, enc.map(), r.model());
        assertEquals(6, entries.size());
        assertEquals(6, entries.stream().map(e -> e.room().id()).distinct().count());
    }

    @Test
    void sevenSimultaneousCourses_exceedSixRooms_isUnsat() {
        SchedulingInstance inst = instance(
            List.of(course("C1", "I1", Set.of("G1")),
                    course("C2", "I2", Set.of("G2")),
                    course("C3", "I3", Set.of("G3")),
                    course("C4", "I4", Set.of("G4")),
                    course("C5", "I5", Set.of("G5")),
                    course("C6", "I6", Set.of("G6")),
                    course("C7", "I7", Set.of("G7"))),
            List.of(slot(1, "Mon 09:00", "Mon", 0),
                    slot(2, "Mon 10:45", "Mon", 1)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);

        assertFalse(solver.solve(enc.formula()).isSat());
    }

    @Test
    void preferenceScorer_scoresPreferredAndUnlistedDays() {
        Course course = new Course("PREF", "Pref Name", "Alice", Set.of("G1"), Set.of(),
                1, 1, Map.of("Fri", 5), Map.of());

        assertEquals(5, SchedulePreferenceScorer.score(List.of(
                new ScheduleDecoder.Entry(course, slot(29, "Fri 09:00", "Fri", 0), null))));
        assertEquals(0, SchedulePreferenceScorer.score(List.of(
                new ScheduleDecoder.Entry(course, slot(1, "Mon 09:00", "Mon", 0), null))));
    }

    @Test
    void preferenceOptimizer_prefersHigherScoringValidSchedule() {
        Course course = new Course("PREF", "Pref Name", "Alice", Set.of("G1"), Set.of(),
                1, 1, Map.of("Tue", 5), Map.of());
        SchedulingInstance inst = instance(
            List.of(course),
            List.of(slot(1, "Mon 09:00", "Mon", 0),
                    slot(8, "Tue 09:00", "Tue", 0)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SchedulePreferenceOptimizer.Result result =
                SchedulePreferenceOptimizer.optimize(inst, enc, DpllSolver::new, 20);

        assertTrue(result.satResult().isSat());
        assertEquals(5, result.preferenceScore());
        List<ScheduleDecoder.Entry> entries = result.scheduledEntries();
        assertEquals("Tue", entries.getFirst().slot().day());
    }

    @Test
    void preferenceOptimizer_usesEarlySlotsWhenPreferenceScoresTie() {
        SchedulingInstance inst = instance(
            List.of(course("CS101", "Alice", Set.of("G1"), 1, 1),
                    course("CS201", "Bob", Set.of("G2"), 1, 1)),
            allStandardSlots());

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SchedulePreferenceOptimizer.Result result =
                SchedulePreferenceOptimizer.optimize(inst, enc, DpllSolver::new, 20);

        assertTrue(result.satResult().isSat());
        assertTrue(result.scheduledEntries().stream()
                .map(ScheduleDecoder.Entry::slot)
                .mapToInt(TimeSlot::period)
                .allMatch(period -> period == 0));
    }

    @Test
    void preferenceOptimizer_compactsChosenScheduleIntoFirstSlotWhenValid() {
        Course cs101 = new Course("CS101", "Intro to CS", "Kolesnikov", Set.of("BSCS-Y1"),
                Set.of("Marchenko"), 2, 2, Map.of("Mon", 5, "Wed", 3), Map.of("305", 4));
        Course cs201 = new Course("CS201", "Data Structures", "Kolesnikov", Set.of("BSCS-Y2"),
                Set.of("Marchenko", "Sydor"), 2, 2, Map.of("Tue", 4, "Thu", 2), Map.of("305", 4));
        Course cs301 = new Course("CS301", "Algorithms", "Petrenko", Set.of("BSCS-Y2", "BSCS-Y3"),
                Set.of("Sydor"), 1, 2);
        Course math101 = new Course("MATH101", "Calculus I", "Ivanova", Set.of("BSCS-Y1", "BSIT-Y1"),
                Set.of(), 2, 2);
        SchedulingInstance inst = instance(List.of(cs101, cs201, cs301, math101), allStandardSlots());

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SchedulePreferenceOptimizer.Result result =
                SchedulePreferenceOptimizer.optimize(inst, enc, DpllSolver::new, 20);

        assertTrue(result.satResult().isSat());
        assertFalse(result.scheduledEntries().isEmpty());
        assertTrue(ScheduleMoveValidator.validateComplete(inst, result.scheduledEntries()).accepted());
        assertTrue(result.scheduledEntries().stream()
                .anyMatch(entry -> entry.slot().period() == 0),
                "A valid compacted schedule should use 09:00 when the first period is available");
    }

    @Test
    void preferenceOptimizer_prioritizesPreferenceScoreWithDpllAndCdcl() {
        Course cs101 = new Course("CS101", "Intro to CS", "Kolesnikov", Set.of("BSCS-Y1"),
                Set.of("Marchenko"), 2, 2, Map.of("Mon", 5, "Wed", 3), Map.of("305", 4));
        Course cs301 = new Course("CS301", "Algorithms", "Petrenko", Set.of("BSCS-Y2", "BSCS-Y3"),
                Set.of("Sydor"), 1, 2);
        Course math101 = new Course("MATH101", "Calculus I", "Ivanova", Set.of("BSCS-Y1", "BSIT-Y1"),
                Set.of(), 2, 2);
        SchedulingInstance inst = instance(List.of(cs101, cs301, math101), allStandardSlots());

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SchedulePreferenceOptimizer.Result dpllResult =
                SchedulePreferenceOptimizer.optimize(inst, enc, DpllSolver::new, 20);
        SchedulePreferenceOptimizer.Result cdclResult =
                SchedulePreferenceOptimizer.optimize(inst, enc, CdclSolver::new, 20);

        assertTrue(dpllResult.satResult().isSat());
        assertTrue(cdclResult.satResult().isSat());
        assertTrue(ScheduleMoveValidator.validateComplete(inst, dpllResult.scheduledEntries()).accepted());
        assertTrue(ScheduleMoveValidator.validateComplete(inst, cdclResult.scheduledEntries()).accepted());
        assertEquals(16, dpllResult.preferenceScore());
        assertEquals(16, cdclResult.preferenceScore());
    }

    @Test
    void unmetPreferenceDoesNotMakeScheduleUnsat() {
        Course course = new Course("PREF", "Pref Name", "Alice", Set.of("G1"), Set.of(),
                1, 1, Map.of("Mon", 5), Map.of());
        SchedulingInstance inst = instance(
            List.of(course),
            List.of(slot(8, "Tue 09:00", "Tue", 0)));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SchedulePreferenceOptimizer.Result result =
                SchedulePreferenceOptimizer.optimize(inst, enc, DpllSolver::new, 20);

        assertTrue(result.satResult().isSat());
        assertEquals(0, result.preferenceScore());
        assertEquals("Tue", ScheduleDecoder.decodeFlat(inst, enc.map(), result.satResult().model())
                .getFirst().slot().day());
    }

    @Test
    void missingRoomPreferenceAllowsAnyAvailableRoom() {
        Course course = new Course("NO_ROOM_PREF", "No Room Pref", "Alice", Set.of("G1"), Set.of(),
                1, 1, Map.of(), Map.of());
        SchedulingInstance inst = new SchedulingInstance(
                List.of(course),
                List.of(slot(1, "Mon 09:00", "Mon", 0)),
                List.of(new Room("R1"), new Room("R2")));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SchedulePreferenceOptimizer.Result result =
                SchedulePreferenceOptimizer.optimize(inst, enc, DpllSolver::new, 20);

        assertTrue(result.satResult().isSat());
        assertEquals(1, result.scheduledEntries().size());
        assertTrue(inst.rooms().contains(result.scheduledEntries().getFirst().room()));
        assertTrue(ScheduleMoveValidator.validateComplete(inst, result.scheduledEntries()).accepted());
    }

    @Test
    void preferredRoomIsUsedWhenAvailableButIsNotRequired() {
        Course preferred = new Course("PREF_ROOM", "Pref Room", "Alice", Set.of("G1"), Set.of(),
                1, 1, Map.of(), Map.of("R1", 5));
        Course flexible = new Course("FLEX", "Flexible", "Bob", Set.of("G2"), Set.of(),
                1, 1, Map.of(), Map.of());
        SchedulingInstance inst = new SchedulingInstance(
                List.of(preferred, flexible),
                List.of(slot(1, "Mon 09:00", "Mon", 0)),
                List.of(new Room("R1"), new Room("R2")));

        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        SchedulePreferenceOptimizer.Result result =
                SchedulePreferenceOptimizer.optimize(inst, enc, DpllSolver::new, 20);

        assertTrue(result.satResult().isSat());
        assertEquals(5, result.preferenceScore());
        assertEquals("R1", result.scheduledEntries().stream()
                .filter(entry -> entry.course().id().equals("PREF_ROOM"))
                .findFirst()
                .orElseThrow()
                .room()
                .id());
        assertTrue(ScheduleMoveValidator.validateComplete(inst, result.scheduledEntries()).accepted());
    }

    @Test
    void manualMoveValidator_acceptsValidMoveAndMovesTwoSlotLectureTogether() {
        Course course = course("CS201", "Alice", Set.of("G1"));
        TimeSlot mon0 = slot(1, "Mon 09:00", "Mon", 0);
        TimeSlot mon1 = slot(2, "Mon 10:45", "Mon", 1);
        TimeSlot tue0 = slot(8, "Tue 09:00", "Tue", 0);
        TimeSlot tue1 = slot(9, "Tue 10:45", "Tue", 1);
        SchedulingInstance inst = instance(List.of(course), List.of(mon0, mon1, tue0, tue1));
        MutableScheduleState state = new MutableScheduleState(List.of(
                new ScheduleDecoder.Entry(course, mon0, room(0))));
        ScheduleDecoder.Entry moving = state.starts().getFirst();

        ScheduleMoveValidator.Result result =
                ScheduleMoveValidator.validateMove(inst, state.starts(), moving, tue0, room(0));

        assertTrue(result.accepted());
        state.replace(moving, tue0, room(0));
        Map<TimeSlot, List<ScheduleDecoder.Entry>> bySlot = state.byOccupiedSlot(inst);
        assertTrue(bySlot.get(mon0).isEmpty());
        assertTrue(bySlot.get(mon1).isEmpty());
        assertEquals(1, bySlot.get(tue0).size());
        assertEquals(1, bySlot.get(tue1).size());
    }

    @Test
    void manualMoveValidator_rejectsInstructorStudentGroupTaAndRoomConflicts() {
        TimeSlot mon0 = slot(1, "Mon 09:00", "Mon", 0);
        SchedulingInstance inst = instance(
                List.of(
                        new Course("A", "A Name", "Same", Set.of("G1"), Set.of("TA"), 1, 1),
                        new Course("B", "B Name", "Same", Set.of("G2"), Set.of(), 1, 1),
                        new Course("C", "C Name", "Other", Set.of("G1"), Set.of(), 1, 1),
                        new Course("D", "D Name", "Other2", Set.of("G4"), Set.of("TA"), 1, 1),
                        new Course("E", "E Name", "Other3", Set.of("G5"), Set.of(), 1, 1)),
                List.of(mon0));

        Course movingCourse = inst.courses().get(0);
        ScheduleDecoder.Entry moving = new ScheduleDecoder.Entry(movingCourse, mon0, room(1));

        assertFalse(ScheduleMoveValidator.validateMove(inst,
                List.of(moving, new ScheduleDecoder.Entry(inst.courses().get(1), mon0, room(0))),
                moving, mon0, room(1)).accepted());
        assertFalse(ScheduleMoveValidator.validateMove(inst,
                List.of(moving, new ScheduleDecoder.Entry(inst.courses().get(2), mon0, room(0))),
                moving, mon0, room(1)).accepted());
        assertFalse(ScheduleMoveValidator.validateMove(inst,
                List.of(moving, new ScheduleDecoder.Entry(inst.courses().get(3), mon0, room(0))),
                moving, mon0, room(1)).accepted());
        assertFalse(ScheduleMoveValidator.validateMove(inst,
                List.of(moving, new ScheduleDecoder.Entry(inst.courses().get(4), mon0, room(1))),
                moving, mon0, room(1)).accepted());
    }

    @Test
    void manualMoveValidator_rejectsDurationAndSameDayViolations() {
        Course doubleSlot = course("CS201", "Alice", Set.of("G1"));
        TimeSlot mon0 = slot(1, "Mon 09:00", "Mon", 0);
        TimeSlot mon1 = slot(2, "Mon 10:45", "Mon", 1);
        TimeSlot tue0 = slot(8, "Tue 09:00", "Tue", 0);
        SchedulingInstance durationInst = instance(List.of(doubleSlot), List.of(mon0, mon1, tue0));
        ScheduleDecoder.Entry moving = new ScheduleDecoder.Entry(doubleSlot, mon0, room(0));

        assertFalse(ScheduleMoveValidator.validateMove(durationInst,
                List.of(moving), moving, tue0, room(0)).accepted());

        Course twiceWeekly = course("CS101", "Bob", Set.of("G2"), 2, 1);
        TimeSlot mon2 = slot(3, "Mon 13:00", "Mon", 2);
        SchedulingInstance sameDayInst = instance(List.of(twiceWeekly), List.of(mon0, mon2, tue0));
        ScheduleDecoder.Entry first = new ScheduleDecoder.Entry(twiceWeekly, mon0, room(0));
        ScheduleDecoder.Entry second = new ScheduleDecoder.Entry(twiceWeekly, tue0, room(0));

        assertFalse(ScheduleMoveValidator.validateMove(sameDayInst,
                List.of(first, second), second, mon2, room(0)).accepted());
    }

    

    @Test
    void bundledExamples_matchExpectedSatisfiability() throws Exception {
        assertExampleSat("demo_small.json", true);
        assertExampleSat("demo_tight.json", true);
        assertExampleSat("demo_unsat.json", false);
    }

    private static Course course(String id, String instructor, Set<String> groups) {
        return new Course(id, id + " Name", instructor, groups);
    }

    private static Course course(String id, String instructor, Set<String> groups, int meetingsPerWeek) {
        return new Course(id, id + " Name", instructor, groups, Set.of(), meetingsPerWeek);
    }

    private static Course course(String id, String instructor, Set<String> groups,
                                 int meetingsPerWeek, int lectureSlotCount) {
        return new Course(id, id + " Name", instructor, groups, Set.of(),
                meetingsPerWeek, lectureSlotCount);
    }

    private static TimeSlot slot(int id, String label) {
        return new TimeSlot(id, label);
    }

    private static TimeSlot slot(int id, String label, String day, int period) {
        return new TimeSlot(id, label, day, period);
    }

    private static SchedulingInstance instance(List<Course> courses, List<TimeSlot> slots) {
        return new SchedulingInstance(courses, slots);
    }

    private static Room room(int index) {
        return Room.DEFAULT_ROOMS.get(index);
    }

    private static List<TimeSlot> allStandardSlots() {
        java.util.ArrayList<TimeSlot> all = new java.util.ArrayList<>();
        for (int d = 0; d < TimeSlot.DAYS.length; d++) {
            for (int p = 0; p < TimeSlot.PERIOD_LABELS.length; p++) {
                all.add(TimeSlot.of(d, p));
            }
        }
        return all;
    }

    private void assertExampleSat(String fileName, boolean expectedSat) throws Exception {
        SchedulingInstance inst = InstanceJsonIo.load(Path.of("src", "main", "resources", "catalog", fileName));
        SchedulingEncoder.EncodedInstance enc = SchedulingEncoder.encode(inst);
        assertEquals(expectedSat, solver.solve(enc.formula()).isSat(), fileName);
    }
}
