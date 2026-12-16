module com.tofudev.nori {
    requires javafx.controls;
    requires javafx.fxml;
    requires jdk.compiler;

    opens com.tofudev.nori to javafx.fxml;
    opens com.tofudev.nori.controller to javafx.fxml;

    exports com.tofudev.nori;
}