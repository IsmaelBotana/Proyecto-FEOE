package com.mycompany.proyectofeoe;

import javafx.fxml.FXML;
import javafx.scene.control.Button;

import java.io.IOException;

/**
 * Controller for ElegirTabla.fxml
 * Allows selecting the active table between listaip and historial_mac.
 */
public class ElegirTablaController {

    @FXML
    private Button flechaDeVueltaElegirTabla;

    @FXML
    private Button listaIPElegirTabla;

    @FXML
    private Button historialMacElegirTabla;

    @FXML
    private void initialize() {
        // default selection is listaip; keep its button disabled to show selection
        TableSelection.setSelectedTable("listaip");
        listaIPElegirTabla.setDisable(true);
        historialMacElegirTabla.setDisable(false);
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
    private void onListaIPClicked() {
        TableSelection.setSelectedTable("listaip");
        listaIPElegirTabla.setDisable(true);
        historialMacElegirTabla.setDisable(false);
    }

    @FXML
    private void onHistorialMacClicked() {
        TableSelection.setSelectedTable("historial_mac");
        historialMacElegirTabla.setDisable(true);
        listaIPElegirTabla.setDisable(false);
    }
}
