package edu.auk.sdt202.sat.scheduling;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.*;


@JsonIgnoreProperties(ignoreUnknown = true)
public final class Course {

    public static final int LECTURE_SLOT_COUNT = 2;

    private final String      id;
    private final String      name;
    private final String      instructor;
    private final Set<String> studentGroups;
    private final Set<String> teacherAssistants;
    private final int         meetingsPerWeek;
    private final int         lectureSlotCount;
    private final Map<String, Integer> preferredDays;
    private final Map<String, Integer> preferredRooms;

    
    @JsonCreator
    public Course(@JsonProperty("id")                String      id,
                  @JsonProperty("name")              String      name,
                  @JsonProperty("instructor")        String      instructor,
                  @JsonProperty("studentGroups")     Set<String> studentGroups,
                  @JsonProperty("teacherAssistants") Set<String> teacherAssistants,
                  @JsonProperty("meetingsPerWeek")   Integer     meetingsPerWeek,
                  @JsonProperty("lectureSlotCount")  Integer     lectureSlotCount,
                  @JsonProperty("preferredDays")     Map<String, Integer> preferredDays,
                  @JsonProperty("preferredRooms")    Map<String, Integer> preferredRooms) {
        this(id, name, instructor, studentGroups, teacherAssistants,
                normalizeMeetingsPerWeek(meetingsPerWeek), normalizeLectureSlotCount(lectureSlotCount),
                preferredDays, preferredRooms, true);
    }

    
    public Course(String id, String name, String instructor, Set<String> studentGroups) {
        this(id, name, instructor, studentGroups, null, 1);
    }

    public Course(String id, String name, String instructor, Set<String> studentGroups,
                  Set<String> teacherAssistants, int meetingsPerWeek) {
        this(id, name, instructor, studentGroups, teacherAssistants,
                meetingsPerWeek, LECTURE_SLOT_COUNT);
    }

    public Course(String id, String name, String instructor, Set<String> studentGroups,
                  Set<String> teacherAssistants, int meetingsPerWeek, int lectureSlotCount) {
        this(id, name, instructor, studentGroups, teacherAssistants,
                meetingsPerWeek, lectureSlotCount, null, null);
    }

    public Course(String id, String name, String instructor, Set<String> studentGroups,
                  Set<String> teacherAssistants, int meetingsPerWeek, int lectureSlotCount,
                  Map<String, Integer> preferredDays, Map<String, Integer> preferredRooms) {
        this(id, name, instructor, studentGroups, teacherAssistants,
                normalizeMeetingsPerWeek(meetingsPerWeek), normalizeLectureSlotCount(lectureSlotCount),
                preferredDays, preferredRooms, true);
    }

    private Course(String id, String name, String instructor, Set<String> studentGroups,
                   Set<String> teacherAssistants, int meetingsPerWeek, int lectureSlotCount,
                   Map<String, Integer> preferredDays, Map<String, Integer> preferredRooms,
                   boolean normalized) {
        this.id                = id;
        this.name              = name;
        this.instructor        = instructor;
        this.studentGroups     = unmodifiable(studentGroups);
        this.teacherAssistants = unmodifiable(teacherAssistants);
        this.meetingsPerWeek   = meetingsPerWeek;
        this.lectureSlotCount  = lectureSlotCount;
        this.preferredDays     = unmodifiableMap(preferredDays);
        this.preferredRooms    = unmodifiableMap(preferredRooms);
    }

    @JsonProperty("id")                public String      id()                { return id; }
    @JsonProperty("name")              public String      name()              { return name; }
    @JsonProperty("instructor")        public String      instructor()        { return instructor; }
    @JsonProperty("studentGroups")     public Set<String> studentGroups()     { return studentGroups; }
    @JsonProperty("teacherAssistants") public Set<String> teacherAssistants() { return teacherAssistants; }
    @JsonProperty("meetingsPerWeek")   public int         meetingsPerWeek()   { return meetingsPerWeek; }
    @JsonProperty("lectureSlotCount")  public int         lectureSlotCount()  { return lectureSlotCount; }
    @JsonProperty("preferredDays")     public Map<String, Integer> preferredDays()  { return preferredDays; }
    @JsonProperty("preferredRooms")    public Map<String, Integer> preferredRooms() { return preferredRooms; }

    @Override
    public String toString() { return id + " - " + name; }

    private static Set<String> unmodifiable(Set<String> s) {
        return s == null
            ? Collections.emptySet()
            : Collections.unmodifiableSet(new LinkedHashSet<>(s));
    }

    private static Map<String, Integer> unmodifiableMap(Map<String, Integer> map) {
        if (map == null || map.isEmpty()) return Collections.emptyMap();
        Map<String, Integer> copy = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : map.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                copy.put(entry.getKey(), entry.getValue());
            }
        }
        return Collections.unmodifiableMap(copy);
    }

    private static int normalizeMeetingsPerWeek(Integer meetingsPerWeek) {
        if (meetingsPerWeek == null) return 1;
        if (meetingsPerWeek == 1 || meetingsPerWeek == 2) return meetingsPerWeek;
        throw new IllegalArgumentException("meetingsPerWeek must be 1 or 2");
    }

    private static int normalizeLectureSlotCount(Integer lectureSlotCount) {
        if (lectureSlotCount == null) return LECTURE_SLOT_COUNT;
        if (lectureSlotCount == 1 || lectureSlotCount == LECTURE_SLOT_COUNT) return lectureSlotCount;
        throw new IllegalArgumentException("lectureSlotCount must be 1 or 2");
    }
}
