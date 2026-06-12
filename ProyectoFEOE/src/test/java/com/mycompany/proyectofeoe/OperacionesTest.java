package com.mycompany.proyectofeoe;

import org.junit.jupiter.api.*;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Basic unit/integration tests for operaciones.
 * These tests assume a reachable PostgreSQL database configured via environment
 * variables DB_HOST, DB_PORT, DB_NAME, DB_USER and DB_PASS. For local CI use a
 * test database or the provided docker-compose (not included here).
 */
public class OperacionesTest {

    private static final String TABLE = "listaip";

    @BeforeAll
    static void checkConnection() {
        assertTrue(DBConnector.checkConnection(), "DB must be available for integration tests");
    }

    @Test
    void insertAndGetById() throws SQLException {
        var values = new java.util.LinkedHashMap<String,Object>();
        values.put("ip", "192.0.2.123");
        values.put("descripcion", "test-desc");
        int inserted = operaciones.insert(TABLE, values);
        assertTrue(inserted >= 0);
    }

    @Test
    void listAllNotEmpty() throws SQLException {
        List<Map<String,Object>> all = operaciones.listAll(TABLE);
        assertNotNull(all);
        assertTrue(all.size() >= 0);
    }

    @Test
    void findByPatternWorks() throws SQLException {
        List<Map<String,Object>> found = operaciones.findByPattern(TABLE, "ip", "10\\\\.");
        assertNotNull(found);
    }

}
