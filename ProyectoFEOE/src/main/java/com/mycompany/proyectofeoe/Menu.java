package com.mycompany.proyectofeoe;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

    /**
     * Programa principal con menú interactivo para operar sobre tablas en schema {@code infoip}.
     *
     * <p>Proporciona un menú de consola para ejecutar operaciones CRUD y búsquedas sobre
     * la tabla seleccionada. La tabla por defecto es {@code listaip} y puede cambiarse
     * mediante la opción 7 (comprobando existencia previa).
     */
public class Menu {

    private static final Pattern IDENT = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        String currentTable = "listaip"; // valor por defecto solicitado
        String idCol = "id"; // ajustar si tu id es distinto

        boolean running = true;

        boolean dbOk = DBConnector.checkConnection();
        System.out.println("DB connection ok: " + dbOk);
        if (!dbOk) {
            System.err.println("Aviso: no se ha podido establecer conexión con la base de datos.\n" +
                    "Comprueba que las variables de entorno DB_HOST/DB_PORT/DB_NAME/DB_USER/DB_PASS estén bien configuradas.");
        }

        while (running) {
            System.out.println("\nElige una opción:");
            System.out.println("1 Insertar IP");
            System.out.println("2 Encontrar IP por ID");
            System.out.println("3 Actualizar IP por ID");
            System.out.println("4 Borrar IP por ID");
            System.out.println("5 Lista de todos los IPs");
            System.out.println("6 Buscar IP por patrón");
            System.out.println("7 Elegir tabla (actual: " + currentTable + ")");
            System.out.println("0 Salir del programa");
            System.out.print("Opción: ");

            String opt = sc.nextLine().trim();
            try {
                switch (opt) {
                    case "1": {
                        System.out.print("IP: ");
                        String ip = sc.nextLine().trim();
                        System.out.print("Descripción (se guardará en columna 'mac'): ");
                        String desc = sc.nextLine().trim();
                        Map<String, Object> values = new LinkedHashMap<>();
                        values.put("ip", ip);
                        values.put("mac", desc);
                        int inserted = operaciones.insert(currentTable, values);
                        System.out.println("Filas insertadas: " + inserted);
                        break;
                    }
                    case "2": {
                        System.out.print("ID: ");
                        String idIn = sc.nextLine().trim();
                        Object idVal = parseId(idIn);
                        Optional<Map<String, Object>> row = operaciones.getById(currentTable, idCol, idVal);
                        row.ifPresentOrElse(r -> {
                            Object ip = r.get("ip");
                            if (ip != null) System.out.println(ip);
                            else System.out.println(r);
                        }, () -> System.out.println("No encontrado"));
                        break;
                    }
                    case "3": {
                        System.out.print("ID a actualizar: ");
                        String idUpd = sc.nextLine().trim();
                        Object idValUpd = parseId(idUpd);
                        System.out.print("Nueva IP (vacío para no cambiar): ");
                        String nIp = sc.nextLine();
                        System.out.print("Nueva descripción (vacío para no cambiar): ");
                        String nDesc = sc.nextLine();
                        Map<String, Object> updates = new LinkedHashMap<>();
                        if (!nIp.isBlank()) updates.put("ip", nIp);
                        if (!nDesc.isBlank()) updates.put("descripcion", nDesc);
                        if (updates.isEmpty()) {
                            System.out.println("Nada que actualizar");
                            break;
                        }
                        int updated = operaciones.updateById(currentTable, idCol, idValUpd, updates);
                        System.out.println("Filas actualizadas: " + updated);
                        break;
                    }
                    case "4": {
                        System.out.print("ID a borrar: ");
                        String idDel = sc.nextLine().trim();
                        Object idValDel = parseId(idDel);
                        System.out.print("Confirmar borrado (s/n): ");
                        String conf = sc.nextLine().trim();
                        if (conf.equalsIgnoreCase("s")) {
                            int del = operaciones.deleteById(currentTable, idCol, idValDel);
                            System.out.println("Filas borradas: " + del);
                        } else System.out.println("Borrado cancelado");
                        break;
                    }
                    case "5": {
                        List<Map<String, Object>> all = operaciones.listAll(currentTable);
                        all.forEach(System.out::println);
                        System.out.println("Total: " + all.size());
                        break;
                    }
                    case "6": {
                        System.out.print("Columna a buscar (ej. ip): ");
                        String column = sc.nextLine().trim();
                        System.out.print("Expresión regular (Java): ");
                        String regex = sc.nextLine();
                        List<Map<String, Object>> found = operaciones.findByPattern(currentTable, column, regex);
                        found.forEach(System.out::println);
                        System.out.println("Encontrados: " + found.size());
                        break;
                    }
                    case "7": {
                        System.out.print("Nombre de la tabla (solo tabla, será usada en infoip.<tabla>): ");
                        String newTable = sc.nextLine().trim();
                        if (newTable.isBlank()) {
                            System.out.println("Nombre inválido, se mantiene: " + currentTable);
                        } else if (!isValidIdentifier(newTable)) {
                            System.out.println("Nombre de tabla inválido (caracteres permitidos: A-Za-z0-9_ y no empezar por dígito).");
                        } else {
                            if (checkTableExists(newTable)) {
                                currentTable = newTable;
                                System.out.println("Tabla actual cambiada a: " + currentTable);
                            } else {
                                System.out.println("La tabla infoip." + newTable + " no parece existir o no es accesible.");
                                System.out.println("No se crearán tablas automáticamente. Elige otra tabla o crea infoip." + newTable + " en la BD.");
                            }
                        }
                        break;
                    }
                    case "0":
                        running = false;
                        break;
                    default:
                        System.out.println("Opción inválida");
                }
            } catch (SQLException e) {
                System.err.println("Error de BD: " + e.getMessage());
                e.printStackTrace(System.err);
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
            }
        }

        sc.close();
        System.out.println("Saliendo...");
    }

    /**
     * Parse a string representation of an identifier value into an {@link Object}.
     * <p>
     * The helper attempts to parse the provided string as an {@link Integer}; if
     * parsing fails the original string is returned. This is convenient for
     * identifier columns that may be numeric or textual.
     *
     * @param s textual representation of the id
     * @return an Integer when {@code s} is numeric, otherwise the original string
     */
    private static Object parseId(String s) {
        try { return Integer.valueOf(s); } catch (NumberFormatException ex) { return s; }
    }

    private static boolean isValidIdentifier(String id) {
        if (id == null) return false;
        Matcher m = IDENT.matcher(id);
        return m.matches();
    }

    /**
     * Check whether a table with the given name exists in the {@code infoip}
     * schema and is accessible by the configured database user.
     * <p>
     * The method performs a lightweight {@code SELECT 1 FROM infoip.<table> LIMIT 1}
     * and returns {@code true} when the query succeeds (the table exists and is
     * readable). On any {@link SQLException} the method returns {@code false}.
     *
     * @param table table name (without schema)
     * @return {@code true} when the table exists and is accessible
     */
    private static boolean checkTableExists(String table) {
        if (!isValidIdentifier(table)) return false;
        String qualified = "infoip." + table;
        String sql = "SELECT 1 FROM " + qualified + " LIMIT 1";
        try (Connection conn = DBConnector.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return true; // exists and is queryable (may be empty)
        } catch (SQLException e) {
            return false;
        }
    }

}
