module com.mycompany.proyectofeoe {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    
    opens com.mycompany.proyectofeoe to javafx.fxml;
    exports com.mycompany.proyectofeoe;
}
