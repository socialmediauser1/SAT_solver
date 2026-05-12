package edu.auk.sdt202.sat.ui;

import edu.auk.sdt202.sat.core.CnfFormula;
import edu.auk.sdt202.sat.scheduling.Course;
import edu.auk.sdt202.sat.scheduling.ScheduleDecoder;
import edu.auk.sdt202.sat.scheduling.SchedulingInstance;
import edu.auk.sdt202.sat.scheduling.TimeSlot;
import edu.auk.sdt202.sat.scheduling.VariableMap;
import edu.auk.sdt202.sat.solver.*;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import java.util.*;
import java.util.concurrent.locks.*;
import java.util.function.Consumer;


public class SimulationController {

    
    @FXML private Label  lblSolverName;
    @FXML private Label  lblFormula;
    @FXML private Slider speedSlider;
    @FXML private Button btnPause;
    @FXML private Button btnStop;
    @FXML private Label  lblStatus;

    @FXML private ScrollPane             matrixScroll;
    @FXML private VBox                   stackContainer;
    @FXML private ListView<SimEvent>     eventLog;

    @FXML private Label statDecisions;
    @FXML private Label statPropagations;
    @FXML private Label statConflicts;
    @FXML private Label statBacktracks;
    @FXML private Label statLearned;

    
    private VariableMap       varMap;
    private SchedulingInstance instance;
    private Consumer<SatResult> onResult;
    private Consumer<Map<TimeSlot, List<ScheduleDecoder.Entry>>> onPreview;

    
    private final GridPane matrixGrid  = new GridPane();
    private Rectangle[][]  matrixCells;          

    
    private final Deque<LevelEntry>   levelStack = new ArrayDeque<>();
    private final ObservableList<SimEvent> events = FXCollections.observableArrayList();
    private final Set<Integer> trueVariables = new LinkedHashSet<>();

    private static final long MAX_STEP_DELAY_MS = 600;
    private static final long MIN_STEP_DELAY_MS = 2;

    private volatile long    stepDelayMs = delayForSpeed(25);
    private volatile boolean isPaused    = false;
    private volatile boolean isCancelled = false;
    private final ReentrantLock lock    = new ReentrantLock();
    private final Condition     resumed = lock.newCondition();

    private int decCount, propCount, confCount, backCount, learnCount;
    private static final int MAX_EVENTS = 1000;

    

    

    public void setup(String solverName,
                      CnfFormula formula,
                      VariableMap varMap,
                      SchedulingInstance instance,
                      boolean useCdcl,
                      Consumer<SatResult> onResult) {
        setup(solverName, formula, varMap, instance, useCdcl, onResult, null);
    }

