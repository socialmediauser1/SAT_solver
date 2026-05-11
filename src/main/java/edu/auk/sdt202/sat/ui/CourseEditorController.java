package edu.auk.sdt202.sat.ui;

import edu.auk.sdt202.sat.io.CourseCatalogIo;
import edu.auk.sdt202.sat.scheduling.Course;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


public class CourseEditorController {

    @FXML private ComboBox<Course> comboCourse;
    @FXML private TextField        fieldId;
    @FXML private TextField        fieldName;
    @FXML private TextField        fieldInstructor;
    @FXML private TextField        fieldTA;
    @FXML private TextField        fieldGroups;
    @FXML private TextField        fieldDuration;
    @FXML private TextField        fieldMeetings;

    private final List<Course> catalog = new ArrayList<>();
    private Course result;

    @FXML
    public void initialize() {
        configureCourseDropdown();
        loadCatalog();
        comboCourse.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldValue, newValue) -> showCourse(newValue));
        if (!catalog.isEmpty()) {
            comboCourse.getSelectionModel().selectFirst();
        }
    }

    public void setCourse(Course course) {
        Course match = catalog.stream()
                .filter(c -> c.id().equals(course.id()))
                .findFirst()
                .orElseGet(() -> {
                    catalog.add(course);
                    comboCourse.getItems().add(course);
                    return course;
                });
        comboCourse.getSelectionModel().select(match);
    }

    public Course getResult() { return result; }

    @FXML
    private void onOk() {
        Course selected = comboCourse.getValue();
        if (selected == null) {
            new Alert(Alert.AlertType.ERROR, "Select a course from the catalog.").showAndWait();
            return;
        }

        result = copy(selected);
        close();
    }

    @FXML
    private void onCancel() { close(); }

    private void close() {
        ((Stage) comboCourse.getScene().getWindow()).close();
    }

    private void configureCourseDropdown() {
        comboCourse.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);
                setText(empty || course == null ? null : displayName(course));
            }
        });
        comboCourse.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);
                setText(empty || course == null ? null : displayName(course));
            }
        });
    }

    private void loadCatalog() {
        try {
            catalog.addAll(CourseCatalogIo.loadDefaultCatalog());
            comboCourse.getItems().setAll(catalog);
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR,
                    "Could not load course catalog: " + e.getMessage()).showAndWait();
        }
    }

    private void showCourse(Course course) {
        fieldId.setText(course == null ? "" : course.id());
        fieldName.setText(course == null ? "" : course.name());
        fieldInstructor.setText(course == null ? "" : course.instructor());
        fieldTA.setText(course == null ? "" : valueList(course.teacherAssistants()));
        fieldGroups.setText(course == null ? "" : valueList(course.studentGroups()));
        fieldDuration.setText(course == null ? "" : durationLabel(course));
        fieldMeetings.setText(course == null ? "" :
                course.meetingsPerWeek() == 2 ? "2 meetings" : "1 meeting");
    }

    private static String displayName(Course course) {
        return course.id() + " - " + course.name();
    }

    private static String valueList(Iterable<String> values) {
        List<String> list = new ArrayList<>();
        values.forEach(list::add);
        return list.isEmpty() ? "None" : String.join(", ", list);
    }

    private static String durationLabel(Course course) {
        return course.lectureSlotCount() == 1
                ? "1 slot (1.5 h)"
                : "2 slots (3 h, consecutive)";
    }

    static Course copy(Course course) {
        return new Course(course.id(), course.name(), course.instructor(),
                course.studentGroups(), course.teacherAssistants(),
                course.meetingsPerWeek(), course.lectureSlotCount(),
                course.preferredDays(), course.preferredRooms());
    }
}
