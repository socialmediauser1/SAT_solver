module edu.auk.sdt202.sat {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.fasterxml.jackson.databind;

    opens edu.auk.sdt202.sat to javafx.fxml;
    opens edu.auk.sdt202.sat.ui to javafx.fxml;
    opens edu.auk.sdt202.sat.scheduling to com.fasterxml.jackson.databind;

    exports edu.auk.sdt202.sat;
    exports edu.auk.sdt202.sat.core;
    exports edu.auk.sdt202.sat.solver;
    exports edu.auk.sdt202.sat.io;
    exports edu.auk.sdt202.sat.scheduling;
    exports edu.auk.sdt202.sat.ui;
}
