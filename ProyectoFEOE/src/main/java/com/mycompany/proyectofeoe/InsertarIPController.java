package com.mycompany.proyectofeoe;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller for InsertarIp.fxml
 * Implements insertion logic using operaciones.insert and navigates back to Menu.fxml.
 */
public class InsertarIPController {

    @FXML
    private TextField inputIPInsertarIP;

    @FXML
    private TextField inputDescripcionInsertarIP;

    @FXML
    private Button botonInsertarIP;

    @FXML
    private Button flechaDeVueltaInsertarIP;

    @FXML
    private Label numFilasInsertadasInsertarIP;

    // keep a simple counter of total inserted rows in this session
    private int totalInserted = 0;

    @FXML
    private void initialize() {
        updateLabel();
    }

    @FXML
    private void onInsertarClicked() {
        String ip = inputIPInsertarIP.getText();
        String desc = inputDescripcionInsertarIP.getText();

        if (ip == null || ip.isBlank()) {
            // simple validation: require ip
            numFilasInsertadasInsertarIP.setText("IP requerida");
            return;
        }

        Map<String, Object> values = new LinkedHashMap<>();
        values.put("ip", ip);
        // Always include the raw description value under the key "descripcion".
        // operaciones.insert will map it to a TEXT column if available, or
        // otherwise we'll also include 'mac' when the value looks like a MAC.
        if (desc != null && !desc.isBlank()) values.put("descripcion", desc);
        if (operaciones.looksLikeMac(desc)) values.put("mac", desc);

        // run insertion in background to avoid blocking UI
        Task<Integer> t = new Task<Integer>() {
            @Override
            protected Integer call() throws Exception {
                try {
                    return operaciones.insert(TableSelection.getSelectedTable(), values);
                } catch (SQLException e) {
                    throw e;
                }
            }
        };

        t.setOnSucceeded(ev -> {
            Integer inserted = t.getValue();
            if (inserted != null && inserted > 0) totalInserted += inserted;
            updateLabel();
        });

        t.setOnFailed(ev -> {
            Throwable ex = t.getException();
            ex.printStackTrace();
            Platform.runLater(() -> numFilasInsertadasInsertarIP.setText("Error: " + ex.getMessage()));
        });

        new Thread(t, "insert-ip").start();
    }

    @FXML
    private void onVolverClicked() {
        try {
            App.setRoot("Menu");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void updateLabel() {
        Platform.runLater(() -> numFilasInsertadasInsertarIP.setText("Filas insertadas: " + totalInserted));
    }
}
