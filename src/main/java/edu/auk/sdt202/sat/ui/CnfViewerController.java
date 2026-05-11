package edu.auk.sdt202.sat.ui;

import edu.auk.sdt202.sat.core.CnfFormula;
import edu.auk.sdt202.sat.io.DimacsWriter;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextArea;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.FileWriter;
import java.io.StringWriter;


public class CnfViewerController {

    @FXML private TextArea textArea;

    private CnfFormula formula;

    
    public void setFormula(CnfFormula formula) {
        this.formula = formula;
        try {
            StringWriter sw = new StringWriter();
            DimacsWriter.write(formula, sw);
            textArea.setText(sw.toString());
        } catch (Exception e) {
            textArea.setText("Error rendering CNF: " + e.getMessage());
        }
    }

    @FXML
    private void onCopy() {
        textArea.selectAll();
        textArea.copy();
        textArea.deselect();
    }

    @FXML
    private void onSave() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save DIMACS CNF");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("DIMACS CNF", "*.cnf"));
        File file = chooser.showSaveDialog(textArea.getScene().getWindow());
        if (file == null) return;

        try (FileWriter fw = new FileWriter(file)) {
            DimacsWriter.write(formula, fw);
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Save failed: " + e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void onClose() {
        ((Stage) textArea.getScene().getWindow()).close();
    }
}
