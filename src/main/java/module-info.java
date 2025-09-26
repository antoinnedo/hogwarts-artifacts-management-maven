module javafxapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.jsr310;
    opens com.example.hogwarts.model to com.fasterxml.jackson.databind;
    opens com.example.hogwarts.controller to javafx.fxml;
    opens com.example.hogwarts.view to javafx.fxml;
    requires java.desktop;
    exports com.example.hogwarts;
    exports com.example.hogwarts.model;
    exports com.example.hogwarts.view;
    exports com.example.hogwarts.controller;
}