    public void setup(String solverName,
                      CnfFormula formula,
                      VariableMap varMap,
                      SchedulingInstance instance,
                      boolean useCdcl,
                      Consumer<SatResult> onResult,
                      Consumer<Map<TimeSlot, List<ScheduleDecoder.Entry>>> onPreview) {
        this.varMap   = varMap;
        this.instance = instance;
        this.onResult = onResult;
        this.onPreview = onPreview;

        lblSolverName.setText(solverName + " Solver — Live Algorithm Simulation");
        lblFormula.setText(formula.numVariables() + " variables  ·  "
            + formula.clauses().size() + " clauses");

        buildAssignmentMatrix();

        eventLog.setItems(events);
        eventLog.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(SimEvent e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null) { setText(null); setStyle(""); return; }
                setText(e.message);
                setStyle("-fx-font-family: 'Courier New', monospace; " +
                         "-fx-font-size: 11px; -fx-background-color: " + e.bg + ";");
            }
        });

        stepDelayMs = delayForSpeed(speedSlider.getValue());
        speedSlider.valueProperty().addListener((obs, o, val) -> stepDelayMs = delayForSpeed(val.doubleValue()));

        SolverStepListener listener = buildListener();
        SatSolver solver = useCdcl ? new CdclSolver(listener) : new DpllSolver(listener);

        long startTime = System.currentTimeMillis();
        Task<SatResult> task = new Task<>() {
            @Override protected SatResult call() { return solver.solve(formula); }
        };
        task.setOnSucceeded(e -> {
            SatResult r = task.getValue();
            long ms = System.currentTimeMillis() - startTime;
            Platform.runLater(() -> {
                lblStatus.setText("Finished — " + r.status() + "  (" + ms + " ms)");
                appendEvent(new SimEvent("✔  Solver finished: " + r.status()
                    + "  (" + ms + " ms)", "#d1fae5"));
                if (r.isSat())
                    appendEvent(new SimEvent("   Result has been applied to the main timetable.", "#d1fae5"));
                btnPause.setDisable(true);
                btnStop.setDisable(true);
                if (onResult != null) onResult.accept(r);
            });
        });
        task.setOnFailed(e -> Platform.runLater(() -> {
            Throwable ex = task.getException();
            lblStatus.setText("Error: " + (ex != null ? ex.getMessage() : "unknown"));
            btnPause.setDisable(true);
        }));

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    

    @FXML private void onPause() {
        if (isPaused) {
            isPaused = false;
            btnPause.setText("Pause");
            lock.lock();
            try { resumed.signalAll(); } finally { lock.unlock(); }
        } else {
            isPaused = true;
            btnPause.setText("Resume");
        }
    }

    @FXML public void onStop() {
        isCancelled = true;
        isPaused    = false;
        lock.lock();
        try { resumed.signalAll(); } finally { lock.unlock(); }
        lblStatus.setText("Stopped by user.");
        btnPause.setDisable(true);
        btnStop.setDisable(true);
    }

    

    private SolverStepListener buildListener() {
        return new SolverStepListener() {
            @Override public boolean isCancelled() { return isCancelled; }

            @Override public void onStep(EventType type, int variable, Boolean value) {
                if (isCancelled) return;
                Platform.runLater(() -> processStep(type, variable, value));
                try {
                    Thread.sleep(stepDelayMs);
                    lock.lock();
                    try { while (isPaused && !isCancelled) resumed.await(); }
                    finally { lock.unlock(); }
                } catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
            }
        };
    }

    private static long delayForSpeed(double sliderValue) {
        double clamped = Math.max(0.0, Math.min(100.0, sliderValue));
        return Math.round(MAX_STEP_DELAY_MS
                * Math.pow((double) MIN_STEP_DELAY_MS / MAX_STEP_DELAY_MS, clamped / 100.0));
    }

    

    private void processStep(SolverStepListener.EventType type, int variable, Boolean value) {
        switch (type) {

            case DECISION -> {
                decCount++;
                updatePreviewAssignment(variable, value);
                colorMatrix(variable, value ? "#4E79A7" : "#F28E2B"); 
                LevelEntry entry = new LevelEntry(levelStack.size() + 1, variable, value);
                levelStack.push(entry);
                stackContainer.getChildren().add(0, buildLevelCard(entry));
                appendEvent(new SimEvent(
                    String.format("⬤  DECIDE  L%-2d  %s",
                        entry.depth, describePair(variable, value)), "#dbeafe"));
                lblStatus.setText("Level " + entry.depth
                    + " — decide: " + courseLabel(variable));
            }

            case PROPAGATION -> {
                propCount++;
                updatePreviewAssignment(variable, value);
                colorMatrix(variable, value ? "#59A14F" : "#E15759"); 
                if (!levelStack.isEmpty()) {
                    levelStack.peek().propagated.add(variable);
                    refreshTopCard();
                }
                appendEvent(new SimEvent(
                    String.format("  ↳ UNIT PROP  %s", describePair(variable, value)), "#dcfce7"));
            }

            case PURE_LITERAL -> {
                propCount++;
                updatePreviewAssignment(variable, value);
                colorMatrix(variable, value ? "#76B7B2" : "#EDC948"); 
                if (!levelStack.isEmpty()) {
                    levelStack.peek().propagated.add(variable);
                    refreshTopCard();
                }
                appendEvent(new SimEvent(
                    String.format("  ✦ PURE LIT   %s", describePair(variable, value)), "#ecfeff"));
            }

            case CONFLICT -> {
                confCount++;
                appendEvent(new SimEvent(
                    "✖  ─────────── CONFLICT ───────────────────", "#fee2e2"));
                lblStatus.setText("Conflict #" + confCount + "  →  backtracking…");
            }

            case BACKTRACK -> {
                backCount++;
                int n = variable <= 0 ? 1 : variable;
                String undoneLabel = "";
                for (int i = 0; i < n && !levelStack.isEmpty(); i++) {
                    LevelEntry top = levelStack.pop();
                    if (i == 0) undoneLabel = courseLabel(top.decVar);
                    trueVariables.remove(top.decVar);
                    resetMatrix(top.decVar);
                    for (int v : top.propagated) {
                        trueVariables.remove(v);
                        resetMatrix(v);
                    }
                    if (!stackContainer.getChildren().isEmpty())
                        stackContainer.getChildren().remove(0);
                }
                int depth = levelStack.size();
                appendEvent(new SimEvent(
                    String.format("↩  BACKTRACK ×%-2d  undo [%s]  → depth %d",
                        n, undoneLabel, depth), "#fef9c3"));
                lblStatus.setText("Backtrack #" + backCount + "  — depth now " + depth);
            }

            case LEARN_CLAUSE -> {
                learnCount++;
                appendEvent(new SimEvent(
                    "◈  CDCL: learned new clause #" + learnCount
                        + "  (non-chronological backjump)", "#f3e8ff"));
            }
        }

        publishPreview();
        updateStats();
        if (!events.isEmpty()) eventLog.scrollTo(events.size() - 1);
    }

    

    private void updatePreviewAssignment(int variable, Boolean value) {
        if (variable < 1 || value == null) return;
        if (value) {
            trueVariables.add(variable);
        } else {
            trueVariables.remove(variable);
        }
    }

    private void publishPreview() {
        if (onPreview == null || instance == null || varMap == null) return;

        Map<TimeSlot, List<ScheduleDecoder.Entry>> timetable = new LinkedHashMap<>();
        for (TimeSlot slot : instance.slots()) {
            timetable.put(slot, new ArrayList<>());
        }

        Map<Integer, Integer> adjNext = new HashMap<>();
        for (int[] pair : instance.adjacentSlotPairs()) {
            adjNext.put(pair[0], pair[1]);
        }

        for (int variable : trueVariables) {
            if (variable < 1 || variable > varMap.totalVariables()) continue;
            int courseIndex = varMap.courseIndex(variable);
            int slotIndex = varMap.slotIndex(variable);
            int roomIndex = varMap.roomIndex(variable);
            if (courseIndex >= instance.courses().size() || slotIndex >= instance.slots().size()) continue;
            if (roomIndex >= instance.rooms().size()) continue;

            Course course = instance.courses().get(courseIndex);
            timetable.get(instance.slots().get(slotIndex)).add(new ScheduleDecoder.Entry(
                    course, instance.slots().get(slotIndex), instance.rooms().get(roomIndex)));

            Integer nextSlot = adjNext.get(slotIndex);
            if (course.lectureSlotCount() == 2 && nextSlot != null && nextSlot < instance.slots().size()) {
                timetable.get(instance.slots().get(nextSlot)).add(new ScheduleDecoder.Entry(
                        course, instance.slots().get(slotIndex), instance.rooms().get(roomIndex)));
            }
        }

        onPreview.accept(timetable);
    }

    private void buildAssignmentMatrix() {
        matrixGrid.getChildren().clear();
        matrixGrid.getColumnConstraints().clear();
        matrixGrid.getRowConstraints().clear();
        matrixGrid.setHgap(2);
        matrixGrid.setVgap(2);
        matrixGrid.setPadding(new Insets(8));
        matrixGrid.setStyle("-fx-background-color: #e0e0e0;");

        if (instance == null || varMap == null) {
            Label na = new Label("(no scheduling context — variable numbers shown in trace)");
            na.setStyle("-fx-text-fill: #888; -fx-font-size: 11px; -fx-padding: 10;");
            matrixGrid.add(na, 0, 0);
            matrixScroll.setContent(matrixGrid);
            return;
        }

        List<Course>   courses = instance.courses();
        List<TimeSlot> slots   = instance.slots();
        int nc = courses.size(), ns = slots.size(), nr = instance.rooms().size();
        matrixCells = new Rectangle[nc][ns * nr];

        
        ColumnConstraints labelCC = new ColumnConstraints(60, 65, 70);
        labelCC.setHgrow(Priority.NEVER);
        matrixGrid.getColumnConstraints().add(labelCC);
        for (int j = 0; j < ns * nr; j++) {
            ColumnConstraints cc = new ColumnConstraints(14, 16, 16);
            cc.setHgrow(Priority.NEVER);
            matrixGrid.getColumnConstraints().add(cc);
        }

        
        matrixGrid.getRowConstraints().add(new RowConstraints(18));
        for (int i = 0; i < nc; i++) matrixGrid.getRowConstraints().add(new RowConstraints(16));

        
        Label corner = new Label("course \\ slot");
        corner.setStyle("-fx-font-size: 8px; -fx-text-fill: #888;");
        matrixGrid.add(corner, 0, 0);

        
        for (int j = 0; j < ns; j++) {
            TimeSlot slot = slots.get(j);
            String abbr = (slot.day() != null)
                ? String.valueOf(slot.day().charAt(0)) + (slot.period() + 1)
                : "S" + (j + 1);
            for (int room = 0; room < nr; room++) {
                Label h = new Label(abbr);
                h.setAlignment(Pos.CENTER);
                h.setMaxWidth(Double.MAX_VALUE);
                h.setStyle("-fx-font-size: 7px; -fx-text-fill: #666;");
                Tooltip.install(h, new Tooltip(slot.label() + " / room " + instance.rooms().get(room).id()));
                matrixGrid.add(h, j * nr + room + 1, 0);
            }
        }

        
        for (int i = 0; i < nc; i++) {
            Label rowLabel = new Label(courses.get(i).id());
            rowLabel.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: #333; -fx-padding: 0 4 0 0;");
            rowLabel.setAlignment(Pos.CENTER_RIGHT);
            rowLabel.setMaxWidth(Double.MAX_VALUE);
            matrixGrid.add(rowLabel, 0, i + 1);

            for (int j = 0; j < ns; j++) {
                for (int room = 0; room < nr; room++) {
                    Rectangle r = new Rectangle(14, 14);
                    r.setFill(Color.web("#e8e8e8"));
                    r.setArcWidth(2); r.setArcHeight(2);
                    Tooltip.install(r, new Tooltip(courses.get(i).id() + " @ " + slots.get(j).label()
                            + " / room " + instance.rooms().get(room).id()));
                    int cellIndex = j * nr + room;
                    matrixCells[i][cellIndex] = r;
                    matrixGrid.add(r, cellIndex + 1, i + 1);
                }
            }
        }

        matrixScroll.setContent(matrixGrid);
    }

    private void colorMatrix(int variable, String hex) {
        if (matrixCells == null || varMap == null) return;
        if (variable < 1 || variable > varMap.totalVariables()) return;
        int ci = varMap.courseIndex(variable);
        int si = varMap.slotIndex(variable);
        int ri = varMap.roomIndex(variable);
        int cellIndex = si * varMap.numRooms() + ri;
        if (ci < matrixCells.length && cellIndex < matrixCells[ci].length)
            matrixCells[ci][cellIndex].setFill(Color.web(hex));
    }

    private void resetMatrix(int variable) {
        colorMatrix(variable, "#e8e8e8");
    }

    

    private VBox buildLevelCard(LevelEntry e) {
        VBox card = new VBox(3);
        card.setPadding(new Insets(5, 7, 5, 7));
        card.setStyle("-fx-background-color: " + cardColor(e.depth)
            + "; -fx-background-radius: 4; -fx-border-color: #bbb; -fx-border-radius: 4;");
        Label title = new Label("L" + e.depth + ": " + describePair(e.decVar, e.value));
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 10px;");
        title.setWrapText(true);
        Label sub = new Label("0 forced assignment(s)");
        sub.setStyle("-fx-font-size: 9px; -fx-text-fill: #666;");
        card.getChildren().addAll(title, sub);
        return card;
    }

    private void refreshTopCard() {
        if (levelStack.isEmpty() || stackContainer.getChildren().isEmpty()) return;
        LevelEntry top = levelStack.peek();
        VBox card = (VBox) stackContainer.getChildren().get(0);
        if (card.getChildren().size() >= 2)
            ((Label) card.getChildren().get(1))
                .setText(top.propagated.size() + " forced assignment(s)");
    }

    

    private String describePair(int variable, boolean value) {
        if (varMap == null || instance == null
            || variable < 1 || variable > varMap.totalVariables())
            return "x" + variable + (value ? " = true" : " = false");
        int ci = varMap.courseIndex(variable);
        int si = varMap.slotIndex(variable);
        int ri = varMap.roomIndex(variable);
        String c = ci < instance.courses().size() ? instance.courses().get(ci).id() : "c" + ci;
        String s = si < instance.slots().size()  ? instance.slots().get(si).label() : "s" + si;
        String r = ri < instance.rooms().size() ? instance.rooms().get(ri).id() : "r" + ri;
        return c + (value ? " -> " : " != ") + s + " / room " + r;
    }

    private String courseLabel(int variable) {
        if (varMap == null || instance == null
            || variable < 1 || variable > varMap.totalVariables()) return "x" + variable;
        int ci = varMap.courseIndex(variable);
        return ci < instance.courses().size() ? instance.courses().get(ci).id() : "c" + ci;
    }

    private void appendEvent(SimEvent e) {
        if (events.size() >= MAX_EVENTS) events.remove(0);
        events.add(e);
    }

    private void updateStats() {
        statDecisions.setText(String.valueOf(decCount));
        statPropagations.setText(String.valueOf(propCount));
        statConflicts.setText(String.valueOf(confCount));
        statBacktracks.setText(String.valueOf(backCount));
        statLearned.setText(String.valueOf(learnCount));
    }

    private static String cardColor(int depth) {
        String[] palette = {"#e8f4f8","#e8f8ee","#fffbe8","#f5e8f8","#f8ede8","#e8ecf8"};
        return palette[(depth - 1) % palette.length];
    }

    

    private static final class LevelEntry {
        final int depth, decVar;
        final boolean value;
        final List<Integer> propagated = new ArrayList<>();
        LevelEntry(int depth, int decVar, boolean value) {
            this.depth = depth; this.decVar = decVar; this.value = value;
        }
    }

    static final class SimEvent {
        final String message, bg;
        SimEvent(String message, String bg) { this.message = message; this.bg = bg; }
    }
}
