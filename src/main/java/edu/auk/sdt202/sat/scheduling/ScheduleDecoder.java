package edu.auk.sdt202.sat.scheduling;

import edu.auk.sdt202.sat.core.Assignment;

import java.util.*;


public final class ScheduleDecoder {

    private ScheduleDecoder() {}

    public record Entry(Course course, TimeSlot slot, Room room) {}

    

    public static Map<TimeSlot, List<Course>> decode(SchedulingInstance instance,
                                                     VariableMap map,
                                                     Assignment assignment) {
        Map<TimeSlot, List<Course>> timetable = new LinkedHashMap<>();
        for (TimeSlot slot : instance.slots()) {
            timetable.put(slot, new ArrayList<>());
        }

        Map<Integer, Integer> adjNext = buildAdjNext(instance);
        int roomCount = Math.min(instance.rooms().size(), map.numRooms());

        for (int i = 0; i < instance.courses().size(); i++) {
            Course course = instance.courses().get(i);
            for (int j = 0; j < instance.slots().size(); j++) {
                for (int r = 0; r < roomCount; r++) {
                    int var = map.variable(i, j, r);
                    if (assignment.isAssigned(var) && assignment.value(var)) {
                        timetable.get(instance.slots().get(j)).add(course);
                        if (course.lectureSlotCount() == 2) {
                            Integer nextJ = adjNext.get(j);
                            if (nextJ != null) {
                                timetable.get(instance.slots().get(nextJ)).add(course);
                            }
                        }
                    }
                }
            }
        }

        return timetable;
    }

    

    public static Map<TimeSlot, List<Entry>> decodeBySlot(SchedulingInstance instance,
                                                          VariableMap map,
                                                          Assignment assignment) {
        Map<TimeSlot, List<Entry>> timetable = new LinkedHashMap<>();
        for (TimeSlot slot : instance.slots()) {
            timetable.put(slot, new ArrayList<>());
        }

        Map<Integer, Integer> adjNext = buildAdjNext(instance);
        int roomCount = Math.min(instance.rooms().size(), map.numRooms());

        for (int i = 0; i < instance.courses().size(); i++) {
            Course course = instance.courses().get(i);
            for (int j = 0; j < instance.slots().size(); j++) {
                for (int r = 0; r < roomCount; r++) {
                    int var = map.variable(i, j, r);
                    if (assignment.isAssigned(var) && assignment.value(var)) {
                        Room room = instance.rooms().get(r);
                        timetable.get(instance.slots().get(j)).add(new Entry(course, instance.slots().get(j), room));
                        if (course.lectureSlotCount() == 2) {
                            Integer nextJ = adjNext.get(j);
                            if (nextJ != null) {
                                timetable.get(instance.slots().get(nextJ))
                                        .add(new Entry(course, instance.slots().get(j), room));
                            }
                        }
                    }
                }
            }
        }

        return timetable;
    }

    
    public static List<Entry> decodeFlat(SchedulingInstance instance,
                                         VariableMap map,
                                         Assignment assignment) {
        List<Entry> entries = new ArrayList<>();
        int roomCount = Math.min(instance.rooms().size(), map.numRooms());

        for (int i = 0; i < instance.courses().size(); i++) {
            for (int j = 0; j < instance.slots().size(); j++) {
                for (int r = 0; r < roomCount; r++) {
                    int var = map.variable(i, j, r);
                    if (assignment.isAssigned(var) && assignment.value(var)) {
                        entries.add(new Entry(instance.courses().get(i), instance.slots().get(j),
                                instance.rooms().get(r)));
                    }
                }
            }
        }

        return entries;
    }

    private static Map<Integer, Integer> buildAdjNext(SchedulingInstance instance) {
        Map<Integer, Integer> adjNext = new HashMap<>();
        for (int[] pair : instance.adjacentSlotPairs()) {
            adjNext.put(pair[0], pair[1]);
        }
        return adjNext;
    }
}
