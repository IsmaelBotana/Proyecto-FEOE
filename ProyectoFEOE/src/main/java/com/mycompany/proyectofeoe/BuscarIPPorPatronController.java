package com.mycompany.proyectofeoe;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.beans.property.SimpleObjectProperty;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.*;

/**
 * Controller for BuscarIPPorPatron.fxml
 * Implements pattern search across listaip and historial_mac and displays results in a TableView.
 */
public class BuscarIPPorPatronController implements Initializable {

    @FXML
    private TextField columnaABuscarBuscarIPPorPatron;

    @FXML
    private TextField expresionRegularBuscarIPPorPatron;

    @FXML
    private javafx.scene.control.Button inputbuttomBuscarIPPorPatron;

    @FXML
    private javafx.scene.control.Button flechaDeVueltaBuscarIPPorPatron;

    @FXML
    private Label resultadoEncontradosBuscarIPPorPatron;

    @FXML
    private TableView<Map<String, Object>> tablaBuscarIPPorPatron;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // start with an empty table
        tablaBuscarIPPorPatron.getColumns().clear();
        tablaBuscarIPPorPatron.setItems(FXCollections.observableArrayList());

        // allow Enter to trigger search from regex field
        expresionRegularBuscarIPPorPatron.setOnAction(ev -> onBuscarClicked());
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
        String column = columnaABuscarBuscarIPPorPatron.getText();
        String regex = expresionRegularBuscarIPPorPatron.getText();

        if (column == null || column.isBlank()) {
            resultadoEncontradosBuscarIPPorPatron.setText("Columna requerida");
            return;
        }
        if (regex == null) regex = "";

        // make final copies for use inside the Task inner class
        final String colFinal = column;
        final String regexFinal = regex;

        resultadoEncontradosBuscarIPPorPatron.setText("Buscando...");

        Task<List<Map<String, Object>>> t = new Task<List<Map<String, Object>>>() {
            @Override
            protected List<Map<String, Object>> call() throws Exception {
                try {
                    List<Map<String, Object>> out = new ArrayList<>();
                    // search only the default table (listaip) for now
                    String table = TableSelection.getSelectedTable();
                    List<Map<String, Object>> a = operaciones.findByPattern(table, colFinal, regexFinal);
                    if (a != null) out.addAll(a);
                    return out;
                } catch (SQLException e) {
                    throw e;
                }
            }
        };

        t.setOnSucceeded(ev -> {
            List<Map<String, Object>> rows = t.getValue();
            if (rows == null) rows = Collections.emptyList();
            final List<Map<String, Object>> finalRows = rows;
            Platform.runLater(() -> {
                construirTabla(finalRows);
                resultadoEncontradosBuscarIPPorPatron.setText("Encontrados: " + finalRows.size());
            });
        });

        t.setOnFailed(ev -> {
            Throwable ex = t.getException();
            ex.printStackTrace();
            Platform.runLater(() -> resultadoEncontradosBuscarIPPorPatron.setText("Error: " + ex.getMessage()));
        });

        new Thread(t, "find-by-pattern").start();
    }

    private void construirTabla(List<Map<String, Object>> rows) {
        tablaBuscarIPPorPatron.getColumns().clear();

        // collect column names in insertion order
        LinkedHashSet<String> colNames = new LinkedHashSet<>();
        for (Map<String, Object> r : rows) {
            colNames.addAll(r.keySet());
        }

        for (String colName : colNames) {
            TableColumn<Map<String, Object>, Object> col = new TableColumn<>(colName);
            col.setCellValueFactory(cell -> {
                Map<String, Object> row = cell.getValue();
                Object v = (row == null) ? null : row.get(colName);
                return new SimpleObjectProperty<Object>(v);
            });
            col.setSortable(true);
            tablaBuscarIPPorPatron.getColumns().add(col);
        }

        ObservableList<Map<String, Object>> obs = FXCollections.observableArrayList();
        obs.addAll(rows);
        tablaBuscarIPPorPatron.setItems(obs);
    }

}
