package edu.auk.sdt202.sat.ui;

import edu.auk.sdt202.sat.io.CourseCatalogIo;
import edu.auk.sdt202.sat.io.InstanceJsonIo;
import edu.auk.sdt202.sat.scheduling.*;
import edu.auk.sdt202.sat.solver.*;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;


public class MainController {

    @FXML private BorderPane root;
    @FXML private ListView<Course>   courseList;
    @FXML private ListView<TimeSlot> slotList;
    @FXML private Button             btnSolve;
    @FXML private ProgressIndicator  solveProgress;
    @FXML private TimetableView      timetableView;

    @FXML private RadioMenuItem menuDpll;
    @FXML private RadioMenuItem menuCdcl;
    @FXML private CheckMenuItem menuVerboseStats;

    @FXML private Label statusVars;
    @FXML private Label statusClauses;
    @FXML private Label statusSolver;
    @FXML private Label statusResult;
    @FXML private Label statusTime;
    @FXML private Label statusExtra;

    private final ObservableList<Course>   courses = FXCollections.observableArrayList();
    private final ObservableList<TimeSlot> slots   = FXCollections.observableArrayList();

    private List<Course> instanceCatalog = null; 
    private SchedulingInstance lastSolvedInstance;
    private SchedulingEncoder.EncodedInstance lastSolvedEncoded;
    private SatResult lastSolvedResult;
    private MutableScheduleState adjustedSchedule;
    private int currentPreferenceScore = 0;
    private boolean manuallyAdjusted = false;
    private boolean dirty = false;

    

    @FXML
    public void initialize() {
        courseList.setItems(courses);
        slotList.setItems(slots);

        courseList.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Course c, boolean empty) {
                super.updateItem(c, empty);
                if (empty || c == null) { setText(null); return; }
                String slots = c.lectureSlotCount() == 1 ? " [1.5h]" : " [3h]";
                String meetings = c.meetingsPerWeek() == 2 ? " [2/wk]" : "";
                String tas   = c.teacherAssistants().isEmpty()
                    ? "" : "  TA: " + String.join(", ", c.teacherAssistants());
                setText(c.id() + " - " + c.name() + " [" + c.instructor() + "]"
                        + slots + meetings + tas + preferenceSummary(c));
            }
        });

        slotList.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(TimeSlot s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty || s == null ? null : s.label());
            }
        });

        solveProgress.setVisible(false);
        loadDemoData();
        timetableView.showEmpty(slots);
    }

    private void loadDemoData() {
        courses.clear();
        
        slots.setAll(generateAllSlots());
        dirty = false;
    }

    
    private List<TimeSlot> generateAllSlots() {
        List<TimeSlot> list = new ArrayList<>();
        for (int d = 0; d < TimeSlot.DAYS.length; d++)
            for (int p = 0; p < TimeSlot.PERIOD_LABELS.length; p++)
                list.add(TimeSlot.of(d, p));
        return list;
    }

    

    @FXML private void onNew() {
        if (!confirmDiscard()) return;
        courses.clear();
        slots.clear();
        instanceCatalog = null;
        clearSolvedResult();
        dirty = false;
        timetableView.showEmpty(slots);
        clearStatus();
    }

    @FXML private void onChooseJson() {
        if (!confirmDiscard()) return;
        File file = jsonChooser("Choose Scheduling JSON").showOpenDialog(root.getScene().getWindow());
        if (file == null) return;
        try {
            SchedulingInstance inst = InstanceJsonIo.load(file.toPath());
            instanceCatalog = new ArrayList<>(inst.courses());
            courses.setAll(inst.courses());
            slots.setAll(inst.slots());
            clearSolvedResult();
            dirty = false;
            timetableView.showEmpty(slots);
            clearStatus();
        } catch (IOException e) {
            error("Invalid JSON input", e.getMessage());
        }
    }

