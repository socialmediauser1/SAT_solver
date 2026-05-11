package edu.auk.sdt202.sat.scheduling;

import java.util.*;


public final class ScheduleMoveValidator {

    private ScheduleMoveValidator() {}

    public record Result(boolean accepted, String reason) {}

    public static Result validateMove(SchedulingInstance instance,
                                      List<ScheduleDecoder.Entry> currentStarts,
                                      ScheduleDecoder.Entry moving,
                                      TimeSlot targetSlot,
                                      Room targetRoom) {
        if (!currentStarts.contains(moving)) {
            return reject("That meeting is no longer in the current timetable.");
        }
        if (!instance.slots().contains(targetSlot)) {
            return reject("Target slot is not part of the current timetable.");
        }
        if (!instance.rooms().contains(targetRoom)) {
            return reject("Target room is not available.");
        }

        List<ScheduleDecoder.Entry> proposed = new ArrayList<>(currentStarts);
        proposed.set(proposed.indexOf(moving), new ScheduleDecoder.Entry(moving.course(), targetSlot, targetRoom));
        return validateComplete(instance, proposed);
    }

    public static Result validateComplete(SchedulingInstance instance,
                                          List<ScheduleDecoder.Entry> starts) {
        Map<Integer, Integer> adjNext = MutableScheduleState.adjacentNext(instance);

        for (ScheduleDecoder.Entry entry : starts) {
            int startIndex = instance.slots().indexOf(entry.slot());
            if (startIndex < 0) return reject(entry.course().id() + " starts in an unavailable slot.");
            if (!instance.rooms().contains(entry.room())) return reject(entry.course().id() + " uses an unavailable room.");
            if (entry.course().lectureSlotCount() == 2 && !adjNext.containsKey(startIndex)) {
                return reject(entry.course().id() + " needs a same-day adjacent slot for a 3h lecture.");
            }
        }

        for (int i = 0; i < starts.size(); i++) {
            ScheduleDecoder.Entry a = starts.get(i);
            for (int j = i + 1; j < starts.size(); j++) {
                ScheduleDecoder.Entry b = starts.get(j);
                if (a.course() == b.course() && sameKnownDay(a.slot(), b.slot())) {
                    return reject(a.course().id() + " already has a meeting on " + a.slot().day() + ".");
                }
                if (!overlaps(instance, adjNext, a, b)) continue;
                if (a.room().equals(b.room())) {
                    return reject("Room " + a.room().id() + " is already occupied at that time.");
                }
                if (a.course().instructor().equals(b.course().instructor())) {
                    return reject("Instructor " + a.course().instructor() + " already teaches at that time.");
                }
                if (!Collections.disjoint(a.course().studentGroups(), b.course().studentGroups())) {
                    return reject("Student group conflict with " + b.course().id() + ".");
                }
                if (!a.course().teacherAssistants().isEmpty()
                        && !Collections.disjoint(a.course().teacherAssistants(), b.course().teacherAssistants())) {
                    return reject("Teaching assistant conflict with " + b.course().id() + ".");
                }
            }
        }

        return new Result(true, "");
    }

    private static boolean overlaps(SchedulingInstance instance,
                                    Map<Integer, Integer> adjNext,
                                    ScheduleDecoder.Entry a,
                                    ScheduleDecoder.Entry b) {
        return !Collections.disjoint(occupiedSlots(instance, adjNext, a), occupiedSlots(instance, adjNext, b));
    }

    private static Set<Integer> occupiedSlots(SchedulingInstance instance,
                                              Map<Integer, Integer> adjNext,
                                              ScheduleDecoder.Entry entry) {
        int start = instance.slots().indexOf(entry.slot());
        if (entry.course().lectureSlotCount() == 2) {
            Integer next = adjNext.get(start);
            return next == null ? Set.of(start) : Set.of(start, next);
        }
        return Set.of(start);
    }

    private static boolean sameKnownDay(TimeSlot a, TimeSlot b) {
        return a.day() != null && a.day().equals(b.day());
    }

    private static Result reject(String reason) {
        return new Result(false, reason);
    }
}
