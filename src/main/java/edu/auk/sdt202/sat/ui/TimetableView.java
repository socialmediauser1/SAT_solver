package edu.auk.sdt202.sat.ui;

import edu.auk.sdt202.sat.scheduling.Course;
import edu.auk.sdt202.sat.scheduling.Room;
import edu.auk.sdt202.sat.scheduling.ScheduleDecoder;
import edu.auk.sdt202.sat.scheduling.TimeSlot;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Alert;
import javafx.scene.Cursor;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.*;

import java.util.*;


public class TimetableView extends ScrollPane {

    private static final String[] PALETTE = {
        "#3B82C4", "#E76F51", "#2A9D8F", "#8E5CF7",
        "#D97706", "#2F855A", "#C05621", "#64748B",
        "#B83280", "#0F766E"
    };

    private final GridPane grid = new GridPane();
    private final Map<String, ScheduleDecoder.Entry> dragEntries = new HashMap<>();
    private MoveHandler moveHandler;

    public TimetableView() {
        setContent(grid);
        setFitToWidth(true);
        setFitToHeight(true);
        grid.setHgap(1);
        grid.setVgap(1);
        grid.setPadding(new Insets(1));
        grid.setStyle("-fx-background-color: #d9e2ec;");
        showEmpty(List.of());
    }

    public void showEmpty(List<TimeSlot> slots) {
        buildGrid(slots, null, null, false);
    }

    public void showSchedule(List<TimeSlot> slots,
                             Map<TimeSlot, List<Course>> timetable,
                             Map<String, Integer> colorMap) {
        buildGrid(slots, toEntries(timetable), colorMap, false);
    }

    public void showScheduleEntries(List<TimeSlot> slots,
                                    Map<TimeSlot, List<ScheduleDecoder.Entry>> timetable,
                                    Map<String, Integer> colorMap) {
        buildGrid(slots, timetable, colorMap, false);
    }

    public void showUnsat(List<TimeSlot> slots) {
        buildGrid(slots, null, null, true);
    }

    public void setMoveHandler(MoveHandler moveHandler) {
        this.moveHandler = moveHandler;
    }

