package com.mycompany.proyectofeoe;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;

/**
 * Controller for BorrarIPPorID.fxml
 * Implements delete-by-id behaviour similar to case "4" in Menu.java with a
 * modal confirmation dialog.
 */
public class BorrarIPPorIDController {

    @FXML
    private TextField inputTextBorrarIPPorID;

    @FXML
    private Button inputButtonBorrarIPPorID;

    @FXML
    private Label resultadoDeBusquedaBorrarIPPorID;

    @FXML
    private Label numFilasBorradasBorrarIPPorID;

    @FXML
    private Button flechaDeVueltaBorrarIPPorID;

    private int totalDeleted = 0;

    @FXML
    private void initialize() {
        // allow Enter to trigger the delete flow
        inputTextBorrarIPPorID.setOnAction(ev -> onBorrarClicked());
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
    private void onBorrarClicked() {
        String idText = inputTextBorrarIPPorID.getText();
        if (idText == null || idText.isBlank()) {
            resultadoDeBusquedaBorrarIPPorID.setText("ID requerido");
            return;
        }

        // show modal confirmation dialog
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("ConfirmacionDeSeguridad.fxml"));
            Parent root = loader.load();
            ConfirmacionDeSeguridadController ctrl = loader.getController();
            if (ctrl == null) {
                resultadoDeBusquedaBorrarIPPorID.setText("Error: controlador de confirmación no disponible");
                return;
            }

            Stage dialog = new Stage();
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle("Confirmación");
            dialog.setScene(new Scene(root));
            dialog.showAndWait();

            boolean confirmed = ctrl.isConfirmed();
            if (!confirmed) {
                resultadoDeBusquedaBorrarIPPorID.setText("Borrado cancelado");
                return;
            }
        } catch (IOException e) {
            e.printStackTrace();
            resultadoDeBusquedaBorrarIPPorID.setText("Error al abrir confirmación: " + e.getMessage());
            return;
        }

        Object idVal = parseId(idText.trim());

        Task<Integer> t = new Task<>() {
            @Override
            protected Integer call() throws Exception {
                try {
                    return operaciones.deleteById(TableSelection.getSelectedTable(), "id", idVal);
                } catch (SQLException e) {
                    throw e;
                }
            }
        };

        t.setOnSucceeded(ev -> {
            Integer deletedObj = t.getValue();
            final int deleted = (deletedObj == null) ? 0 : deletedObj.intValue();
            if (deleted > 0) {
                totalDeleted += deleted;
                Platform.runLater(() -> {
                    numFilasBorradasBorrarIPPorID.setText("Filas borradas: " + totalDeleted);
                    resultadoDeBusquedaBorrarIPPorID.setText("Borrado correctamente (filas afectadas: " + deleted + ")");
                });
            } else {
                Platform.runLater(() -> resultadoDeBusquedaBorrarIPPorID.setText("No existe esa ID"));
            }
        });

        t.setOnFailed(ev -> {
            Throwable ex = t.getException();
            ex.printStackTrace();
            Platform.runLater(() -> resultadoDeBusquedaBorrarIPPorID.setText("Error: " + ex.getMessage()));
        });

        new Thread(t, "delete-by-id").start();
    }

    private Object parseId(String s) {
        try { return Integer.valueOf(s); } catch (NumberFormatException ex) { return s; }
    }

}
