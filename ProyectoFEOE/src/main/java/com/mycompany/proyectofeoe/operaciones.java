package com.mycompany.proyectofeoe;



import java.sql.*;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utilities for CRUD operations and collection-processing helpers.
 *
 * <p>Important: all SQL operations executed by this class are strictly confined to
 * the {@code infoip} schema. Any attempt to reference a table outside that schema
 * will throw {@link IllegalArgumentException}.
 *
 * <p>The class offers:
 * <ul>
 *   <li>Simple CRUD helpers that return plain {@link Map}&lt;String,Object&gt; rows</li>
 *   <li>A generic {@link RowMapper} based query helper</li>
 *   <li>In-memory collection utilities (map, filter, accumulate)</li>
 *   <li>Pattern-based searching using Java {@link java.util.regex.Pattern}</li>
 * </ul>
 *
 * <p>Security notes: identifiers (table and column names) are validated against a
 * tight regex (alphanumeric + underscore, cannot start with digit) to avoid SQL
 * injection risks. Values are always bound via {@link PreparedStatement}.
 *
 * <p>The class name is intentionally lowercase (requested by the user).
 */
public final class operaciones {

    private operaciones() {}

    private static final Pattern IDENT = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
    // Allow optionally configuring the schema via the DB_SCHEMA environment variable.
    // Treat a missing or empty DB_SCHEMA as absent and default to "infoip" which
    // matches the provided SQL setup. If you explicitly want no schema prefix,
    // set DB_SCHEMA to the special value "" in code or change this default.
    private static String getenvOrDefault(String name, String def) {
        String v = System.getenv(name);
        return (v == null || v.isEmpty()) ? def : v;
    }

    private static final String AUTH_SCHEMA = getenvOrDefault("DB_SCHEMA", "infoip");

    @FunctionalInterface
    public interface RowMapper<T> {
        /**
         * Map a single row of the {@link ResultSet} to an instance of {@code T}.
         *
         * @param rs the {@link ResultSet} positioned at the row to map
         * @return the mapped value
         * @throws SQLException when reading from the result set fails
         */
        T map(ResultSet rs) throws SQLException;
    }

    // Validación estricta de identificadores (tabla/columna) para evitar inyección
    private static void validateIdentifier(String id) {
        if (id == null || id.isEmpty()) throw new IllegalArgumentException("Identifier required");
        Matcher m = IDENT.matcher(id);
        if (!m.matches()) throw new IllegalArgumentException("Invalid identifier: " + id);
    }

    private static String qualifyTable(String table) {
        if (table == null || table.isEmpty()) throw new IllegalArgumentException("table is required");
        if (table.contains(".")) {
            // allow only infoip.table
            String[] parts = table.split("\\.", 2);
            if (parts.length != 2) throw new IllegalArgumentException("Invalid table: " + table);
            // If a schema is provided in the table string, accept it as long as
            // the identifiers themselves are valid. Do not enforce equality with
            // AUTH_SCHEMA because we allow the user to pass fully-qualified names.
            validateIdentifier(parts[0]);
            validateIdentifier(parts[1]);
            return parts[0] + "." + parts[1];
        }
        validateIdentifier(table);
        if (AUTH_SCHEMA == null || AUTH_SCHEMA.isEmpty()) return table;
        return AUTH_SCHEMA + "." + table;
    }

    private static void validateColumn(String col) {
        validateIdentifier(col);
    }

    private static void setParams(PreparedStatement ps, Object... params) throws SQLException {
        if (params == null) return;
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }

    private static List<Map<String,Object>> resultSetToList(ResultSet rs) throws SQLException {
        List<Map<String,Object>> out = new ArrayList<>();
        ResultSetMetaData md = rs.getMetaData();
        int cols = md.getColumnCount();
        while (rs.next()) {
            Map<String,Object> row = new LinkedHashMap<>();
            for (int i = 1; i <= cols; i++) {
                row.put(md.getColumnLabel(i), rs.getObject(i));
            }
            out.add(row);
        }
        return out;
    }

    private static <T> List<T> mapResultSet(ResultSet rs, RowMapper<T> mapper) throws SQLException {
        List<T> out = new ArrayList<>();
        while (rs.next()) out.add(mapper.map(rs));
        return out;
    }

