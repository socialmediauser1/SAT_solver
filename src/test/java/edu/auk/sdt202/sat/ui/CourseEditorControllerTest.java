package edu.auk.sdt202.sat.ui;

import edu.auk.sdt202.sat.scheduling.Course;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CourseEditorControllerTest {

    @Test
    void copyPreservesPreferencesFromCatalogCourse() {
        Course course = new Course("PREF", "Preference Course", "Alice", Set.of("G1"), Set.of("TA"),
                2, 1, Map.of("Tue", 4), Map.of("R1", 5));

        Course copy = CourseEditorController.copy(course);

        assertEquals(course.preferredDays(), copy.preferredDays());
        assertEquals(course.preferredRooms(), copy.preferredRooms());
    }
}
