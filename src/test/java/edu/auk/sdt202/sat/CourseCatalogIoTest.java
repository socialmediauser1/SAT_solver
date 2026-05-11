package edu.auk.sdt202.sat;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.auk.sdt202.sat.io.CourseCatalogIo;
import edu.auk.sdt202.sat.scheduling.Course;
import edu.auk.sdt202.sat.scheduling.Room;
import edu.auk.sdt202.sat.scheduling.SchedulingInstance;
import edu.auk.sdt202.sat.scheduling.TimeSlot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CourseCatalogIoTest {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    @Test
    void defaultCatalog_loadsCoursesWithAssignedStaffAndGroups() throws Exception {
        List<Course> courses = CourseCatalogIo.loadDefaultCatalog();

        Course cs201 = courses.stream()
                .filter(course -> course.id().equals("CS201"))
                .findFirst()
                .orElseThrow();

        assertFalse(courses.isEmpty());
        assertEquals("Kolesnikov", cs201.instructor());
        assertTrue(cs201.teacherAssistants().contains("Marchenko"));
        assertTrue(cs201.teacherAssistants().contains("Sydor"));
        assertTrue(cs201.studentGroups().contains("BSCS-Y2"));
        assertEquals(2, cs201.lectureSlotCount());
        assertEquals(2, cs201.meetingsPerWeek());
        assertEquals(4, cs201.preferredDays().get("Tue"));
        assertEquals(5, cs201.preferredRooms().get("310"));

        Course eng101 = courses.stream()
                .filter(course -> course.id().equals("ENG101"))
                .findFirst()
                .orElseThrow();
        assertEquals(1, eng101.lectureSlotCount());
    }

    @Test
    void courseJson_loadsExplicitLectureSlotCount() throws Exception {
        Course course = MAPPER.readValue("""
                {
                  "id": "ONE",
                  "name": "One Slot",
                  "instructor": "Alice",
                  "studentGroups": ["G1"],
                  "lectureSlotCount": 1
                }
                """, Course.class);

        assertEquals(1, course.lectureSlotCount());
    }

    @Test
    void courseJson_defaultsMissingLectureSlotCountToTwo() throws Exception {
        Course course = MAPPER.readValue("""
                {
                  "id": "LEGACY",
                  "name": "Legacy",
                  "instructor": "Alice",
                  "studentGroups": ["G1"]
                }
                """, Course.class);

        assertEquals(2, course.lectureSlotCount());
        assertTrue(course.preferredDays().isEmpty());
        assertTrue(course.preferredRooms().isEmpty());
    }

    @Test
    void courseJson_loadsExplicitProfessorPreferences() throws Exception {
        Course course = MAPPER.readValue("""
                {
                  "id": "PREF",
                  "name": "Preference Course",
                  "instructor": "Alice",
                  "studentGroups": ["G1"],
                  "preferredDays": {"Mon": 5, "Fri": 1},
                  "preferredRooms": {"305": 4}
                }
                """, Course.class);

        assertEquals(Map.of("Mon", 5, "Fri", 1), course.preferredDays());
        assertEquals(Map.of("305", 4), course.preferredRooms());
    }

    @Test
    void instanceJson_defaultsMissingRoomsToUniversityRooms() throws Exception {
        SchedulingInstance instance = MAPPER.readValue("""
                {
                  "courses": [
                    {
                      "id": "LEGACY",
                      "name": "Legacy",
                      "instructor": "Alice",
                      "studentGroups": ["G1"]
                    }
                  ],
                  "slots": [
                    {"id": 1, "label": "Mon 09:00", "day": "Mon", "period": 0}
                  ]
                }
                """, SchedulingInstance.class);

        assertEquals(List.of("305", "301", "310", "311", "410", "405"),
                instance.rooms().stream().map(Room::id).toList());
    }

    @Test
    void instanceJson_serializesRoomList() throws Exception {
        SchedulingInstance instance = new SchedulingInstance(
                List.of(new Course("ONE", "One", "Alice", Set.of("G1"))),
                List.of(new TimeSlot(1, "Mon 09:00", "Mon", 0)));

        String json = MAPPER.writeValueAsString(instance);

        assertTrue(json.contains("\"rooms\""));
        assertTrue(json.contains("\"305\""));
        assertTrue(json.contains("\"405\""));
    }
}
