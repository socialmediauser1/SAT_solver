package edu.auk.sdt202.sat.io;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.auk.sdt202.sat.scheduling.Course;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;


public final class CourseCatalogIo {

    private static final String DEFAULT_RESOURCE =
            "/catalog/course_catalog.json";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private CourseCatalogIo() {}

    public static List<Course> loadDefaultCatalog() throws IOException {
        try (InputStream in = CourseCatalogIo.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in == null) {
                throw new IOException("Missing course catalog resource: " + DEFAULT_RESOURCE);
            }
            return loadCatalog(in);
        }
    }

    static List<Course> loadCatalog(InputStream input) throws IOException {
        JsonNode root = MAPPER.readTree(input);
        JsonNode courses = root.path("courses");
        if (!courses.isArray()) {
            throw new IOException("Course catalog must contain a 'courses' array.");
        }

        List<Course> result = new ArrayList<>();
        for (JsonNode node : courses) {
            result.add(MAPPER.treeToValue(node, Course.class));
        }
        return List.copyOf(result);
    }
}