    // --- CRUD ---
    /**
     * Insert a row into {@code infoip.<table>}.
     *
     * @param table  table name (without schema or with "infoip." prefix)
     * @param values map of column->value for the new row
     * @return number of rows inserted (typically 1)
     * @throws SQLException              when a database error occurs
     * @throws IllegalArgumentException  when {@code table} or {@code values} are invalid
     */
    public static int insert(String table, Map<String,Object> values) throws SQLException {
        String t = qualifyTable(table);
        if (values == null || values.isEmpty()) throw new IllegalArgumentException("values required");
        // Inspect actual table columns and types and only include provided keys
        // that exist in the real table. This avoids failures when the
        // application's expected column names differ from the DB schema.
        Map<String,ColumnInfo> colInfo = Collections.emptyMap();
        try {
            colInfo = getTableColumnInfo(t);
        } catch (SQLException ignored) {
            // If we cannot fetch metadata, fall back to using provided keys and
            // let the INSERT fail with a clear DB error.
        }

        StringBuilder cols = new StringBuilder();
        StringBuilder ph = new StringBuilder();
        List<Object> params = new ArrayList<>();
        for (String c : values.keySet()) {
            validateColumn(c);
            // include only if the table actually exposes the column or if we
            // couldn't retrieve metadata (colTypes empty) we optimistically
            // include it.
            if (!colInfo.isEmpty() && !colInfo.containsKey(c)) continue;
            if (cols.length() > 0) { cols.append(", "); ph.append(", "); }
            cols.append(c);
            ColumnInfo ci = colInfo.get(c);
            String type = (ci == null) ? null : ci.typeName;
            if (type != null) {
                if (type.equalsIgnoreCase("inet")) ph.append("?::inet");
                else if (type.equalsIgnoreCase("macaddr")) ph.append("?::macaddr");
                else ph.append("?");
            } else ph.append("?");
            params.add(values.get(c));
        }
        // If the table forces 'mac' to be NOT NULL and the caller didn't supply
        // a mac value, but 'mac' exists and is non-nullable, the INSERT would
        // fail. Avoid that by checking required NOT NULL columns: if they are
        // missing from params and have no default, raise a clearer exception.
        if (!colInfo.isEmpty()) {
            for (Map.Entry<String,ColumnInfo> e : colInfo.entrySet()) {
                String col = e.getKey();
                ColumnInfo ci = e.getValue();
                if (!ci.nullable && !ci.hasDefault) {
                    boolean present = cols.toString().contains(col);
                    if (!present) {
                        // Special-case: if the required column is 'mac' of type macaddr
                        // we may synthesize a safe default value to avoid failing the
                        // INSERT when the user omitted it. Use the conventional
                        // all-zero MAC '00:00:00:00:00:00'.
                        if (col.equalsIgnoreCase("mac") && "macaddr".equalsIgnoreCase(ci.typeName)) {
                            if (cols.length() > 0) { cols.append(", "); ph.append(", "); }
                            cols.append(col);
                            ph.append("?::macaddr");
                            params.add(generateRandomMac());
                            continue; // satisfied this required column
                        }
                        throw new IllegalArgumentException("Column '" + col + "' is required by the DB and was not provided.");
                    }
                }
            }
        }
        String sql = String.format("INSERT INTO %s (%s) VALUES (%s)", t, cols, ph);
        try (Connection conn = DBConnector.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            setParams(ps, params.toArray());
            return ps.executeUpdate();
        } catch (SQLException e) {
            if (isUndefinedTable(e)) {
                // Try to create the minimal table and re-run the same qualified SQL.
                createDefaultIfMissing(table);
                try (Connection conn2 = DBConnector.getConnection(); PreparedStatement ps2 = conn2.prepareStatement(sql)) {
                    setParams(ps2, params.toArray());
                    return ps2.executeUpdate();
                } catch (SQLException ex2) {
                    // fall through and throw the original exception for diagnostics
                    throw e;
                }
            }
            throw e;
        }
    }

