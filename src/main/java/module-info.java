module com.tofudev.nori {
    requires javafx.controls;
    requires javafx.fxml;
    requires jdk.compiler;
    requires java.sql;
    requires javafx.base;

    opens com.tofudev.nori to javafx.fxml;
    opens com.tofudev.nori.controller.auth to javafx.fxml;
    opens com.tofudev.nori.controller.student to javafx.fxml;

    exports com.tofudev.nori;

}