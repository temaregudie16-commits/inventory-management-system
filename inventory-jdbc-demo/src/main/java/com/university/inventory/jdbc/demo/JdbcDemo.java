package com.university.inventory.jdbc.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.sql.*;
import java.util.Properties;

public class JdbcDemo {
    private static final Logger log = LoggerFactory.getLogger(JdbcDemo.class);

    private static String DB_URL;
    private static String DB_USER;
    private static String DB_PASSWORD;

    static {
        loadConfig();
    }

    private static void loadConfig() {
        try (InputStream input = JdbcDemo.class.getClassLoader().getResourceAsStream("jdbc-demo.properties")) {
            Properties prop = new Properties();
            if (input == null) {
                log.warn("jdbc-demo.properties not found, using defaults");
                DB_URL = "jdbc:postgresql://localhost:5432/inventory_db";
                DB_USER = "inventory_user";
                DB_PASSWORD = System.getenv("DB_PASSWORD");
            } else {
                prop.load(input);
                DB_URL = prop.getProperty("db.url", "jdbc:postgresql://localhost:5432/inventory_db");
                DB_USER = prop.getProperty("db.user", "inventory_user");
                DB_PASSWORD = prop.getProperty("db.password", System.getenv("DB_PASSWORD"));
            }
        } catch (IOException ex) {
            log.error("Error loading config", ex);
            DB_URL = "jdbc:postgresql://localhost:5432/inventory_db";
            DB_USER = "inventory_user";
            DB_PASSWORD = System.getenv("DB_PASSWORD");
        }
    }

