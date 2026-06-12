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
 * Controller for ActualizarIPPorID.fxml
 * Implements update-by-id behaviour similar to case "3" in Menu.java.
 */
public class ActualizarIPPorIDController {

    @FXML
    private TextField IDAActualizarActualizarIPPorID;

    @FXML
    private TextField nuevaIPActualizarIPPorID;

    @FXML
    private TextField nuevaDescripcionActualizarIPPorID;

    @FXML
    private Button flechaDeVueltaActualizarIPPorID;

    @FXML
    private Button buttonActualizarIPPorID;

    @FXML
    private Label numFilasActualizadasActualizarIPPorID;

    @FXML
    private Label resultadoDeBusquedaEncontrarIPPorID;

    private int totalUpdated = 0;

    @FXML
    private void initialize() {
        // allow Enter in the last field to trigger update
        nuevaDescripcionActualizarIPPorID.setOnAction(ev -> onActualizarClicked());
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
    private void onActualizarClicked() {
        String idText = IDAActualizarActualizarIPPorID.getText();
        if (idText == null || idText.isBlank()) {
            resultadoDeBusquedaEncontrarIPPorID.setText("ID requerido");
            return;
        }

        Object idVal = parseId(idText.trim());

        String nIp = nuevaIPActualizarIPPorID.getText();
        String nDesc = nuevaDescripcionActualizarIPPorID.getText();

        Map<String, Object> updates = new LinkedHashMap<>();
        if (nIp != null && !nIp.isBlank()) {
            if (!operaciones.looksLikeInet(nIp)) {
                resultadoDeBusquedaEncontrarIPPorID.setText("IP con formato inválido");
                return;
            }
            updates.put("ip", nIp);
        }
        // Prefer to update a TEXT 'descripcion' column if the table exposes it.
        if (nDesc != null && !nDesc.isBlank()) {
            updates.put("descripcion", nDesc);
            if (operaciones.looksLikeMac(nDesc)) updates.put("mac", nDesc);
        }

        if (updates.isEmpty()) {
            resultadoDeBusquedaEncontrarIPPorID.setText("Nada que actualizar");
            return;
        }

        Task<Integer> t = new Task<>() {
            @Override
            protected Integer call() throws Exception {
                try {
                    return operaciones.updateById(TableSelection.getSelectedTable(), "id", idVal, updates);
                } catch (SQLException e) {
                    throw e;
                }
            }
        };

        t.setOnSucceeded(ev -> {
            Integer updatedObj = t.getValue();
            final int updated = (updatedObj == null) ? 0 : updatedObj.intValue();
            if (updated > 0) {
                totalUpdated += updated;
                final int shownUpdated = updated; // for lambda capture
                Platform.runLater(() -> {
                    numFilasActualizadasActualizarIPPorID.setText("Filas actualizadas: " + totalUpdated);
                    resultadoDeBusquedaEncontrarIPPorID.setText("Actualizado correctamente (filas afectadas: " + shownUpdated + ")");
                });
            } else {
                Platform.runLater(() -> resultadoDeBusquedaEncontrarIPPorID.setText("No existe esa ID"));
            }
        });

        t.setOnFailed(ev -> {
            Throwable ex = t.getException();
            ex.printStackTrace();
            Platform.runLater(() -> resultadoDeBusquedaEncontrarIPPorID.setText("Error: " + ex.getMessage()));
        });

        new Thread(t, "update-by-id").start();
    }

    private Object parseId(String s) {
        try { return Integer.valueOf(s); } catch (NumberFormatException ex) { return s; }
    }
}
