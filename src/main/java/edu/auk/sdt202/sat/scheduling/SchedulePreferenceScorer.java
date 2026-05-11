package edu.auk.sdt202.sat.scheduling;

import java.util.List;
import java.util.Map;


public final class SchedulePreferenceScorer {

    private SchedulePreferenceScorer() {}

    public static int score(List<ScheduleDecoder.Entry> entries) {
        int score = 0;
        for (ScheduleDecoder.Entry entry : entries) {
            Course course = entry.course();
            TimeSlot slot = entry.slot();
            if (slot.day() != null) {
                score += course.preferredDays().getOrDefault(slot.day(), 0);
            }
            if (entry.room() != null) {
                score += course.preferredRooms().getOrDefault(entry.room().id(), 0);
            }
        }
        return score;
    }

    public static int scoreBySlot(Map<TimeSlot, List<ScheduleDecoder.Entry>> entriesBySlot) {
        return entriesBySlot.values().stream()
                .mapToInt(SchedulePreferenceScorer::score)
                .sum();
    }
}
