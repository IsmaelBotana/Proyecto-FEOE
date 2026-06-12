package com.mycompany.proyectofeoe;

import java.io.IOException;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.MapValueFactory;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;

import java.net.URL;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.*;
import javafx.scene.control.Button;

/**
 * Controller that loads any table from the database and displays it in a TableView.
 * Columns are created dynamically from the ResultSet metadata.
 */
public class ListarTodosLosIPsController implements Initializable {

    @FXML
    private TableView<Map<String, Object>> tableView;

    @FXML
    private javafx.scene.control.Label statusLabel;
    
    @FXML
    private Button flechaDeVueltaListaDeTodosLosIPs;
    
    @FXML
    private void onVolverClicked() {
        try {
            App.setRoot("Menu");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Load the default table when the FXML is shown so the TableView is populated.
        // Use the same default name as the console Menu.
        try {
            cargar(TableSelection.getSelectedTable());
        } catch (Exception ex) {
            // Avoid breaking UI initialization; log to stderr so the developer can see the issue.
            ex.printStackTrace();
        }
    }

    /**
     * Public method to load a table by name. It builds a "SELECT * FROM <table>" query.
     * The caller should ensure the tableName is safe (white-list or internal usage).
     */
    public void cargar(String tableName) {
        if (tableName == null || tableName.trim().isEmpty()) return;
        // Basic safety: allow only letters, digits and underscore in table name
        if (!tableName.matches("[A-Za-z0-9_]+")) throw new IllegalArgumentException("Invalid table name");

        // Decide which qualified name to use by performing a lightweight check
        String candidate = tableName; // try bare name first
        if (!exists(candidate)) {
            String q = "infoip." + tableName;
            if (exists(q)) candidate = q;
        }

        String sql = String.format("SELECT * FROM %s", candidate);
        cargarConsulta(sql);
    }

    private boolean exists(String qualifiedTable) {
        // quick existence check: SELECT 1 FROM <qualifiedTable> LIMIT 1
        String sql = String.format("SELECT 1 FROM %s LIMIT 1", qualifiedTable);
        try (Connection c = DBConnector.getConnection(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Execute the given query in a background thread and populate the TableView.
     */
    public void cargarConsulta(String sql) {
        // show loading status
        Platform.runLater(() -> statusLabel.setText("Cargando..."));

        Task<LoadResult> task = new Task<LoadResult>() {
            @Override
            protected LoadResult call() throws Exception {
                try (Connection conn = DBConnector.getConnection();
                     Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(sql)) {

                    ResultSetMetaData meta = rs.getMetaData();
                    int colCount = meta.getColumnCount();

                    List<String> columnNames = new ArrayList<>(colCount);
                    for (int i = 1; i <= colCount; i++) {
                        columnNames.add(meta.getColumnLabel(i));
                    }

                    ObservableList<Map<String, Object>> rows = FXCollections.observableArrayList();
                    while (rs.next()) {
                        Map<String, Object> row = new HashMap<>();
                        for (int i = 1; i <= colCount; i++) {
                            Object v = rs.getObject(i);
                            row.put(columnNames.get(i - 1), v);
                        }
                        rows.add(row);
                    }

                    return new LoadResult(columnNames, rows);
                }
            }
        };

        task.setOnSucceeded(ev -> {
            construirTabla(task.getValue());
            Platform.runLater(() -> statusLabel.setText("Filas: " + task.getValue().rows.size() + " (SQL: " + sql + ")"));
        });
        task.setOnFailed(ev -> {
            Throwable ex = task.getException();
            ex.printStackTrace();
            Platform.runLater(() -> statusLabel.setText("Error: " + ex.getMessage()));
        });

        Thread t = new Thread(task, "load-table-task");
        t.setDaemon(true);
        t.start();
    }

    private void construirTabla(LoadResult r) {
        Platform.runLater(() -> {
            tableView.getColumns().clear();

            for (String colName : r.columnNames) {
                TableColumn<Map<String, Object>, Object> col = new TableColumn<>(colName);
                // Use a lambda-backed cell value factory to avoid generic inference issues
                col.setCellValueFactory(cell -> {
                    Map<String, Object> row = cell.getValue();
                    Object v = (row == null) ? null : row.get(colName);
                    return new SimpleObjectProperty<Object>(v);
                });
                col.setSortable(true);
                tableView.getColumns().add(col);
            }

            tableView.setItems(r.rows);
        });
    }

    private static class LoadResult {
        final List<String> columnNames;
        final ObservableList<Map<String, Object>> rows;

        LoadResult(List<String> columnNames, ObservableList<Map<String, Object>> rows) {
            this.columnNames = columnNames;
            this.rows = rows;
        }
    }
}
