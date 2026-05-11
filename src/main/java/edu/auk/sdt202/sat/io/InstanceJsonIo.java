package edu.auk.sdt202.sat.io;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.auk.sdt202.sat.scheduling.Room;
import edu.auk.sdt202.sat.scheduling.SchedulingInstance;
import edu.auk.sdt202.sat.scheduling.TimeSlot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public final class InstanceJsonIo {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    private static final Set<String> VALID_DAYS = Set.of(TimeSlot.DAYS);
    private static final Set<String> DEFAULT_ROOM_IDS = new LinkedHashSet<>(
            Room.DEFAULT_ROOMS.stream().map(Room::id).toList());

    private InstanceJsonIo() {}

    public static SchedulingInstance load(Path path) throws IOException {
        if (path == null || !Files.isRegularFile(path)) {
            throw new IOException("Choose an existing .json file.");
        }

        JsonNode root;
        try {
            root = MAPPER.readTree(path.toFile());
        } catch (JsonProcessingException e) {
            throw new IOException("The selected file is not valid JSON: " + e.getOriginalMessage(), e);
        }

        validateRoot(root);

        try {
            SchedulingInstance instance = MAPPER.treeToValue(root, SchedulingInstance.class);
            validateInstance(instance);
            return instance;
        } catch (JsonProcessingException | IllegalArgumentException e) {
            throw new IOException("The selected JSON could not be read as a scheduling instance: "
                    + rootMessage(e), e);
        }
    }

    private static void validateRoot(JsonNode root) throws IOException {
        if (root == null || !root.isObject()) {
            throw new IOException("Scheduling JSON must be a JSON object.");
        }

        Set<String> roomIds = validateRooms(root.path("rooms"));
        JsonNode courses = requiredArray(root, "courses");
        JsonNode slots = requiredArray(root, "slots");
        if (courses.isEmpty()) {
            throw new IOException("Scheduling JSON must contain at least one course.");
        }
        if (slots.isEmpty()) {
            throw new IOException("Scheduling JSON must contain at least one time slot.");
        }

        validateCourses(courses, roomIds);
        validateSlots(slots);
    }

    private static JsonNode requiredArray(JsonNode root, String name) throws IOException {
        JsonNode node = root.path(name);
        if (!node.isArray()) {
            throw new IOException("Scheduling JSON must contain a '" + name + "' array.");
        }
        return node;
    }

    private static Set<String> validateRooms(JsonNode rooms) throws IOException {
        if (rooms.isMissingNode() || rooms.isNull()) {
            return DEFAULT_ROOM_IDS;
        }
        if (!rooms.isArray() || rooms.isEmpty()) {
            throw new IOException("'rooms' must be a non-empty array of room ids.");
        }

        Set<String> ids = new LinkedHashSet<>();
        for (JsonNode room : rooms) {
            if (!room.isTextual() || room.asText().isBlank()) {
                throw new IOException("Each room id must be a non-empty string.");
            }
            if (!ids.add(room.asText())) {
                throw new IOException("Duplicate room id: " + room.asText());
            }
        }
        return ids;
    }

    private static void validateCourses(JsonNode courses, Set<String> roomIds) throws IOException {
        Set<String> ids = new LinkedHashSet<>();
        for (int i = 0; i < courses.size(); i++) {
            JsonNode course = courses.get(i);
            if (!course.isObject()) {
                throw new IOException("Course #" + (i + 1) + " must be a JSON object.");
            }

            String id = requiredText(course, "id", "Course #" + (i + 1));
            if (!ids.add(id)) {
                throw new IOException("Duplicate course id: " + id);
            }
            requiredText(course, "name", "Course " + id);
            requiredText(course, "instructor", "Course " + id);
            requiredTextArray(course.path("studentGroups"), "studentGroups", "Course " + id, true);
            requiredTextArray(course.path("teacherAssistants"), "teacherAssistants", "Course " + id, false);
            optionalInt(course, "meetingsPerWeek", "Course " + id, Set.of(1, 2));
            optionalInt(course, "lectureSlotCount", "Course " + id, Set.of(1, 2));
            validatePreferenceMap(course.path("preferredDays"), "preferredDays", "Course " + id, VALID_DAYS);
            validatePreferenceMap(course.path("preferredRooms"), "preferredRooms", "Course " + id, roomIds);
        }
    }

    private static void validateSlots(JsonNode slots) throws IOException {
        Set<Integer> ids = new LinkedHashSet<>();
        Set<String> positions = new LinkedHashSet<>();
        for (int i = 0; i < slots.size(); i++) {
            JsonNode slot = slots.get(i);
            if (!slot.isObject()) {
                throw new IOException("Time slot #" + (i + 1) + " must be a JSON object.");
            }
            String prefix = "Time slot #" + (i + 1);
            JsonNode idNode = slot.path("id");
            if (!idNode.isInt() || idNode.asInt() <= 0) {
                throw new IOException(prefix + " must have a positive integer id.");
            }
            if (!ids.add(idNode.asInt())) {
                throw new IOException("Duplicate time slot id: " + idNode.asInt());
            }
            requiredText(slot, "label", prefix);
            String day = requiredText(slot, "day", prefix);
            if (!VALID_DAYS.contains(day)) {
                throw new IOException(prefix + " has invalid day '" + day + "'. Use one of "
                        + String.join(", ", TimeSlot.DAYS) + ".");
            }
            JsonNode period = slot.path("period");
            if (!period.isInt() || period.asInt() < 0 || period.asInt() >= TimeSlot.PERIOD_LABELS.length) {
                throw new IOException(prefix + " must have period from 0 to "
                        + (TimeSlot.PERIOD_LABELS.length - 1) + ".");
            }
            if (!positions.add(day + ":" + period.asInt())) {
                throw new IOException("Duplicate time slot position: " + day + " period " + period.asInt());
            }
        }
    }

    private static String requiredText(JsonNode node, String field, String prefix) throws IOException {
        JsonNode value = node.path(field);
        if (!value.isTextual() || value.asText().isBlank()) {
            throw new IOException(prefix + " must have a non-empty '" + field + "' string.");
        }
        return value.asText();
    }

    private static void requiredTextArray(JsonNode array,
                                          String field,
                                          String prefix,
                                          boolean required) throws IOException {
        if (array.isMissingNode() || array.isNull()) {
            if (required) {
                throw new IOException(prefix + " must have a non-empty '" + field + "' array.");
            }
            return;
        }
        if (!array.isArray() || (required && array.isEmpty())) {
            throw new IOException(prefix + " must have a " + (required ? "non-empty " : "") + "'" + field + "' array.");
        }
        for (JsonNode item : array) {
            if (!item.isTextual() || item.asText().isBlank()) {
                throw new IOException(prefix + " has an invalid '" + field + "' entry.");
            }
        }
    }

    private static void optionalInt(JsonNode node,
                                    String field,
                                    String prefix,
                                    Set<Integer> allowed) throws IOException {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull()) return;
        if (!value.isInt() || !allowed.contains(value.asInt())) {
            throw new IOException(prefix + " field '" + field + "' must be one of " + allowed + ".");
        }
    }

    private static void validatePreferenceMap(JsonNode node,
                                              String field,
                                              String prefix,
                                              Set<String> allowedKeys) throws IOException {
        if (node.isMissingNode() || node.isNull()) return;
        if (!node.isObject()) {
            throw new IOException(prefix + " field '" + field + "' must be an object.");
        }
        var fields = node.fields();
        while (fields.hasNext()) {
            var entry = fields.next();
            if (!allowedKeys.contains(entry.getKey())) {
                throw new IOException(prefix + " field '" + field + "' contains unknown key '" + entry.getKey() + "'.");
            }
            JsonNode weight = entry.getValue();
            if (!weight.isInt() || weight.asInt() < 1 || weight.asInt() > 5) {
                throw new IOException(prefix + " preference '" + entry.getKey() + "' in '" + field
                        + "' must be an integer from 1 to 5.");
            }
        }
    }

    private static void validateInstance(SchedulingInstance instance) {
        Objects.requireNonNull(instance, "Scheduling instance is missing");
        if (instance.courses().isEmpty()) {
            throw new IllegalArgumentException("Scheduling instance has no courses");
        }
        if (instance.slots().isEmpty()) {
            throw new IllegalArgumentException("Scheduling instance has no time slots");
        }
        if (instance.rooms().isEmpty()) {
            throw new IllegalArgumentException("Scheduling instance has no rooms");
        }
    }

    private static String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? throwable.getClass().getSimpleName() : current.getMessage();
    }
}
