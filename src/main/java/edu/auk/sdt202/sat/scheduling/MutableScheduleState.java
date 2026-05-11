package edu.auk.sdt202.sat.scheduling;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public final class MutableScheduleState {

    private final List<ScheduleDecoder.Entry> starts;

    public MutableScheduleState(List<ScheduleDecoder.Entry> starts) {
        this.starts = new ArrayList<>(starts);
    }

    public List<ScheduleDecoder.Entry> starts() {
        return Collections.unmodifiableList(starts);
    }

    public void replace(ScheduleDecoder.Entry original, TimeSlot targetSlot, Room targetRoom) {
        int index = starts.indexOf(original);
        if (index < 0) {
            throw new IllegalArgumentException("Scheduled meeting is no longer present.");
        }
        starts.set(index, new ScheduleDecoder.Entry(original.course(), targetSlot, targetRoom));
    }

    public Map<TimeSlot, List<ScheduleDecoder.Entry>> byOccupiedSlot(SchedulingInstance instance) {
        Map<TimeSlot, List<ScheduleDecoder.Entry>> timetable = new LinkedHashMap<>();
        for (TimeSlot slot : instance.slots()) {
            timetable.put(slot, new ArrayList<>());
        }

        Map<Integer, Integer> adjNext = adjacentNext(instance);
        for (ScheduleDecoder.Entry entry : starts) {
            int startIndex = instance.slots().indexOf(entry.slot());
            if (startIndex < 0) continue;
            timetable.get(entry.slot()).add(entry);
            if (entry.course().lectureSlotCount() == 2) {
                Integer next = adjNext.get(startIndex);
                if (next != null) {
                    timetable.get(instance.slots().get(next)).add(entry);
                }
            }
        }
        return timetable;
    }

    static Map<Integer, Integer> adjacentNext(SchedulingInstance instance) {
        Map<Integer, Integer> adjNext = new LinkedHashMap<>();
        for (int[] pair : instance.adjacentSlotPairs()) {
            adjNext.put(pair[0], pair[1]);
        }
        return adjNext;
    }
}
