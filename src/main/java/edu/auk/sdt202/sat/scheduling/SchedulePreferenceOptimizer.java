package edu.auk.sdt202.sat.scheduling;

import edu.auk.sdt202.sat.core.CnfFormula;
import edu.auk.sdt202.sat.core.Clause;
import edu.auk.sdt202.sat.solver.SatResult;
import edu.auk.sdt202.sat.solver.SatSolver;
import edu.auk.sdt202.sat.solver.SolverStats;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;


public final class SchedulePreferenceOptimizer {

    public static final int DEFAULT_CANDIDATE_LIMIT = 20;

    private SchedulePreferenceOptimizer() {}

    public record Result(SatResult satResult, int preferenceScore, int candidatesChecked,
                         List<ScheduleDecoder.Entry> scheduledEntries) {
        public Result {
            scheduledEntries = scheduledEntries == null
                    ? List.of()
                    : List.copyOf(scheduledEntries);
        }

        public Result(SatResult satResult, int preferenceScore, int candidatesChecked) {
            this(satResult, preferenceScore, candidatesChecked, List.of());
        }
    }

    public static Result optimize(SchedulingInstance instance,
                                  SchedulingEncoder.EncodedInstance encoded,
                                  Supplier<SatSolver> solverFactory) {
        return optimize(instance, encoded, solverFactory, DEFAULT_CANDIDATE_LIMIT);
    }

    public static Result optimize(SchedulingInstance instance,
                                  SchedulingEncoder.EncodedInstance encoded,
                                  Supplier<SatSolver> solverFactory,
                                  int candidateLimit) {
        CnfFormula working = copyFormula(encoded.formula());
        SatResult best = null;
        int bestScore = Integer.MIN_VALUE;
        int bestEarlyScore = Integer.MIN_VALUE;
        List<ScheduleDecoder.Entry> bestEntries = List.of();
        int checked = 0;

        while (checked < candidateLimit) {
            SatResult candidate = solverFactory.get().solve(working);
            if (!candidate.isSat()) {
                return best == null
                        ? new Result(candidate, 0, checked)
                        : new Result(best, bestScore, checked, bestEntries);
            }

            checked++;
            List<ScheduleDecoder.Entry> modelEntries =
                    ScheduleDecoder.decodeFlat(instance, encoded.map(), candidate.model());
            if (!ScheduleMoveValidator.validateComplete(instance, modelEntries).accepted()) {
                addBlockingClause(working, instance, encoded.map(), modelEntries);
                continue;
            }
            List<ScheduleDecoder.Entry> entries = compactEarlier(instance, modelEntries);
            if (!ScheduleMoveValidator.validateComplete(instance, entries).accepted()) {
                addBlockingClause(working, instance, encoded.map(), modelEntries);
                continue;
            }
            int score = SchedulePreferenceScorer.score(entries);
            int earlyScore = earlySlotScore(instance, entries);
            if (best == null || score > bestScore
                    || (score == bestScore && earlyScore > bestEarlyScore)) {
                best = candidate;
                bestScore = score;
                bestEarlyScore = earlyScore;
                bestEntries = entries;
            }

            addBlockingClause(working, instance, encoded.map(), modelEntries);
        }

        if (best == null) {
            return new Result(SatResult.unsat(new SolverStats()), 0, checked);
        }
        return new Result(best, bestScore == Integer.MIN_VALUE ? 0 : bestScore, checked, bestEntries);
    }

    private static CnfFormula copyFormula(CnfFormula formula) {
        CnfFormula copy = new CnfFormula(formula.numVariables());
        for (Clause clause : formula.clauses()) {
            copy.addClause(new Clause(clause.literals()));
        }
        return copy;
    }

    private static void addBlockingClause(CnfFormula formula,
                                          SchedulingInstance instance,
                                          VariableMap map,
                                          List<ScheduleDecoder.Entry> entries) {
        int[] clause = entries.stream()
                .sorted(Comparator
                        .comparing((ScheduleDecoder.Entry entry) -> entry.course().id())
                        .thenComparingInt(entry -> instance.slots().indexOf(entry.slot()))
                        .thenComparing(entry -> entry.room().id()))
                .mapToInt(entry -> -map.variable(
                        instance.courses().indexOf(entry.course()),
                        instance.slots().indexOf(entry.slot()),
                        instance.rooms().indexOf(entry.room())))
                .toArray();
        formula.addClause(clause);
    }

    private static List<ScheduleDecoder.Entry> compactEarlier(SchedulingInstance instance,
                                                              List<ScheduleDecoder.Entry> entries) {
        List<ScheduleDecoder.Entry> compacted = new ArrayList<>(entries);
        int currentPreferenceScore = SchedulePreferenceScorer.score(compacted);
        boolean improved;

        do {
            improved = false;
            List<ScheduleDecoder.Entry> ordered = new ArrayList<>(compacted);
            ordered.sort(Comparator
                    .comparingInt((ScheduleDecoder.Entry entry) -> instance.slots().indexOf(entry.slot()))
                    .thenComparing(entry -> entry.course().id())
                    .thenComparing(entry -> entry.room().id()));

            for (ScheduleDecoder.Entry entry : ordered) {
                int entryIndex = compacted.indexOf(entry);
                if (entryIndex < 0) continue;

                int currentSlotIndex = instance.slots().indexOf(entry.slot());
                for (int targetIndex = 0; targetIndex < currentSlotIndex; targetIndex++) {
                    TimeSlot targetSlot = instance.slots().get(targetIndex);
                    List<ScheduleDecoder.Entry> proposed = new ArrayList<>(compacted);
                    proposed.set(entryIndex, new ScheduleDecoder.Entry(entry.course(), targetSlot, entry.room()));

                    if (!ScheduleMoveValidator.validateComplete(instance, proposed).accepted()) continue;

                    int proposedPreferenceScore = SchedulePreferenceScorer.score(proposed);
                    if (proposedPreferenceScore < currentPreferenceScore) continue;

                    compacted = proposed;
                    currentPreferenceScore = proposedPreferenceScore;
                    improved = true;
                    break;
                }
                if (improved) break;
            }
        } while (improved);

        return Collections.unmodifiableList(compacted);
    }

    private static int earlySlotScore(SchedulingInstance instance, List<ScheduleDecoder.Entry> entries) {
        int maxIndex = Math.max(0, instance.slots().size() - 1);
        return entries.stream()
                .mapToInt(entry -> maxIndex - instance.slots().indexOf(entry.slot()))
                .sum();
    }
}