@FXML private void onExportResultHtml() {
        if (lastSolvedResult == null || !lastSolvedResult.isSat()) {
            error("Nothing to export", "Solve a satisfiable schedule before exporting the result.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Solved Timetable");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("HTML files", "*.html"));
        chooser.setInitialFileName("schedule-result.html");
        File file = chooser.showSaveDialog(root.getScene().getWindow());
        if (file == null) return;

        try {
            Files.writeString(file.toPath(), resultHtml(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            error("Export failed", e.getMessage());
        }
    }

    @FXML private void onQuit() {
        if (confirmDiscard()) Platform.exit();
    }

    

    @FXML private void onAbout() {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("About");
        a.setHeaderText("SDT202 SAT Course Scheduler — Team 6");
        a.setContentText(
            "Problem: Boolean Satisfiability (SAT)\n" +
            "Solvers: DPLL (classical), CDCL (improved)\n\n" +
            "Authors: Mykhailo Kustov, Antonii Maltsev\n" +
            "Instructor: Dr. Kolesnikov, PhD\n" +
            "American University Kyiv, Spring 2026\n\n" +
            "Lecture duration: 1.5 h or 3 h, based on course catalog\n" +
            "Rooms: 305, 301, 310, 311, 410, 405\n" +
            "Days: Monday - Friday, 7 periods per day");
        a.showAndWait();
    }

    

    @FXML private void onAddCourse() { openCoursePicker(); }

    @FXML private void onRemoveCourse() {
        Course sel = courseList.getSelectionModel().getSelectedItem();
        if (sel != null) {
            courses.remove(sel);
            markInputChanged();
        }
    }

    private void openCoursePicker() {
        List<Course> available;
        try {
            List<Course> catalog = instanceCatalog != null
                    ? instanceCatalog
                    : CourseCatalogIo.loadDefaultCatalog();
            available = catalog.stream()
                    .filter(course -> courses.stream().noneMatch(existing -> existing.id().equals(course.id())))
                    .toList();
        } catch (IOException e) {
            error("Course catalog error", e.getMessage());
            return;
        }

        if (available.isEmpty()) {
            Alert info = new Alert(Alert.AlertType.INFORMATION,
                    "All catalog courses are already in the course list.");
            info.setHeaderText("No courses to add");
            info.showAndWait();
            return;
        }

        Dialog<List<Course>> dialog = new Dialog<>();
        dialog.setTitle("Add Courses");
        dialog.setHeaderText("Choose one or more courses:");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setPrefWidth(680);
        dialog.getDialogPane().setMinWidth(620);

        Set<Course> selected = new LinkedHashSet<>();
        ListView<Course> list = new ListView<>(FXCollections.observableArrayList(available));
        list.setPrefHeight(300);
        list.setPrefWidth(640);
        list.setCellFactory(view -> new ListCell<>() {
            private final CheckBox checkBox = new CheckBox();
            private final Label title = new Label();
            private final Label details = new Label();
            private final VBox text = new VBox(3, title, details);
            private final HBox row = new HBox(10, checkBox, text);

            {
                title.setStyle("-fx-font-weight: 600;");
                title.setWrapText(true);
                details.setWrapText(true);
                details.setStyle("-fx-text-fill: #52667a;");
                text.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(text, Priority.ALWAYS);
                row.setPadding(new Insets(5, 6, 5, 2));
                row.setMaxWidth(Double.MAX_VALUE);

                checkBox.setOnAction(event -> {
                    Course course = getItem();
                    if (course == null) return;
                    if (checkBox.isSelected()) selected.add(course);
                    else selected.remove(course);
                    updateOkButton(dialog, selected);
                });
                row.setOnMouseClicked(event -> {
                    Course course = getItem();
                    if (course == null || checkBox.getBoundsInParent().contains(event.getX(), event.getY())) return;
                    checkBox.setSelected(!checkBox.isSelected());
                    if (checkBox.isSelected()) selected.add(course);
                    else selected.remove(course);
                    updateOkButton(dialog, selected);
                });
            }

            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);
                if (empty || course == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                title.setText(course.id() + " - " + course.name());
                details.setText(coursePickerDetails(course));
                checkBox.setSelected(selected.contains(course));
                setGraphic(row);
                setText(null);
            }
        });

        dialog.getDialogPane().setContent(list);
        updateOkButton(dialog, selected);
        dialog.setResultConverter(button -> button == ButtonType.OK
                ? selected.stream().map(MainController::copyCourse).toList()
                : null);

        dialog.showAndWait().ifPresent(results -> {
            if (results.isEmpty()) return;
            courses.addAll(results);
            markInputChanged();
        });
    }

    

    private void updateOkButton(Dialog<?> dialog, Collection<?> selected) {
        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        if (okButton != null) {
            okButton.setDisable(selected.isEmpty());
        }
    }

    private static Course copyCourse(Course course) {
        return new Course(course.id(), course.name(), course.instructor(),
                course.studentGroups(), course.teacherAssistants(), course.meetingsPerWeek(),
                course.lectureSlotCount(), course.preferredDays(), course.preferredRooms());
    }

    private static String preferenceSummary(Course course) {
        List<String> parts = new ArrayList<>();
        if (!course.preferredDays().isEmpty()) {
            parts.add("days " + weightedMapSummary(course.preferredDays()));
        }
        if (!course.preferredRooms().isEmpty()) {
            parts.add("rooms " + weightedMapSummary(course.preferredRooms()));
        }
        return parts.isEmpty() ? "" : "  Pref: " + String.join("; ", parts);
    }

    private static String coursePickerDetails(Course course) {
        List<String> parts = new ArrayList<>();
        parts.add("Groups: " + valueSummary(course.studentGroups()));
        parts.add("Instructor: " + course.instructor());
        if (!course.teacherAssistants().isEmpty()) {
            parts.add("TA: " + valueSummary(course.teacherAssistants()));
        }
        parts.add(course.lectureSlotCount() == 1 ? "1.5h" : "3h");
        if (course.meetingsPerWeek() == 2) {
            parts.add("2/wk");
        }
        String preferences = preferenceSummary(course).strip();
        if (!preferences.isEmpty()) {
            parts.add(preferences);
        }
        return String.join("  |  ", parts);
    }

    private static String valueSummary(Collection<String> values) {
        return values == null || values.isEmpty() ? "None" : String.join(", ", values);
    }

    private static String weightedMapSummary(Map<String, Integer> weights) {
        return weights.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
    }

    @FXML private void onAddSlot() {
        List<TimeSlot> availableSlots = availableSlotsToAdd();
        if (availableSlots.isEmpty()) {
            Alert info = new Alert(Alert.AlertType.INFORMATION,
                    "All standard Mon-Fri time slots are already in the schedule.");
            info.setHeaderText("No time slots to add");
            info.showAndWait();
            return;
        }

        Dialog<List<TimeSlot>> dlg = new Dialog<>();
        dlg.setTitle("Add Time Slots");
        dlg.setHeaderText("Choose one or more available time slots:");
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Set<TimeSlot> selected = new LinkedHashSet<>();
        ListView<TimeSlot> list = new ListView<>(FXCollections.observableArrayList(availableSlots));
        list.setPrefHeight(320);
        list.setCellFactory(view -> new ListCell<>() {
            private final CheckBox checkBox = new CheckBox();

            {
                checkBox.setOnAction(event -> {
                    TimeSlot slot = getItem();
                    if (slot == null) return;
                    if (checkBox.isSelected()) selected.add(slot);
                    else selected.remove(slot);
                    updateOkButton(dlg, selected);
                });
            }

            @Override
            protected void updateItem(TimeSlot slot, boolean empty) {
                super.updateItem(slot, empty);
                if (empty || slot == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                checkBox.setText(slot.label());
                checkBox.setSelected(selected.contains(slot));
                setGraphic(checkBox);
                setText(null);
            }
        });
        dlg.getDialogPane().setContent(list);
        updateOkButton(dlg, selected);

        dlg.setResultConverter(btn -> btn == ButtonType.OK ? new ArrayList<>(selected) : null);

        dlg.showAndWait().ifPresent(selectedSlots -> {
            if (selectedSlots.isEmpty()) return;
            slots.addAll(selectedSlots);
            refreshTimetableAfterSlotChange();
        });
    }

    @FXML private void onRemoveSlot() {
        TimeSlot sel = slotList.getSelectionModel().getSelectedItem();
        if (sel != null) {
            slots.remove(sel);
            refreshTimetableAfterSlotChange();
        }
    }

    @FXML private void onGenerateSlots() {
        if (!slots.isEmpty()) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Replace current slots with all " + generateAllSlots().size() + " Mon-Fri slots?",
                ButtonType.YES, ButtonType.NO);
            confirm.setTitle("Generate Slots");
            Optional<ButtonType> r = confirm.showAndWait();
            if (r.isEmpty() || r.get() != ButtonType.YES) return;
        }
        slots.setAll(generateAllSlots());
        refreshTimetableAfterSlotChange();
    }

    private List<TimeSlot> availableSlotsToAdd() {
        return generateAllSlots().stream()
                .filter(slot -> slots.stream().noneMatch(existing -> sameSlot(existing, slot)))
                .toList();
    }

    private boolean sameSlot(TimeSlot a, TimeSlot b) {
        if (a.day() != null && b.day() != null) {
            return a.day().equals(b.day()) && a.period() == b.period();
        }
        return a.label().equals(b.label());
    }

    private void refreshTimetableAfterSlotChange() {
        markInputChanged();
        timetableView.showEmpty(slots);
    }

    

    @FXML private void onSolve() {
        if (courses.isEmpty() || slots.isEmpty()) {
            error("Cannot solve", "Add at least one course and one time slot.");
            return;
        }

        SchedulingInstance instance = buildInstance();
        SchedulingEncoder.EncodedInstance encoded = SchedulingEncoder.encode(instance);
        String    solverName = menuCdcl.isSelected() ? "CDCL" : "DPLL";

        statusVars.setText("Variables: " + encoded.formula().numVariables());
        statusClauses.setText("Clauses: "   + encoded.formula().clauses().size());
        statusSolver.setText("Solver: " + solverName);
        statusResult.setText("Status: running…");
        statusTime.setText("");
        statusExtra.setText("");

        adjustedSchedule = null;
        manuallyAdjusted = false;
        timetableView.setMoveHandler(null);
        btnSolve.setDisable(true);
        solveProgress.setVisible(true);

        Task<SchedulePreferenceOptimizer.Result> task = new Task<>() {
            @Override protected SchedulePreferenceOptimizer.Result call() {
                return SchedulePreferenceOptimizer.optimize(instance, encoded,
                        () -> menuCdcl.isSelected() ? new CdclSolver() : new DpllSolver());
            }
        };

        task.setOnSucceeded(e -> {
            SchedulePreferenceOptimizer.Result result = task.getValue();
            solveProgress.setVisible(false);
            btnSolve.setDisable(false);
            applySolverResult(instance, encoded, result, solverName);
        });

        task.setOnFailed(e -> {
            solveProgress.setVisible(false);
            btnSolve.setDisable(false);
            Throwable ex = task.getException();
            error("Solver error", ex != null ? ex.getMessage() : "Unknown error");
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    

    @FXML private void onSimulate() {
        if (courses.isEmpty() || slots.isEmpty()) {
            error("Cannot simulate", "Add at least one course and one time slot.");
            return;
        }

        SchedulingInstance instance = buildInstance();
        SchedulingEncoder.EncodedInstance encoded = SchedulingEncoder.encode(instance);
        boolean useCdcl  = menuCdcl.isSelected();
        String solverName = useCdcl ? "CDCL" : "DPLL";

        try {
            FXMLLoader loader = fxmlLoader("simulation.fxml");
            Stage stage = new Stage();
            stage.setTitle("Algorithm Simulation — " + solverName);
            stage.setScene(new javafx.scene.Scene(loader.load()));
            stage.setMinWidth(950);
            stage.setMinHeight(620);

            SimulationController ctrl = loader.getController();
            stage.setOnCloseRequest(e -> ctrl.onStop());
            Map<String, Integer> colorMap = buildColorMap(instance);
            timetableView.showEmpty(new ArrayList<>(instance.slots()));
            ctrl.setup(solverName, encoded.formula(), encoded.map(), instance, useCdcl,
                    result -> applySimulationResult(instance, encoded, result, solverName, useCdcl),
                    preview -> timetableView.showScheduleEntries(
                            new ArrayList<>(instance.slots()), preview, colorMap));

            stage.show();
        } catch (Exception e) {
            error("Simulation error", e.getMessage());
        }
    }

    

    private void applySimulationResult(SchedulingInstance instance,
                                       SchedulingEncoder.EncodedInstance encoded,
                                       SatResult visualizedResult,
                                       String solverName,
                                       boolean useCdcl) {
        if (!visualizedResult.isSat()) {
            applySolverResult(instance, encoded,
                    new SchedulePreferenceOptimizer.Result(visualizedResult, 0, 0), solverName);
            return;
        }

        statusResult.setText("Status: optimizing...");
        statusExtra.setText("Applying the same final optimization used by Solve...");

        Task<SchedulePreferenceOptimizer.Result> task = new Task<>() {
            @Override protected SchedulePreferenceOptimizer.Result call() {
                return SchedulePreferenceOptimizer.optimize(instance, encoded,
                        () -> useCdcl ? new CdclSolver() : new DpllSolver());
            }
        };

        task.setOnSucceeded(e -> applySolverResult(instance, encoded, task.getValue(), solverName));
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            error("Simulation optimization error", ex != null ? ex.getMessage() : "Unknown error");
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private SchedulingInstance buildInstance() {
        return new SchedulingInstance(new ArrayList<>(courses), new ArrayList<>(slots));
    }

    private void applySolverResult(SchedulingInstance instance,
                                   SchedulingEncoder.EncodedInstance encoded,
                                   SchedulePreferenceOptimizer.Result optimized,
                                   String solverName) {
        SatResult result = optimized.satResult();
        statusVars.setText("Variables: " + encoded.formula().numVariables());
        statusClauses.setText("Clauses: " + encoded.formula().clauses().size());
        statusSolver.setText("Solver: " + solverName);
        statusResult.setText("Status: " + result.status());
        statusTime.setText("Time: " + result.stats().elapsedMillis() + " ms");

        if (result.isSat()) {
            lastSolvedInstance = instance;
            lastSolvedEncoded = encoded;
            lastSolvedResult = result;
            List<ScheduleDecoder.Entry> starts = optimized.scheduledEntries().isEmpty()
                    ? ScheduleDecoder.decodeFlat(instance, encoded.map(), result.model())
                    : optimized.scheduledEntries();
            adjustedSchedule = new MutableScheduleState(starts);
            currentPreferenceScore = optimized.preferenceScore();
            manuallyAdjusted = false;
            String preferenceSummary = "Preference score: " + optimized.preferenceScore()
                    + " (" + optimized.candidatesChecked() + " candidate"
                    + (optimized.candidatesChecked() == 1 ? "" : "s") + ")";
            statusExtra.setText(menuVerboseStats.isSelected()
                    ? preferenceSummary + "  " + result.stats()
                    : preferenceSummary);
            timetableView.setMoveHandler(this::handleManualMove);
            timetableView.showScheduleEntries(new ArrayList<>(instance.slots()),
                    adjustedSchedule.byOccupiedSlot(instance), buildColorMap(instance));
        } else {
            statusExtra.setText(menuVerboseStats.isSelected()
                    ? "Candidates checked: " + optimized.candidatesChecked() + "  " + result.stats()
                    : "Candidates checked: " + optimized.candidatesChecked());
            clearSolvedResult();
            timetableView.showUnsat(new ArrayList<>(instance.slots()));
        }
    }

    private TimetableView.MoveResult handleManualMove(ScheduleDecoder.Entry entry,
                                                      TimeSlot targetSlot,
                                                      Room targetRoom) {
        if (adjustedSchedule == null || lastSolvedInstance == null) {
            return new TimetableView.MoveResult(false, "Solve a satisfiable timetable before moving meetings.");
        }
        ScheduleMoveValidator.Result validation = ScheduleMoveValidator.validateMove(
                lastSolvedInstance, adjustedSchedule.starts(), entry, targetSlot, targetRoom);
        if (!validation.accepted()) {
            return new TimetableView.MoveResult(false, validation.reason());
        }

        adjustedSchedule.replace(entry, targetSlot, targetRoom);
        currentPreferenceScore = SchedulePreferenceScorer.score(adjustedSchedule.starts());
        manuallyAdjusted = true;
        timetableView.showScheduleEntries(new ArrayList<>(lastSolvedInstance.slots()),
                adjustedSchedule.byOccupiedSlot(lastSolvedInstance), buildColorMap(lastSolvedInstance));
        statusExtra.setText("Preference score: " + currentPreferenceScore + " (manually adjusted)");
        return new TimetableView.MoveResult(true, "");
    }

    private Map<String, Integer> buildColorMap(SchedulingInstance instance) {
        Map<String, Integer> map = new LinkedHashMap<>();
        int idx = 0;
        for (Course c : instance.courses())
            if (!map.containsKey(c.instructor())) map.put(c.instructor(), idx++);
        return map;
    }

    private boolean confirmDiscard() {
        if (!dirty) return true;
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
            "Discard the current input data?", ButtonType.YES, ButtonType.NO);
        alert.setTitle("Discard Current Data");
        Optional<ButtonType> r = alert.showAndWait();
        return r.isPresent() && r.get() == ButtonType.YES;
    }

    private void clearStatus() {
        statusVars.setText("Variables: —");
        statusClauses.setText("Clauses: —");
        statusSolver.setText("Solver: —");
        statusResult.setText("Status: —");
        statusTime.setText(""); statusExtra.setText("");
    }

    private void markInputChanged() {
        dirty = true;
        clearSolvedResult();
        clearStatus();
    }

    private void clearSolvedResult() {
        lastSolvedInstance = null;
        lastSolvedEncoded = null;
        lastSolvedResult = null;
        adjustedSchedule = null;
        currentPreferenceScore = 0;
        manuallyAdjusted = false;
        if (timetableView != null) timetableView.setMoveHandler(null);
    }

    
    private static final String[] COURSE_COLORS = {
        "#3B82C4","#E76F51","#2A9D8F","#8E5CF7",
        "#D97706","#2F855A","#C05621","#64748B",
        "#B83280","#0F766E"
    };

    private static final String HTML_CSS =
        "body{font-family:'Segoe UI',Arial,sans-serif;margin:24px;background:#eef2f6;color:#1f2933}" +
        "h1{font-size:1.2em;font-weight:700;color:#1f2933;margin-bottom:16px}" +
        "table{border-collapse:separate;border-spacing:1px;background:#d9e2ec;border-radius:6px;overflow:hidden}" +
        "th{background:#243b53;color:#fff;padding:10px 18px;text-align:center;font-weight:700;font-size:14px;white-space:nowrap}" +
        "th.time-hdr{background:#1f2933;font-size:12px;min-width:110px}" +
        "td.time{background:#f1f5f9;color:#334e68;font-size:10px;padding:8px 10px;white-space:nowrap;" +
        "text-align:right;font-weight:600;vertical-align:middle;min-width:110px}" +
        "td.cell{background:#fff;padding:8px;vertical-align:top;min-width:160px}" +
        ".card{border-radius:6px;padding:6px 8px;margin-bottom:5px;box-shadow:0 2px 6px rgba(16,24,40,.12)}" +
        ".card:last-child{margin-bottom:0}" +
        ".cid{font-size:10px;font-weight:700;color:rgba(255,255,255,.7);text-transform:uppercase;letter-spacing:.04em}" +
        ".cname{font-size:11px;font-weight:700;color:#fff;margin:2px 0 3px}" +
        ".cmeta{font-size:10px;color:rgba(255,255,255,.85)}" +
        ".legend{margin-top:20px;display:flex;flex-wrap:wrap;gap:8px}" +
        ".legend-item{display:flex;align-items:center;gap:7px;background:#fff;padding:6px 12px;" +
        "border-radius:20px;box-shadow:0 1px 3px rgba(0,0,0,.1);font-size:13px}" +
        ".dot{width:12px;height:12px;border-radius:50%;flex-shrink:0}" +
        "@media print{body{margin:0}}";

    private String resultHtml() {
        List<ScheduleDecoder.Entry> starts = adjustedSchedule != null
                ? new ArrayList<>(adjustedSchedule.starts())
                : ScheduleDecoder.decodeFlat(lastSolvedInstance, lastSolvedEncoded.map(), lastSolvedResult.model());

        
        MutableScheduleState state = adjustedSchedule != null
                ? adjustedSchedule
                : new MutableScheduleState(starts);
        Map<TimeSlot, List<ScheduleDecoder.Entry>> timetable = state.byOccupiedSlot(lastSolvedInstance);

        
        Map<String, Integer> instructorIndex = new LinkedHashMap<>();
        for (ScheduleDecoder.Entry e : starts) {
            instructorIndex.computeIfAbsent(e.course().instructor(), k -> instructorIndex.size());
        }

        
        Set<String> usedDays = new LinkedHashSet<>();
        Set<Integer> usedPeriods = new TreeSet<>();
        for (Map.Entry<TimeSlot, List<ScheduleDecoder.Entry>> te : timetable.entrySet()) {
            if (!te.getValue().isEmpty() && te.getKey().day() != null) {
                usedDays.add(te.getKey().day());
                usedPeriods.add(te.getKey().period());
            }
        }
        List<String> days = Arrays.stream(TimeSlot.DAYS).filter(usedDays::contains).collect(Collectors.toList());
        List<Integer> periods = new ArrayList<>(usedPeriods);

        
        Map<String, List<ScheduleDecoder.Entry>> grid = new LinkedHashMap<>();
        for (Map.Entry<TimeSlot, List<ScheduleDecoder.Entry>> te : timetable.entrySet()) {
            TimeSlot s = te.getKey();
            if (s.day() != null) {
                grid.put(s.day() + "-" + s.period(), te.getValue());
            }
        }

        
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"UTF-8\">\n");
        sb.append("<title>Course Schedule — SDT202 SAT Scheduler</title>\n<style>\n");
        sb.append(HTML_CSS);
        sb.append("\n</style>\n</head>\n<body>\n<h1>Course Schedule</h1>\n");
        sb.append("<table>\n<thead><tr><th class=\"time-hdr\"></th>");
        for (String day : days) sb.append("<th>").append(day).append("</th>");
        sb.append("</tr></thead>\n<tbody>\n");

        for (int period : periods) {
            sb.append("<tr>");
            String label = period >= 0 && period < TimeSlot.PERIOD_LABELS.length
                    ? TimeSlot.PERIOD_LABELS[period] : "P" + period;
            sb.append("<td class=\"time\">").append(label).append("</td>");
            for (String day : days) {
                List<ScheduleDecoder.Entry> entries = grid.get(day + "-" + period);
                sb.append("<td class=\"cell\">");
                if (entries != null) {
                    for (ScheduleDecoder.Entry e : entries) {
                        Course c = e.course();
                        int colorIdx = instructorIndex.getOrDefault(c.instructor(), 0) % COURSE_COLORS.length;
                        String bg = COURSE_COLORS[colorIdx];
                        String duration = c.lectureSlotCount() == 1 ? "1.5h" : "3h";
                        String meetings = c.meetingsPerWeek() == 2 ? " · 2/wk" : "";
                        String room = e.room() != null ? "Room " + e.room().id() + " · " : "";
                        sb.append("<div class=\"card\" style=\"background:").append(bg).append("\">");
                        sb.append("<div class=\"cid\">").append(htmlEscape(c.id())).append("</div>");
                        sb.append("<div class=\"cname\">").append(htmlEscape(c.name())).append("</div>");
                        sb.append("<div class=\"cmeta\">").append(htmlEscape(room + c.instructor())).append("</div>");
                        sb.append("<div class=\"cmeta\">").append(duration).append(meetings).append("</div>");
                        sb.append("</div>");
                    }
                }
                sb.append("</td>");
            }
            sb.append("</tr>\n");
        }
        sb.append("</tbody></table>\n<div class=\"legend\">\n");

        List<String> courseOrder = starts.stream().map(e -> e.course().id()).distinct().collect(Collectors.toList());
        for (String id : courseOrder) {
            ScheduleDecoder.Entry sample = starts.stream()
                    .filter(e -> e.course().id().equals(id)).findFirst().orElse(null);
            if (sample == null) continue;
            int colorIdx = instructorIndex.getOrDefault(sample.course().instructor(), 0) % COURSE_COLORS.length;
            sb.append("<div class=\"legend-item\"><span class=\"dot\" style=\"background:")
              .append(COURSE_COLORS[colorIdx]).append("\"></span>")
              .append(htmlEscape(id)).append(" – ").append(htmlEscape(sample.course().name()))
              .append("</div>\n");
        }
        sb.append("</div>\n</body>\n</html>\n");
        return sb.toString();
    }

    private static String htmlEscape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private FileChooser jsonChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON files", "*.json"));
        return chooser;
    }

    private FXMLLoader fxmlLoader(String name) {
        return new FXMLLoader(getClass().getResource("/ui/" + name));
    }

    private Stage dialogStage(String title, FXMLLoader loader) throws Exception {
        Stage dialog = new Stage();
        dialog.setTitle(title);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(root.getScene().getWindow());
        dialog.setScene(new Scene(loader.load()));
        return dialog;
    }

    private void error(String header, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setHeaderText(header); a.setContentText(msg); a.showAndWait();
    }
}