    private void buildGrid(List<TimeSlot> slots,
                           Map<TimeSlot, List<ScheduleDecoder.Entry>> timetable,
                           Map<String, Integer> colorMap,
                           boolean unsat) {
        grid.getChildren().clear();
        grid.getColumnConstraints().clear();
        grid.getRowConstraints().clear();
        dragEntries.clear();

        if (slots.isEmpty()) {
            Label ph = new Label("No time slots defined. Add slots and courses, then click Solve.");
            ph.setStyle("-fx-text-fill: #627d98; -fx-font-size: 13px; -fx-padding: 20; -fx-background-color: white;");
            grid.add(ph, 0, 0);
            return;
        }

        boolean hasStructured = slots.stream().anyMatch(s -> s.day() != null);
        if (!hasStructured) {
            buildFlatGrid(slots, timetable, colorMap, unsat);
            return;
        }

        Set<String> daySet = new LinkedHashSet<>();
        Set<Integer> periodSet = new TreeSet<>();
        for (TimeSlot s : slots) {
            if (s.day() != null) {
                daySet.add(s.day());
                periodSet.add(s.period());
            }
        }

        List<String> days = new ArrayList<>();
        for (String d : TimeSlot.DAYS) {
            if (daySet.contains(d)) days.add(d);
        }
        List<Integer> periods = new ArrayList<>(periodSet);

        Map<String, TimeSlot> slotMap = new HashMap<>();
        for (TimeSlot s : slots) {
            if (s.day() != null) slotMap.put(s.day() + "-" + s.period(), s);
        }

        ColumnConstraints periodCol = new ColumnConstraints(104, 116, 124);
        periodCol.setHgrow(Priority.NEVER);
        grid.getColumnConstraints().add(periodCol);
        for (int i = 0; i < days.size(); i++) {
            ColumnConstraints cc = new ColumnConstraints(150, 190, Double.MAX_VALUE);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        RowConstraints hdr = new RowConstraints(40, 40, 40);
        hdr.setVgrow(Priority.NEVER);
        grid.getRowConstraints().add(hdr);
        for (int i = 0; i < periods.size(); i++) {
            RowConstraints rc = new RowConstraints(82, 108, Double.MAX_VALUE);
            rc.setVgrow(Priority.ALWAYS);
            grid.getRowConstraints().add(rc);
        }

        grid.add(headerCell("", "#1f2933", "white", 12), 0, 0);
        for (int d = 0; d < days.size(); d++) {
            grid.add(headerCell(days.get(d), "#243b53", "white", 14), d + 1, 0);
        }

        for (int p = 0; p < periods.size(); p++) {
            int period = periods.get(p);
            String periodLabel = (period < TimeSlot.PERIOD_LABELS.length)
                ? TimeSlot.PERIOD_LABELS[period]
                : "Period " + period;

            grid.add(headerCell(periodLabel, "#f1f5f9", "#334e68", 10), 0, p + 1);

            for (int d = 0; d < days.size(); d++) {
                TimeSlot slot = slotMap.get(days.get(d) + "-" + period);
                VBox cell = slot == null ? unavailableCell()
                    : timetable == null ? emptyCell()
                    : courseCell(slot, timetable.getOrDefault(slot, List.of()), colorMap);
                grid.add(cell, d + 1, p + 1);
            }
        }

        if (unsat) {
            grid.getRowConstraints().add(new RowConstraints(Region.USE_COMPUTED_SIZE));
            grid.add(unsatBanner(), 0, periods.size() + 1, days.size() + 1, 1);
        }
    }

    private void buildFlatGrid(List<TimeSlot> slots,
                               Map<TimeSlot, List<ScheduleDecoder.Entry>> timetable,
                               Map<String, Integer> colorMap,
                               boolean unsat) {
        for (int j = 0; j < slots.size(); j++) {
            ColumnConstraints cc = new ColumnConstraints(145, 170, Double.MAX_VALUE);
            cc.setHgrow(Priority.SOMETIMES);
            grid.getColumnConstraints().add(cc);
            grid.add(headerCell(slots.get(j).label(), "#243b53", "white", 11), j, 0);
            VBox c = timetable == null ? emptyCell()
                : courseCell(slots.get(j), timetable.getOrDefault(slots.get(j), List.of()), colorMap);
            grid.add(c, j, 1);
        }
        if (unsat) grid.add(unsatBanner(), 0, 2, slots.size(), 1);
    }

    private Label headerCell(String text, String bg, String fg, int fontSize) {
        Label l = new Label(text);
        l.setMaxWidth(Double.MAX_VALUE);
        l.setMaxHeight(Double.MAX_VALUE);
        l.setAlignment(Pos.CENTER);
        l.setWrapText(true);
        l.setPadding(new Insets(5, 8, 5, 8));
        l.setStyle(String.format(
            "-fx-background-color: %s; -fx-text-fill: %s; " +
            "-fx-font-weight: bold; -fx-font-size: %dpx;", bg, fg, fontSize));
        return l;
    }

    private VBox emptyCell() {
        VBox v = new VBox();
        v.setMaxWidth(Double.MAX_VALUE);
        v.setMaxHeight(Double.MAX_VALUE);
        v.setStyle("-fx-background-color: #ffffff;");
        return v;
    }

    private VBox unavailableCell() {
        VBox v = new VBox();
        v.setAlignment(Pos.CENTER);
        v.setMaxWidth(Double.MAX_VALUE);
        v.setMaxHeight(Double.MAX_VALUE);
        v.setStyle("-fx-background-color: #f1f5f9;");
        Label l = new Label("-");
        l.setStyle("-fx-text-fill: #bcccdc; -fx-font-size: 12px;");
        v.getChildren().add(l);
        return v;
    }

    private VBox courseCell(TimeSlot cellSlot, List<ScheduleDecoder.Entry> entries, Map<String, Integer> colorMap) {
        VBox v = new VBox(5);
        v.setPadding(new Insets(6));
        v.setMaxWidth(Double.MAX_VALUE);
        v.setMaxHeight(Double.MAX_VALUE);
        v.setStyle("-fx-background-color: #ffffff;");
        installDropTarget(v, cellSlot);
        for (ScheduleDecoder.Entry entry : entries) {
            Course c = entry.course();
            int idx = colorMap != null
                ? colorMap.getOrDefault(c.instructor(), 0) % PALETTE.length
                : 0;
            v.getChildren().add(courseCard(entry, cellSlot, PALETTE[idx]));
        }
        return v;
    }

    private Label courseCard(ScheduleDecoder.Entry entry, TimeSlot cellSlot, String color) {
        Course c = entry.course();
        String ta = c.teacherAssistants().isEmpty()
            ? ""
            : "\nTA: " + String.join(", ", c.teacherAssistants());
        String duration = c.lectureSlotCount() == 1 ? "  1.5h" : "  3h";
        String meetings = c.meetingsPerWeek() == 2 ? "  2/wk" : "";
        String room = entry.room() == null ? "" : "\nRoom: " + entry.room().id();
        Label card = new Label(c.id() + "  " + c.name() + "\n" +
                c.instructor() + room + ta + duration + meetings);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setWrapText(true);
        card.setPadding(new Insets(6, 8, 6, 8));
        card.setStyle(String.format(
            "-fx-background-color: %s; -fx-text-fill: white; " +
            "-fx-background-radius: 6; -fx-font-size: 10px; " +
            "-fx-effect: dropshadow(gaussian, rgba(16,24,40,0.12), 6, 0, 0, 2);", color));
        card.setCursor(Cursor.HAND);
        card.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 1) {
                showCourseDetails(entry, cellSlot);
                event.consume();
            }
        });
        installDragSource(card, entry, cellSlot);
        return card;
    }

    private void showCourseDetails(ScheduleDecoder.Entry entry, TimeSlot cellSlot) {
        Course course = entry.course();
        Alert details = new Alert(Alert.AlertType.INFORMATION);
        details.setTitle("Course Details");
        details.setHeaderText(course.id() + " - " + course.name());
        details.setContentText(courseDetails(entry, cellSlot));
        details.getDialogPane().setMinWidth(460);
        details.showAndWait();
    }

    private String courseDetails(ScheduleDecoder.Entry entry, TimeSlot cellSlot) {
        Course course = entry.course();
        List<String> lines = new ArrayList<>();
        lines.add("Instructor: " + course.instructor());
        lines.add("Student groups: " + valueSummary(course.studentGroups()));
        lines.add("Teaching assistants: " + valueSummary(course.teacherAssistants()));
        lines.add("Room: " + (entry.room() == null ? "Not assigned" : entry.room().id()));
        lines.add("Start: " + entry.slot().label());
        if (cellSlot != entry.slot()) {
            lines.add("Shown in: " + cellSlot.label());
        }
        lines.add("Duration: " + (course.lectureSlotCount() == 1 ? "1.5 h" : "3 h"));
        lines.add("Meetings: " + course.meetingsPerWeek() + " per week");
        lines.add("Preferred days: " + weightedMapSummary(course.preferredDays()));
        lines.add("Preferred rooms: " + weightedMapSummary(course.preferredRooms()));
        return String.join("\n", lines);
    }

    private static String valueSummary(Collection<String> values) {
        return values == null || values.isEmpty() ? "None" : String.join(", ", values);
    }

    private static String weightedMapSummary(Map<String, Integer> weights) {
        if (weights == null || weights.isEmpty()) return "None";
        return weights.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .reduce((a, b) -> a + ", " + b)
                .orElse("None");
    }

    private void installDragSource(Label card, ScheduleDecoder.Entry entry, TimeSlot cellSlot) {
        if (moveHandler == null || entry.room() == null || cellSlot != entry.slot()) return;
        String key = dragKey(entry);
        dragEntries.put(key, entry);
        card.setOnDragDetected(event -> {
            Dragboard dragboard = card.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(key);
            dragboard.setContent(content);
            event.consume();
        });
    }

    private void installDropTarget(VBox cell, TimeSlot targetSlot) {
        if (moveHandler == null) return;
        cell.setOnDragOver(event -> {
            if (event.getGestureSource() != cell && event.getDragboard().hasString()) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });
        cell.setOnDragDropped(event -> {
            Dragboard dragboard = event.getDragboard();
            boolean accepted = false;
            if (dragboard.hasString()) {
                ScheduleDecoder.Entry moving = dragEntries.get(dragboard.getString());
                if (moving != null) {
                    MoveResult result = moveHandler.move(moving, targetSlot, moving.room());
                    accepted = result.accepted();
                    if (!accepted) {
                        Alert alert = new Alert(Alert.AlertType.WARNING);
                        alert.setHeaderText("Move rejected");
                        alert.setContentText(result.message());
                        alert.showAndWait();
                    }
                }
            }
            event.setDropCompleted(accepted);
            event.consume();
        });
    }

    private String dragKey(ScheduleDecoder.Entry entry) {
        Room room = entry.room();
        return entry.course().id() + "|" + entry.slot().id() + "|" + (room == null ? "" : room.id());
    }

    private Map<TimeSlot, List<ScheduleDecoder.Entry>> toEntries(Map<TimeSlot, List<Course>> timetable) {
        if (timetable == null) return null;
        Map<TimeSlot, List<ScheduleDecoder.Entry>> entries = new LinkedHashMap<>();
        for (Map.Entry<TimeSlot, List<Course>> slotEntry : timetable.entrySet()) {
            List<ScheduleDecoder.Entry> slotEntries = new ArrayList<>();
            for (Course course : slotEntry.getValue()) {
                slotEntries.add(new ScheduleDecoder.Entry(course, slotEntry.getKey(), null));
            }
            entries.put(slotEntry.getKey(), slotEntries);
        }
        return entries;
    }

    private VBox unsatBanner() {
        VBox msg = new VBox(5);
        msg.setAlignment(Pos.CENTER);
        msg.setPadding(new Insets(14));
        msg.setStyle("-fx-background-color: #fff5f5;");
        Label title = new Label("No valid schedule exists with the current constraints.");
        title.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #c53030;");
        Label hint = new Label(
            "Try: add more time slots, reduce courses per instructor, " +
            "ensure consecutive slot pairs for double-slot courses.");
        hint.setStyle("-fx-text-fill: #627d98; -fx-font-size: 11px;");
        hint.setWrapText(true);
        msg.getChildren().addAll(title, hint);
        return msg;
    }

    @FunctionalInterface
    public interface MoveHandler {
        MoveResult move(ScheduleDecoder.Entry entry, TimeSlot targetSlot, Room targetRoom);
    }

    public record MoveResult(boolean accepted, String message) {}
}