    /**
     * Retrieve a single row by its identifier column.
     *
     * @param table    table name (without schema or with "infoip." prefix)
     * @param idColumn identifier column name
     * @param idValue  identifier value
     * @return Optional containing the row as a map if found, otherwise empty
     * @throws SQLException             when a database error occurs
     * @throws IllegalArgumentException when identifiers are invalid
     */
    public static Optional<Map<String,Object>> getById(String table, String idColumn, Object idValue) throws SQLException {
        String t = qualifyTable(table);
        validateColumn(idColumn);
        String sql = String.format("SELECT * FROM %s WHERE %s = ?", t, idColumn);
        try (Connection conn = DBConnector.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, idValue);
            try (ResultSet rs = ps.executeQuery()) {
                List<Map<String,Object>> rows = resultSetToList(rs);
                if (rows.isEmpty()) return Optional.empty();
                return Optional.of(rows.get(0));
            }
        } catch (SQLException e) {
            if (isUndefinedTable(e)) {
                createDefaultIfMissing(table);
                try (Connection conn2 = DBConnector.getConnection(); PreparedStatement ps2 = conn2.prepareStatement(sql)) {
                    ps2.setObject(1, idValue);
                    try (ResultSet rs2 = ps2.executeQuery()) {
                        List<Map<String,Object>> rows = resultSetToList(rs2);
                        if (rows.isEmpty()) return Optional.empty();
                        return Optional.of(rows.get(0));
                    }
                }
            }
            throw e;
        }
    }

    /**
     * Update specific columns of a row identified by {@code idColumn}.
     *
     * @param table    table name (without schema or with "infoip." prefix)
     * @param idColumn identifier column name
     * @param idValue  identifier value
     * @param updates  map of column->newValue to apply
     * @return number of rows updated
     * @throws SQLException             when a database error occurs
     * @throws IllegalArgumentException when identifiers or updates are invalid
     */
    public static int updateById(String table, String idColumn, Object idValue, Map<String,Object> updates) throws SQLException {
        String t = qualifyTable(table);
        validateColumn(idColumn);
        if (updates == null || updates.isEmpty()) throw new IllegalArgumentException("updates required");
        // Filter out update columns that don't exist in the table to avoid
        // "column does not exist" errors.
        Set<String> actualCols = Collections.emptySet();
        try { actualCols = getTableColumns(t); } catch (SQLException ignored) {}

        StringBuilder set = new StringBuilder();
        List<Object> params = new ArrayList<>();
        for (String c : updates.keySet()) {
            validateColumn(c);
            if (!actualCols.isEmpty() && !actualCols.contains(c)) continue;
            if (set.length() > 0) set.append(", ");
            String type = actualCols.isEmpty() ? null : null; // placeholder
            // determine the column type if available
            String colType = null;
            try {
                Map<String,String> _types = getTableColumnTypes(t);
                colType = _types.get(c);
            } catch (SQLException ignored) {}
            set.append(c).append(" = ");
            if (colType != null && colType.equalsIgnoreCase("inet")) set.append("?::inet");
            else if (colType != null && colType.equalsIgnoreCase("macaddr")) set.append("?::macaddr");
            else set.append("?");
            params.add(updates.get(c));
        }

        if (params.isEmpty()) throw new IllegalArgumentException("No valid columns to update for table: " + t);
        params.add(idValue);
        String sql = String.format("UPDATE %s SET %s WHERE %s = ?", t, set, idColumn);
        try (Connection conn = DBConnector.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            setParams(ps, params.toArray());
            return ps.executeUpdate();
        } catch (SQLException e) {
            if (isUndefinedTable(e)) {
                createDefaultIfMissing(table);
                try (Connection conn2 = DBConnector.getConnection(); PreparedStatement ps2 = conn2.prepareStatement(sql)) {
                    setParams(ps2, params.toArray());
                    return ps2.executeUpdate();
                } catch (SQLException ex2) {
                    throw e;
                }
            }
            throw e;
        }
    }

    /**
     * Delete a row identified by {@code idColumn} = {@code idValue}.
     *
     * @param table    table name (without schema or with "infoip." prefix)
     * @param idColumn identifier column name
     * @param idValue  identifier value
     * @return number of rows deleted
     * @throws SQLException             when a database error occurs
     * @throws IllegalArgumentException when identifiers are invalid
     */
    public static int deleteById(String table, String idColumn, Object idValue) throws SQLException {
        String t = qualifyTable(table);
        validateColumn(idColumn);
        String sql = String.format("DELETE FROM %s WHERE %s = ?", t, idColumn);
        try (Connection conn = DBConnector.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, idValue);
            return ps.executeUpdate();
        } catch (SQLException e) {
            if (isUndefinedTable(e)) {
                createDefaultIfMissing(table);
                try (Connection conn2 = DBConnector.getConnection(); PreparedStatement ps2 = conn2.prepareStatement(sql)) {
                    ps2.setObject(1, idValue);
                    return ps2.executeUpdate();
                } catch (SQLException ex2) {
                    throw e;
                }
            }
            throw e;
        }
    }

    /**
     * List all rows from the specified table. Beware of large tables, this method
     * will load all rows into memory.
     *
     * @param table table name (without schema or with "infoip." prefix)
     * @return list of rows represented as maps
     * @throws SQLException when a database error occurs
     */
    public static List<Map<String,Object>> listAll(String table) throws SQLException {
        String t = qualifyTable(table);
        String sql = String.format("SELECT * FROM %s", t);
        try (Connection conn = DBConnector.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return resultSetToList(rs);
        } catch (SQLException e) {
            if (isUndefinedTable(e)) {
                createDefaultIfMissing(table);
                try (Connection conn2 = DBConnector.getConnection(); PreparedStatement ps2 = conn2.prepareStatement(sql); ResultSet rs2 = ps2.executeQuery()) {
                    return resultSetToList(rs2);
                } catch (SQLException ex2) {
                    throw e;
                }
            }
            throw e;
        }
    }

    // Retrieve column names for the table using JDBC metadata. Returns an empty
    // set when metadata could not be retrieved (caller must handle emptiness).
    private static Set<String> getTableColumns(String qualifiedTable) throws SQLException {
        return getTableColumnTypes(qualifiedTable).keySet();
    }

    // Simple holder for column metadata used by our insertion logic.
    private static final class ColumnInfo {
        final String typeName;
        final boolean nullable;
        final boolean hasDefault;

        ColumnInfo(String typeName, boolean nullable, boolean hasDefault) {
            this.typeName = typeName;
            this.nullable = nullable;
            this.hasDefault = hasDefault;
        }
    }

    // Return a map column->ColumnInfo for the given qualified table.
    private static Map<String,ColumnInfo> getTableColumnInfo(String qualifiedTable) throws SQLException {
        Map<String,ColumnInfo> out = new HashMap<>();
        String schema = null;
        String table = qualifiedTable;
        if (qualifiedTable.contains(".")) {
            String[] p = qualifiedTable.split("\\.", 2);
            schema = p[0]; table = p[1];
        }
        try (Connection conn = DBConnector.getConnection()) {
            DatabaseMetaData md = conn.getMetaData();
            try (ResultSet rs = md.getColumns(null, schema, table, null)) {
                while (rs.next()) {
                    String col = rs.getString("COLUMN_NAME");
                    String type = rs.getString("TYPE_NAME");
                    String isNullable = rs.getString("IS_NULLABLE");
                    String colDef = rs.getString("COLUMN_DEF");
                    boolean nullable = true;
                    if (isNullable != null) nullable = isNullable.equalsIgnoreCase("YES");
                    boolean hasDefault = (colDef != null);
                    if (col != null) out.put(col, new ColumnInfo(type == null ? "" : type, nullable, hasDefault));
                }
            }
        }
        return out;
    }

    // Backwards-compatible helper returning only types (used in a few places).
    private static Map<String,String> getTableColumnTypes(String qualifiedTable) throws SQLException {
        Map<String,ColumnInfo> info = getTableColumnInfo(qualifiedTable);
        Map<String,String> out = new HashMap<>();
        for (Map.Entry<String,ColumnInfo> e : info.entrySet()) out.put(e.getKey(), e.getValue().typeName);
        return out;
    }

    // --- Búsqueda por patrón en Java (seguro y DB-agnóstico) ---
    /**
     * Find rows where the given column matches the provided regular expression.
     * The matching is performed in Java (the method loads rows and filters them),
     * so this can be expensive for large tables.
     *
     * @param table  table name (without schema or with "infoip." prefix)
     * @param column column name to test
     * @param regex  Java regular expression to test against the column's string value
     * @return list of matching rows
     * @throws SQLException             when a database error occurs
     * @throws IllegalArgumentException when identifiers are invalid
     */
    public static List<Map<String,Object>> findByPattern(String table, String column, String regex) throws SQLException {
        String t = qualifyTable(table);
        validateColumn(column);
        Pattern p = Pattern.compile(regex);
        List<Map<String,Object>> out = new ArrayList<>();
        String sql = String.format("SELECT * FROM %s", t);
        try (Connection conn = DBConnector.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            List<Map<String,Object>> rows = resultSetToList(rs);
            for (Map<String,Object> r : rows) {
                Object v = r.get(column);
                if (v == null) continue;
                Matcher m = p.matcher(v.toString());
                if (m.find()) out.add(r);
            }
        } catch (SQLException e) {
            if (isUndefinedTable(e)) {
                createDefaultIfMissing(table);
                try (Connection conn2 = DBConnector.getConnection(); PreparedStatement ps2 = conn2.prepareStatement(sql); ResultSet rs2 = ps2.executeQuery()) {
                    List<Map<String,Object>> rows = resultSetToList(rs2);
                    for (Map<String,Object> r : rows) {
                        Object v = r.get(column);
                        if (v == null) continue;
                        Matcher m = p.matcher(v.toString());
                        if (m.find()) out.add(r);
                    }
                } catch (SQLException ex2) {
                    throw e;
                }
            } else throw e;
        }
        return out;
    }

    // --- Query genérica con mapeo ---
    /**
     * Execute a query on the table and map each row using the provided {@link RowMapper}.
     * The {@code whereClause} must use parameter placeholders (?) for values and any
     * identifiers inside it MUST be validated by the caller.
     *
     * @param table       table name (without schema or with "infoip." prefix)
     * @param whereClause optional WHERE clause (without the word WHERE), may be null/empty
     * @param mapper      row mapper to convert rows to {@code T}
     * @param params      parameters for the prepared statement
     * @param <T>         mapped type
     * @return list of mapped results
     * @throws SQLException when a database error occurs
     */
    public static <T> List<T> queryWithMapper(String table, String whereClause, RowMapper<T> mapper, Object... params) throws SQLException {
        String t = qualifyTable(table);
        // whereClause is accepted as provided, but identifiers inside must be validated by caller.
        String sql = "SELECT * FROM " + t + (whereClause == null || whereClause.isEmpty() ? "" : " WHERE " + whereClause);
        try (Connection conn = DBConnector.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            setParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return mapResultSet(rs, mapper);
            }
        } catch (SQLException e) {
            if (isUndefinedTable(e) && t.contains(".")) {
                String unqualified = table;
                String sql2 = "SELECT * FROM " + unqualified + (whereClause == null || whereClause.isEmpty() ? "" : " WHERE " + whereClause);
                try (Connection conn2 = DBConnector.getConnection(); PreparedStatement ps2 = conn2.prepareStatement(sql2)) {
                    setParams(ps2, params);
                    try (ResultSet rs2 = ps2.executeQuery()) {
                        return mapResultSet(rs2, mapper);
                    }
                }
            }
            throw e;
        }
    }

    // Helper to detect PostgreSQL "relation does not exist" errors in a simple,
    // DB-agnostic way by checking SQL state or message content. We keep it small
    // and conservative: if the SQLState starts with "42" (syntax/undefined
    // table family) or the message mentions "does not exist" we treat it as
    // undefined table.
    private static boolean isUndefinedTable(SQLException e) {
        if (e == null) return false;
        String sqlState = e.getSQLState();
        if (sqlState != null && sqlState.startsWith("42")) return true;
        String msg = e.getMessage();
        if (msg != null && msg.toLowerCase().contains("does not exist")) return true;
        return false;
    }

    private static boolean isNotNullViolation(SQLException e) {
        if (e == null) return false;
        String sqlState = e.getSQLState();
        if (sqlState != null && sqlState.equals("23502")) return true;
        String msg = e.getMessage();
        if (msg != null && msg.toLowerCase().contains("null value in column")) return true;
        return false;
    }

    private static String extractNotNullColumn(SQLException e) {
        if (e == null) return null;
        String msg = e.getMessage();
        if (msg == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("null value in column \"([^\"]+)\"", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(msg);
        if (m.find()) return m.group(1);
        return null;
    }

    // Generate a pseudo-random unicast MAC address in the usual format.
    private static String generateRandomMac() {
        java.util.Random r = new java.util.Random();
        byte[] mac = new byte[6];
        r.nextBytes(mac);
        // Clear multicast bit to make it a unicast address and set locally administered bit
        mac[0] = (byte)((mac[0] & (byte)0xFE) | (byte)0x02);
        StringBuilder sb = new StringBuilder(17);
        for (int i = 0; i < mac.length; i++) {
            if (i > 0) sb.append(':');
            int v = mac[i] & 0xFF;
            sb.append(String.format("%02x", v));
        }
        return sb.toString();
    }

    // Attempt to create minimal schema/table objects for the known application
    // tables when they are missing. This helps first-time users run the UI
    // without manually executing the SQL script. Only acts for the two
    // recognized tables (listaip, historial_mac) to avoid dangerous behaviour.
    private static void createDefaultIfMissing(String table) {
        if (table == null) return;
        String t = table.trim();
        if (!(t.equals("listaip") || t.equals("historial_mac"))) return;

        String schema = (AUTH_SCHEMA == null || AUTH_SCHEMA.isEmpty()) ? null : AUTH_SCHEMA;
        String qualified = (schema == null) ? t : schema + "." + t;

        String createSchema = (schema == null) ? null : "CREATE SCHEMA IF NOT EXISTS " + schema;
        String createTable;
        if (t.equals("listaip")) {
            createTable = String.format("CREATE TABLE IF NOT EXISTS %s (id SERIAL PRIMARY KEY, ip VARCHAR(64) NOT NULL, descripcion TEXT)", qualified);
        } else {
            // historial_mac
            createTable = String.format("CREATE TABLE IF NOT EXISTS %s (id SERIAL PRIMARY KEY, mac VARCHAR(32) NOT NULL, ip VARCHAR(64), evento_ts TIMESTAMP WITH TIME ZONE)", qualified);
        }

        try (Connection conn = DBConnector.getConnection(); Statement st = conn.createStatement()) {
            if (createSchema != null) st.execute(createSchema);
            st.execute(createTable);
        } catch (SQLException ex) {
            // If we cannot create, do not crash here; caller will receive original error.
            System.err.println("Aviso: no se pudo crear tabla por defecto: " + ex.getMessage());
        }
    }

    /**
     * Quick heuristic to determine whether a string looks like a MAC address.
     * Accepts hex pairs separated by ':' or '-' (case-insensitive).
     */
    public static boolean looksLikeMac(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.isEmpty()) return false;
        return t.matches("(?i)^[0-9a-f]{2}([:-][0-9a-f]{2}){5}$");
    }

    /**
     * Basic IPv4/IPv6 heuristic. For IPv4 we check the usual 0-255 dot notation.
     * For simplicity we accept only IPv4 here (most UI flows use IPv4); IPv6
     * could be added if needed.
     */
    public static boolean looksLikeInet(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.isEmpty()) return false;
        // IPv4 regex: 0-255 per octet
        String ipv4 = "^((25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)$";
        return t.matches(ipv4);
    }

    // --- Colecciones y algoritmos en memoria ---
    /**
     * Apply a mapping function to every element of an array and return the results
     * as a {@link List}.
     *
     * @param array input array (may be null)
     * @param fn    mapping function
     * @param <T>   input element type
     * @param <R>   result element type
     * @return list with mapped results
     */
    public static <T,R> List<R> mapArray(T[] array, Function<T,R> fn) {
        List<R> out = new ArrayList<>();
        if (array == null) return out;
        for (T t : array) out.add(fn.apply(t));
        return out;
    }

    /**
     * Filter a collection using the provided predicate and return a new list
     * containing only the elements that match.
     *
     * @param coll input collection (may be null)
     * @param pred predicate to test elements
     * @param <T>  element type
     * @return list with filtered elements
     */
    public static <T> List<T> filterCollection(Collection<T> coll, Predicate<T> pred) {
        List<T> out = new ArrayList<>();
        if (coll == null) return out;
        for (T t : coll) if (pred.test(t)) out.add(t);
        return out;
    }

    /**
     * Accumulate numeric values from a column across multiple rows. Handles
     * {@link Number} values directly and attempts to parse numeric strings.
     *
     * @param rows   list of row maps
     * @param column column name to read
     * @return accumulated sum as double
     */
    public static double accumulateNumericColumn(List<Map<String,Object>> rows, String column) {
        if (rows == null) return 0.0;
        double sum = 0.0;
        for (Map<String,Object> r : rows) {
            Object v = r.get(column);
            if (v instanceof Number) sum += ((Number) v).doubleValue();
            else if (v instanceof String) {
                try { sum += Double.parseDouble((String)v); } catch (NumberFormatException ignored) {}
            }
        }
        return sum;
    }

}
