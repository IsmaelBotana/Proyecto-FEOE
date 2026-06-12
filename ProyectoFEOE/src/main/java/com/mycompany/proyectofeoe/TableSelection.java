package com.mycompany.proyectofeoe;

/**
 * Small global holder for the currently selected table.
 * Default is "listaip". For now we only allow "listaip" and "historial_mac"
 * because the UI offers only those choices.
 */
public final class TableSelection {
    private static String selected = "listaip";

    private TableSelection() {}

    public static synchronized String getSelectedTable() {
        return selected;
    }

    public static synchronized void setSelectedTable(String table) {
        if (table == null) return;
        String t = table.trim();
        if (t.equals("listaip") || t.equals("historial_mac")) selected = t;
        // ignore other values for safety; operaciones.* will validate fully when used
    }
}
