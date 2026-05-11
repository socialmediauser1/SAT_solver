package edu.auk.sdt202.sat.scheduling;

import edu.auk.sdt202.sat.core.CnfFormula;

import java.util.*;
import java.util.function.Consumer;


public final class SchedulingEncoder {

    private static final long MAX_ENUMERATED_CARDINALITY_CLAUSES = 2_000;

    private SchedulingEncoder() {}

    public record EncodedInstance(CnfFormula formula, VariableMap map) {}

    public static EncodedInstance encode(SchedulingInstance instance) {
        int nc = instance.courses().size();
        int ns = instance.slots().size();
        int nr = instance.rooms().size();
        VariableMap map = new VariableMap(nc, ns, nr);
        CnfFormula formula = new CnfFormula(map.totalVariables());
        List<Course> courses = instance.courses();

        Map<Integer, Integer> adjNext = new HashMap<>();
        for (int[] pair : instance.adjacentSlotPairs()) {
            adjNext.put(pair[0], pair[1]);
        }
        Set<Integer> validDoubleStarts = adjNext.keySet();

        for (int i = 0; i < nc; i++) {
            final int courseIndex = i;
            Course course = courses.get(i);
            List<Integer> starts = validStartsList(i, ns, courses, validDoubleStarts);
            int[] vars = startRoomVariables(map, courseIndex, starts, nr);

            addExactlyK(formula, vars, course.meetingsPerWeek());

            if (course.lectureSlotCount() == 2) {
                for (int j = 0; j < ns; j++) {
                    if (!validDoubleStarts.contains(j)) {
                        for (int r = 0; r < nr; r++) {
                            formula.addClause(-map.variable(i, j, r));
                        }
                    }
                }
            }
        }

        
        for (int i = 0; i < nc; i++) {
            Course course = courses.get(i);
            List<Integer> starts = validStartsList(i, ns, courses, validDoubleStarts);
            if (course.meetingsPerWeek() > 1) {
                for (int j : starts) {
                    for (int r = 0; r < nr; r++) {
                        for (int rp = r + 1; rp < nr; rp++) {
                            formula.addClause(-map.variable(i, j, r), -map.variable(i, j, rp));
                        }
                    }
                }
            }
            for (int a = 0; a < starts.size(); a++) {
                int j = starts.get(a);
                Set<Integer> occA = occupancy(i, j, courses, adjNext);
                for (int b = a + 1; b < starts.size(); b++) {
                    int jp = starts.get(b);
                    boolean overlaps = !Collections.disjoint(occA, occupancy(i, jp, courses, adjNext));
                    boolean sameDay = course.meetingsPerWeek() > 1
                            && sameKnownDay(instance.slots().get(j), instance.slots().get(jp));
                    if (overlaps || sameDay) {
                        for (int r = 0; r < nr; r++) {
                            for (int rp = 0; rp < nr; rp++) {
                                formula.addClause(-map.variable(i, j, r), -map.variable(i, jp, rp));
                            }
                        }
                    }
                }
            }
        }

        Set<Long> conflictPairs = new LinkedHashSet<>();
        for (int[] p : instance.coursesSharingInstructor()) conflictPairs.add(packPair(p[0], p[1]));
        for (int[] p : instance.coursesSharingStudents()) conflictPairs.add(packPair(p[0], p[1]));
        for (int[] p : instance.coursesSharingTA()) conflictPairs.add(packPair(p[0], p[1]));

        for (long packed : conflictPairs) {
            int ci = (int) (packed >> 32);
            int cj = (int) (packed & 0xFFFFFFFFL);

            Iterable<Integer> startsI = validStarts(ci, ns, courses, validDoubleStarts);
            Iterable<Integer> startsJ = validStarts(cj, ns, courses, validDoubleStarts);

            for (int j : startsI) {
                Set<Integer> occI = occupancy(ci, j, courses, adjNext);
                for (int jp : startsJ) {
                    Set<Integer> occJ = occupancy(cj, jp, courses, adjNext);
                    if (!Collections.disjoint(occI, occJ)) {
                        for (int ri = 0; ri < nr; ri++) {
                            for (int rj = 0; rj < nr; rj++) {
                                formula.addClause(-map.variable(ci, j, ri), -map.variable(cj, jp, rj));
                            }
                        }
                    }
                }
            }
        }

        
        for (int ci = 0; ci < nc; ci++) {
            Iterable<Integer> startsI = validStarts(ci, ns, courses, validDoubleStarts);
            for (int cj = ci + 1; cj < nc; cj++) {
                Iterable<Integer> startsJ = validStarts(cj, ns, courses, validDoubleStarts);
                for (int j : startsI) {
                    Set<Integer> occI = occupancy(ci, j, courses, adjNext);
                    for (int jp : startsJ) {
                        Set<Integer> occJ = occupancy(cj, jp, courses, adjNext);
                        if (!Collections.disjoint(occI, occJ)) {
                            for (int r = 0; r < nr; r++) {
                                formula.addClause(-map.variable(ci, j, r), -map.variable(cj, jp, r));
                            }
                        }
                    }
                }
            }
        }

        return new EncodedInstance(formula, map);
    }

