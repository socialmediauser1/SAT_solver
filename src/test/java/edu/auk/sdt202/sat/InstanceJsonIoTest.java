package edu.auk.sdt202.sat;

import edu.auk.sdt202.sat.io.InstanceJsonIo;
import edu.auk.sdt202.sat.scheduling.SchedulingInstance;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class InstanceJsonIoTest {

    @TempDir
    Path tempDir;

    @Test
    void load_acceptsValidSchedulingJson() throws Exception {
        SchedulingInstance instance = InstanceJsonIo.load(writeJson("""
                {
                  "courses": [
                    {
                      "id": "CS101",
                      "name": "Intro to CS",
                      "instructor": "Kolesnikov",
                      "studentGroups": ["BSCS-Y1"],
                      "lectureSlotCount": 1,
                      "meetingsPerWeek": 2,
                      "preferredDays": {"Mon": 5},
                      "preferredRooms": {"305": 4}
                    }
                  ],
                  "slots": [
                    {"id": 1, "label": "Mon 09:00-10:30", "day": "Mon", "period": 0},
                    {"id": 2, "label": "Tue 09:00-10:30", "day": "Tue", "period": 0}
                  ]
                }
                """));

        assertEquals(1, instance.courses().size());
        assertEquals(2, instance.slots().size());
        assertEquals(6, instance.rooms().size());
        assertEquals(5, instance.courses().getFirst().preferredDays().get("Mon"));
    }

    @Test
    void load_rejectsMalformedJson() {
        IOException error = assertThrows(IOException.class, () -> InstanceJsonIo.load(writeJson("{bad json")));

        assertTrue(error.getMessage().contains("not valid JSON"));
    }

    @Test
    void load_rejectsMissingCoursesArray() {
        IOException error = assertThrows(IOException.class, () -> InstanceJsonIo.load(writeJson("""
                {"slots": [{"id": 1, "label": "Mon 09:00-10:30", "day": "Mon", "period": 0}]}
                """)));

        assertTrue(error.getMessage().contains("'courses' array"));
    }

    @Test
    void load_rejectsInvalidCourseFields() {
        IOException error = assertThrows(IOException.class, () -> InstanceJsonIo.load(writeJson("""
                {
                  "courses": [
                    {
                      "id": "BAD",
                      "name": "",
                      "instructor": "Kolesnikov",
                      "studentGroups": ["BSCS-Y1"],
                      "lectureSlotCount": 3
                    }
                  ],
                  "slots": [{"id": 1, "label": "Mon 09:00-10:30", "day": "Mon", "period": 0}]
                }
                """)));

        assertTrue(error.getMessage().contains("Course BAD"));
    }

    @Test
    void load_rejectsInvalidSlotFields() {
        IOException error = assertThrows(IOException.class, () -> InstanceJsonIo.load(writeJson("""
                {
                  "courses": [
                    {"id": "CS101", "name": "Intro", "instructor": "Kolesnikov", "studentGroups": ["BSCS-Y1"]}
                  ],
                  "slots": [{"id": 1, "label": "Saturday", "day": "Sat", "period": 0}]
                }
                """)));

        assertTrue(error.getMessage().contains("invalid day"));
    }

    @Test
    void load_rejectsInvalidRoomPreference() {
        IOException error = assertThrows(IOException.class, () -> InstanceJsonIo.load(writeJson("""
                {
                  "rooms": ["305"],
                  "courses": [
                    {
                      "id": "CS101",
                      "name": "Intro",
                      "instructor": "Kolesnikov",
                      "studentGroups": ["BSCS-Y1"],
                      "preferredRooms": {"999": 5}
                    }
                  ],
                  "slots": [{"id": 1, "label": "Mon 09:00-10:30", "day": "Mon", "period": 0}]
                }
                """)));

        assertTrue(error.getMessage().contains("unknown key '999'"));
    }

    @Test
    void load_rejectsPreferenceWeightsOutsideOneToFive() {
        IOException error = assertThrows(IOException.class, () -> InstanceJsonIo.load(writeJson("""
                {
                  "courses": [
                    {
                      "id": "CS101",
                      "name": "Intro",
                      "instructor": "Kolesnikov",
                      "studentGroups": ["BSCS-Y1"],
                      "preferredDays": {"Mon": 6}
                    }
                  ],
                  "slots": [{"id": 1, "label": "Mon 09:00-10:30", "day": "Mon", "period": 0}]
                }
                """)));

        assertTrue(error.getMessage().contains("integer from 1 to 5"));
    }

    private Path writeJson(String json) throws IOException {
        Path file = tempDir.resolve("instance.json");
        Files.writeString(file, json);
        return file;
    }
}
