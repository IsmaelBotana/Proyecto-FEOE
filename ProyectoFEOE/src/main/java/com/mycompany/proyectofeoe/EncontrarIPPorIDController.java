package com.mycompany.proyectofeoe;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;

/**
 * Controller for EncontrarIPPorID.fxml
 * Implements the "find by id" behaviour similar to case "2" in Menu.java.
 */
public class EncontrarIPPorIDController {

    @FXML
    private Button flechaDeVueltaEncontrarIPPorID;

    @FXML
    private TextField inputTextEncontrarIPPorID;

    @FXML
    private Button inputButtonEncontrarIPPorID;

    @FXML
    private Label resultadoDeBusquedaEncontrarIPPorID;

    @FXML
    private void initialize() {
        // allow pressing Enter in the text field to trigger search
        inputTextEncontrarIPPorID.setOnAction(ev -> onBuscarClicked());
    }

    @FXML
    private void onVolverClicked() {
        try {
            App.setRoot("Menu");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onBuscarClicked() {
        String idText = inputTextEncontrarIPPorID.getText();
        if (idText == null || idText.isBlank()) {
            resultadoDeBusquedaEncontrarIPPorID.setText("ID requerido");
            return;
        }

        Object idVal = parseId(idText.trim());

        // run DB query in background thread
        Task<Optional<Map<String, Object>>> t = new Task<Optional<Map<String, Object>>>() {
            @Override
            protected Optional<Map<String, Object>> call() throws Exception {
                try {
                    return operaciones.getById(TableSelection.getSelectedTable(), "id", idVal);
                } catch (SQLException e) {
                    throw e;
                }
            }
        };

        t.setOnSucceeded(ev -> {
            Optional<Map<String, Object>> row = t.getValue();
            if (row.isPresent()) {
                Map<String, Object> r = row.get();
                // Prefer showing the IP value directly when available; otherwise fall back
                // to the full row representation (multiline key: value) so the user still
                // sees useful information.
                Object ipVal = r.get("ip");
                if (ipVal != null) {
                    Platform.runLater(() -> resultadoDeBusquedaEncontrarIPPorID.setText(ipVal.toString()));
                } else {
                    StringBuilder sb = new StringBuilder();
                    // Format result as multiline key: value
                    r.forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));
                    String out = sb.toString().trim();
                    Platform.runLater(() -> resultadoDeBusquedaEncontrarIPPorID.setText(out));
                }
            } else {
                Platform.runLater(() -> resultadoDeBusquedaEncontrarIPPorID.setText("No encontrado"));
            }
        });

        t.setOnFailed(ev -> {
            Throwable ex = t.getException();
            ex.printStackTrace();
            Platform.runLater(() -> resultadoDeBusquedaEncontrarIPPorID.setText("Error: " + ex.getMessage()));
        });

        new Thread(t, "find-by-id").start();
    }

    /**
     * Parse id string into Integer when possible, otherwise return original string.
     */
    private Object parseId(String s) {
        try { return Integer.valueOf(s); } catch (NumberFormatException ex) { return s; }
    }

}
