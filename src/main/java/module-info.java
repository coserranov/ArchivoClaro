module cl.duoc.archivoclaro {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens cl.duoc.archivoclaro.controlador to javafx.fxml;
    opens cl.duoc.archivoclaro.modelo to javafx.base;

    exports cl.duoc.archivoclaro;
}
