package edu.auk.sdt202.sat.scheduling;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.*;


public final class SchedulingInstance {

    private final List<Course>   courses;
    private final List<TimeSlot> slots;
    private final List<Room>     rooms;

    @JsonCreator
    public SchedulingInstance(@JsonProperty("courses") List<Course>   courses,
                              @JsonProperty("slots")   List<TimeSlot> slots,
                              @JsonProperty("rooms")   List<Room>     rooms) {
        this.courses = Collections.unmodifiableList(new ArrayList<>(
                courses == null ? Collections.emptyList() : courses));
        this.slots   = Collections.unmodifiableList(new ArrayList<>(
                slots == null ? Collections.emptyList() : slots));
        this.rooms   = Collections.unmodifiableList(new ArrayList<>(
                rooms == null || rooms.isEmpty() ? Room.DEFAULT_ROOMS : rooms));
    }

    public SchedulingInstance(List<Course> courses, List<TimeSlot> slots) {
        this(courses, slots, null);
    }

    @JsonProperty("courses") public List<Course>   courses() { return courses; }
    @JsonProperty("slots")   public List<TimeSlot> slots()   { return slots; }
    @JsonProperty("rooms")   public List<Room>     rooms()   { return rooms; }

    

    public List<int[]> coursesSharingInstructor() {
        List<int[]> pairs = new ArrayList<>();
        for (int i = 0; i < courses.size(); i++)
            for (int j = i + 1; j < courses.size(); j++)
                if (courses.get(i).instructor().equals(courses.get(j).instructor()))
                    pairs.add(new int[]{i, j});
        return pairs;
    }

    

    public List<int[]> coursesSharingStudents() {
        List<int[]> pairs = new ArrayList<>();
        for (int i = 0; i < courses.size(); i++) {
            for (int j = i + 1; j < courses.size(); j++) {
                Set<String> a = courses.get(i).studentGroups();
                Set<String> b = courses.get(j).studentGroups();
                if (!Collections.disjoint(a, b))
                    pairs.add(new int[]{i, j});
            }
        }
        return pairs;
    }

    

    public List<int[]> coursesSharingTA() {
        List<int[]> pairs = new ArrayList<>();
        for (int i = 0; i < courses.size(); i++) {
            for (int j = i + 1; j < courses.size(); j++) {
                Set<String> a = courses.get(i).teacherAssistants();
                Set<String> b = courses.get(j).teacherAssistants();
                if (!a.isEmpty() && !Collections.disjoint(a, b))
                    pairs.add(new int[]{i, j});
            }
        }
        return pairs;
    }

    

    public List<int[]> adjacentSlotPairs() {
        List<int[]> pairs = new ArrayList<>();
        for (int j = 0; j < slots.size(); j++) {
            for (int jp = 0; jp < slots.size(); jp++) {
                if (j != jp && slots.get(j).isAdjacentTo(slots.get(jp)))
                    pairs.add(new int[]{j, jp});
            }
        }
        return pairs;
    }
}
