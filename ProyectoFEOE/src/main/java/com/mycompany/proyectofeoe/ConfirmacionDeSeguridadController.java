package com.mycompany.proyectofeoe;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.stage.Stage;

/**
 * Controller for ConfirmacionDeSeguridad.fxml.
 * Exposes the user's choice via isConfirmed() after the window is closed.
 */
public class ConfirmacionDeSeguridadController {

    @FXML
    private Button InputSi;

    @FXML
    private Button inputNo;

    private boolean confirmed = false;

    @FXML
    private void initialize() {
        InputSi.setOnAction(ev -> doConfirm(true));
        inputNo.setOnAction(ev -> doConfirm(false));
    }

    private void doConfirm(boolean v) {
        confirmed = v;
        // close the window
        Stage s = (Stage) (v ? InputSi.getScene().getWindow() : inputNo.getScene().getWindow());
        s.close();
    }

    public boolean isConfirmed() {
        return confirmed;
    }
}