    private static int[] startRoomVariables(VariableMap map, int courseIndex, List<Integer> starts,
                                            int numRooms) {
        int[] vars = new int[starts.size() * numRooms];
        int out = 0;
        for (int start : starts) {
            for (int room = 0; room < numRooms; room++) {
                vars[out++] = map.variable(courseIndex, start, room);
            }
        }
        return vars;
    }

    private static long packPair(int a, int b) {
        int lo = Math.min(a, b);
        int hi = Math.max(a, b);
        return ((long) lo << 32) | hi;
    }

    private static Iterable<Integer> validStarts(int i, int ns, List<Course> courses,
                                                 Set<Integer> validDoubleStarts) {
        return validStartsList(i, ns, courses, validDoubleStarts);
    }

    private static List<Integer> validStartsList(int i, int ns, List<Course> courses,
                                                 Set<Integer> validDoubleStarts) {
        if (courses.get(i).lectureSlotCount() == 2) {
            return new ArrayList<>(validDoubleStarts);
        }
        List<Integer> all = new ArrayList<>(ns);
        for (int j = 0; j < ns; j++) all.add(j);
        return all;
    }

    private static Set<Integer> occupancy(int i, int j, List<Course> courses,
                                          Map<Integer, Integer> adjNext) {
        if (courses.get(i).lectureSlotCount() == 2) {
            Integer next = adjNext.get(j);
            return next != null ? Set.of(j, next) : Set.of(j);
        }
        return Set.of(j);
    }

    private static boolean sameKnownDay(TimeSlot a, TimeSlot b) {
        return a.day() != null && a.day().equals(b.day());
    }

    private static void addExactlyK(CnfFormula formula, int[] vars, int k) {
        if (vars.length < k) {
            formula.addClause();
            return;
        }
        addAtLeastK(formula, vars, k);
        addAtMostK(formula, vars, k);
    }

    private static void addAtLeastK(CnfFormula formula, int[] vars, int k) {
        if (k <= 0) return;
        if (k > vars.length) {
            formula.addClause();
            return;
        }
        int clauseSize = vars.length - k + 1;
        if (exceedsCombinationLimit(vars.length, clauseSize)) {
            int[] negated = new int[vars.length];
            for (int i = 0; i < vars.length; i++) {
                negated[i] = -vars[i];
            }
            addAtMostK(formula, negated, vars.length - k);
        } else {
            addCombinations(vars, clauseSize, formula::addClause);
        }
    }

    private static void addAtMostK(CnfFormula formula, int[] vars, int k) {
        if (k < 0) {
            formula.addClause();
            return;
        }
        if (k >= vars.length) return;
        if (k == 0) {
            for (int var : vars) {
                formula.addClause(-var);
            }
            return;
        }
        if (exceedsCombinationLimit(vars.length, k + 1)) {
            addSequentialAtMostK(formula, vars, k);
            return;
        }
        addCombinations(vars, k + 1, combo -> {
            int[] clause = new int[combo.length];
            for (int i = 0; i < combo.length; i++) {
                clause[i] = -combo[i];
            }
            formula.addClause(clause);
        });
    }

    

    private static void addSequentialAtMostK(CnfFormula formula, int[] vars, int k) {
        int n = vars.length;
        int[][] counter = new int[n - 1][k];
        for (int i = 0; i < n - 1; i++) {
            for (int j = 0; j < k; j++) {
                counter[i][j] = formula.allocateVariable();
            }
        }

        for (int i = 0; i < n - 1; i++) {
            formula.addClause(-vars[i], counter[i][0]);
        }
        for (int i = 1; i < n - 1; i++) {
            for (int j = 0; j < k; j++) {
                formula.addClause(-counter[i - 1][j], counter[i][j]);
            }
        }
        for (int i = 1; i < n - 1; i++) {
            for (int j = 1; j < k; j++) {
                formula.addClause(-vars[i], -counter[i - 1][j - 1], counter[i][j]);
            }
        }
        for (int i = 1; i < n; i++) {
            formula.addClause(-vars[i], -counter[i - 1][k - 1]);
        }
    }

    private static boolean exceedsCombinationLimit(int n, int r) {
        if (r <= 0 || r > n) return false;
        int reduced = Math.min(r, n - r);
        long count = 1;
        for (int i = 1; i <= reduced; i++) {
            count = count * (n - reduced + i) / i;
            if (count > MAX_ENUMERATED_CARDINALITY_CLAUSES) return true;
        }
        return false;
    }

    private static void addCombinations(int[] values, int size, Consumer<int[]> consumer) {
        if (size <= 0 || size > values.length) return;
        int[] combo = new int[size];
        addCombinations(values, size, 0, 0, combo, consumer);
    }

    private static void addCombinations(int[] values, int size, int start, int depth,
                                        int[] combo, Consumer<int[]> consumer) {
        if (depth == size) {
            consumer.accept(combo.clone());
            return;
        }
        for (int i = start; i <= values.length - (size - depth); i++) {
            combo[depth] = values[i];
            addCombinations(values, size, i + 1, depth + 1, combo, consumer);
        }
    }
}