    public static Connection getConnection() throws SQLException {
        if (DB_PASSWORD == null || DB_PASSWORD.isBlank()) {
            throw new SQLException("Database password is missing. Set DB_PASSWORD or configure jdbc-demo.properties.");
        }
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    public static void demonstrateJdbcOperations() {
        log.info("=== Starting JDBC Demonstration ===");

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);

            // 1. Demonstrate PreparedStatement for INSERT
            demonstrateInsert(conn);

            // 2. Demonstrate PreparedStatement for SELECT
            demonstrateSelect(conn);

            // 3. Demonstrate PreparedStatement for UPDATE
            demonstrateUpdate(conn);

            // 4. Demonstrate Transaction Management
            demonstrateTransaction(conn);

            // 5. Demonstrate Batch Operations
            demonstrateBatchOperations(conn);

            // 6. Demonstrate Metadata
            demonstrateMetadata(conn);

            conn.commit();
            log.info("=== JDBC Demonstration Completed Successfully ===");

        } catch (SQLException e) {
            log.error("JDBC Demonstration failed", e);
        }
    }

    private static void demonstrateInsert(Connection conn) throws SQLException {
        log.info("--- INSERT Demonstration ---");

        String sql = "INSERT INTO categories (id, name, description, sort_order, is_active, created_at, updated_at, created_by, updated_by, version) " +
                     "VALUES (?, ?, ?, ?, ?, NOW(), NOW(), ?, ?, ?) " +
                     "ON CONFLICT (name) DO NOTHING";

        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            java.util.UUID id = java.util.UUID.randomUUID();
            stmt.setObject(1, id);
            stmt.setString(2, "JDBC Demo Category");
            stmt.setString(3, "Category created via JDBC demo");
            stmt.setInt(4, 99);
            stmt.setBoolean(5, true);
            stmt.setString(6, "jdbc-demo");
            stmt.setString(7, "jdbc-demo");
            stmt.setInt(8, 0);

            int rowsAffected = stmt.executeUpdate();
            log.info("Inserted {} row(s)", rowsAffected);

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    log.info("Generated ID: {}", rs.getObject(1));
                }
            }
        }
    }

    private static void demonstrateSelect(Connection conn) throws SQLException {
        log.info("--- SELECT Demonstration ---");

        String sql = "SELECT id, name, description, sort_order, is_active, created_at FROM categories WHERE is_active = ? ORDER BY sort_order, name";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBoolean(1, true);

            try (ResultSet rs = stmt.executeQuery()) {
                log.info("{:<36} {:<30} {:<50} {:<10} {:<10} {}",
                    "ID", "Name", "Description", "Sort", "Active", "Created At");
                log.info("{}", "-".repeat(150));

                while (rs.next()) {
                    log.info("{:<36} {:<30} {:<50} {:<10} {:<10} {}",
                        rs.getObject("id"),
                        truncate(rs.getString("name"), 30),
                        truncate(rs.getString("description"), 50),
                        rs.getInt("sort_order"),
                        rs.getBoolean("is_active"),
                        rs.getTimestamp("created_at"));
                }
            }
        }
    }

    private static void demonstrateUpdate(Connection conn) throws SQLException {
        log.info("--- UPDATE Demonstration ---");

        String sql = "UPDATE categories SET description = ?, updated_at = NOW(), updated_by = ?, version = version + 1 " +
                     "WHERE name = ? AND version = ?";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "Updated via JDBC demo - " + System.currentTimeMillis());
            stmt.setString(2, "jdbc-demo-update");
            stmt.setString(3, "JDBC Demo Category");
            stmt.setInt(4, 0);

            int rowsAffected = stmt.executeUpdate();
            log.info("Updated {} row(s)", rowsAffected);

            if (rowsAffected == 0) {
                log.warn("No rows updated - possible concurrent modification");
            }
        }
    }

    private static void demonstrateTransaction(Connection conn) throws SQLException {
        log.info("--- Transaction Demonstration ---");

        String insertItemSql = "INSERT INTO items (id, item_code, name, category_id, unit_price, quantity, reorder_level, " +
                               "is_active, is_asset, created_at, updated_at, created_by, updated_by, version) " +
                               "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW(), ?, ?, ?)";

        String insertTxnSql = "INSERT INTO transactions (id, item_id, transaction_type, quantity, transaction_date, " +
                              "performed_by_id, performed_by_name, is_approved, created_at, updated_at, created_by, updated_by, version) " +
                              "VALUES (?, ?, ?, ?, NOW(), ?, ?, ?, NOW(), NOW(), ?, ?, ?)";

        java.util.UUID itemId = java.util.UUID.randomUUID();
        java.util.UUID txnId = java.util.UUID.randomUUID();
        java.util.UUID userId = java.util.UUID.fromString("b0eebc99-9c0b-4ef8-bb6d-6bb9bd380b11"); // admin user

        try (PreparedStatement itemStmt = conn.prepareStatement(insertItemSql);
             PreparedStatement txnStmt = conn.prepareStatement(insertTxnSql)) {

            // Insert item
            itemStmt.setObject(1, itemId);
            itemStmt.setString(2, "JDBC-DEMO-001");
            itemStmt.setString(3, "JDBC Demo Item");
            itemStmt.setObject(4, java.util.UUID.fromString("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11")); // Electronics category
            itemStmt.setBigDecimal(5, new java.math.BigDecimal("99.99"));
            itemStmt.setInt(6, 100);
            itemStmt.setInt(7, 10);
            itemStmt.setBoolean(8, true);
            itemStmt.setBoolean(9, false);
            itemStmt.setString(10, "jdbc-demo-tx");
            itemStmt.setString(11, "jdbc-demo-tx");
            itemStmt.setInt(12, 0);
            itemStmt.executeUpdate();

            // Insert transaction
            txnStmt.setObject(1, txnId);
            txnStmt.setObject(2, itemId);
            txnStmt.setString(3, "RECEIPT");
            txnStmt.setInt(4, 100);
            txnStmt.setObject(5, userId);
            txnStmt.setString(6, "JDBC Demo User");
            txnStmt.setBoolean(7, true);
            txnStmt.setString(8, "jdbc-demo-tx");
            txnStmt.setString(9, "jdbc-demo-tx");
            txnStmt.setInt(10, 0);
            txnStmt.executeUpdate();

            log.info("Transaction completed: Item and transaction created atomically");
        }
    }

    private static void demonstrateBatchOperations(Connection conn) throws SQLException {
        log.info("--- Batch Operations Demonstration ---");

        String sql = "INSERT INTO categories (id, name, description, sort_order, is_active, created_at, updated_at, created_by, updated_by, version) " +
                     "VALUES (?, ?, ?, ?, ?, NOW(), NOW(), ?, ?, ?) " +
                     "ON CONFLICT (name) DO NOTHING";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) {
                stmt.setObject(1, java.util.UUID.randomUUID());
                stmt.setString(2, "Batch Category " + i);
                stmt.setString(3, "Category created via batch operation " + i);
                stmt.setInt(4, 100 + i);
                stmt.setBoolean(5, true);
                stmt.setString(6, "jdbc-batch");
                stmt.setString(7, "jdbc-batch");
                stmt.setInt(8, 0);
                stmt.addBatch();
            }

            int[] results = stmt.executeBatch();
            int successCount = 0;
            for (int result : results) {
                if (result > 0) successCount++;
            }
            log.info("Batch insert: {} successful, {} total", successCount, results.length);
        }
    }

    private static void demonstrateMetadata(Connection conn) throws SQLException {
        log.info("--- Database Metadata Demonstration ---");

        DatabaseMetaData metaData = conn.getMetaData();

        log.info("Database Product: {} {}", metaData.getDatabaseProductName(), metaData.getDatabaseProductVersion());
        log.info("Driver: {} {}", metaData.getDriverName(), metaData.getDriverVersion());
        log.info("URL: {}", metaData.getURL());
        log.info("User: {}", metaData.getUserName());
        log.info("Supports Transactions: {}", metaData.supportsTransactions());
        log.info("Supports Batch Updates: {}", metaData.supportsBatchUpdates());
        log.info("Max Connections: {}", metaData.getMaxConnections());

        // Table metadata
        try (ResultSet tables = metaData.getTables(null, "public", "%", new String[]{"TABLE"})) {
            log.info("Tables in public schema:");
            while (tables.next()) {
                String tableName = tables.getString("TABLE_NAME");
                log.info("  - {}", tableName);

                // Column metadata for each table
                try (ResultSet columns = metaData.getColumns(null, "public", tableName, "%")) {
                    while (columns.next()) {
                        log.info("      {} {} {}",
                            columns.getString("COLUMN_NAME"),
                            columns.getString("TYPE_NAME"),
                            columns.getString("IS_NULLABLE"));
                    }
                }
            }
        }
    }

    private static String truncate(String str, int maxLength) {
        if (str == null) return "";
        return str.length() > maxLength ? str.substring(0, maxLength - 3) + "..." : str;
    }

    public static void main(String[] args) {
        demonstrateJdbcOperations();
    }
}
