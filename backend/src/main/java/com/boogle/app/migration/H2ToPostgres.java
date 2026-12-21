package com.boogle.app.migration;

import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** One-time copy into an empty schema created by the postgres Spring profile. */
public final class H2ToPostgres {
    private static final List<String> TABLES = List.of(
            "members", "boards", "books", "book_likes", "book_rating", "book_reviews",
            "board_posts", "board_posts_likes", "board_posts_comments", "members_follows",
            "notifications", "board_posts_images", "board_posts_reports");

    private H2ToPostgres() { }

    public static void main(String[] args) throws Exception {
        String sourceUrl = required("MIGRATION_SOURCE_URL");
        if (!sourceUrl.startsWith("jdbc:h2:file:") || !sourceUrl.contains("IFEXISTS=TRUE")) {
            throw new IllegalArgumentException("Source must be an existing H2 file (use IFEXISTS=TRUE).");
        }
        if (args.length == 1 && args[0].equals("--inspect-source")) {
            try (Connection source = DriverManager.getConnection(sourceUrl,
                    System.getenv().getOrDefault("MIGRATION_SOURCE_USER", "sa"),
                    System.getenv().getOrDefault("MIGRATION_SOURCE_PASSWORD", ""))) {
                source.setReadOnly(true);
                verifySourceTables(source);
                for (String table : TABLES) System.out.println(table + ": " + count(source, table));
            }
            return;
        }
        if (args.length != 0) throw new IllegalArgumentException("Unsupported argument.");
        String targetUrl = required("MIGRATION_TARGET_URL");
        if (!targetUrl.startsWith("jdbc:postgresql:")) {
            throw new IllegalArgumentException("Target must be PostgreSQL.");
        }

        try (Connection source = DriverManager.getConnection(sourceUrl,
                    System.getenv().getOrDefault("MIGRATION_SOURCE_USER", "sa"),
                    System.getenv().getOrDefault("MIGRATION_SOURCE_PASSWORD", ""));
             Connection target = DriverManager.getConnection(targetUrl,
                    required("MIGRATION_TARGET_USER"), required("MIGRATION_TARGET_PASSWORD"))) {
            source.setReadOnly(true);
            target.setAutoCommit(false);
            try {
                verifySourceTables(source);
                verifyEmptyTarget(target);
                Map<String, Long> counts = new LinkedHashMap<>();
                for (String table : TABLES) {
                    counts.put(table, copyTable(source, target, table));
                }
                for (String table : TABLES) {
                    resetIdentity(target, table, counts.get(table));
                }
                target.commit();
                counts.forEach((table, count) -> System.out.println(table + ": " + count + " rows"));
                System.out.println("Migration committed. Validate application behavior before cutover.");
            } catch (Exception e) {
                target.rollback();
                throw e;
            }
        }
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + name);
        return value;
    }

    private static void verifySourceTables(Connection source) throws SQLException {
        Set<String> found = new HashSet<>();
        try (Statement statement = source.createStatement();
             ResultSet rows = statement.executeQuery("SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES "
                     + "WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_TYPE = 'BASE TABLE'")) {
            while (rows.next()) found.add(rows.getString(1).toLowerCase(Locale.ROOT));
        }
        if (!found.equals(new HashSet<>(TABLES))) {
            throw new IllegalStateException("H2 table set differs from migration plan. Found: " + found);
        }
    }

    private static void verifyEmptyTarget(Connection target) throws SQLException {
        for (String table : TABLES) {
            if (count(target, table) != 0) {
                throw new IllegalStateException("PostgreSQL table is not empty: " + table);
            }
        }
    }

    private static long copyTable(Connection source, Connection target, String table) throws SQLException {
        try (Statement read = source.createStatement();
             ResultSet rows = read.executeQuery("SELECT * FROM " + table)) {
            ResultSetMetaData metadata = rows.getMetaData();
            List<String> columns = java.util.stream.IntStream.rangeClosed(1, metadata.getColumnCount())
                    .mapToObj(index -> {
                        try { return metadata.getColumnLabel(index).toLowerCase(Locale.ROOT); }
                        catch (SQLException e) { throw new IllegalStateException(e); }
                    }).toList();
            Set<String> targetColumns = new LinkedHashSet<>();
            try (Statement check = target.createStatement();
                 ResultSet schema = check.executeQuery("SELECT * FROM " + table + " WHERE 1 = 0")) {
                ResultSetMetaData targetMeta = schema.getMetaData();
                for (int i = 1; i <= targetMeta.getColumnCount(); i++) {
                    targetColumns.add(targetMeta.getColumnLabel(i).toLowerCase(Locale.ROOT));
                }
            }
            if (!targetColumns.containsAll(columns) || !new HashSet<>(columns).containsAll(targetColumns)) {
                throw new IllegalStateException("Column mismatch in " + table + ": H2=" + columns
                        + ", PostgreSQL=" + targetColumns);
            }

            String placeholders = String.join(", ", java.util.Collections.nCopies(columns.size(), "?"));
            String sql = "INSERT INTO " + table + " (" + String.join(", ", columns) + ") VALUES ("
                    + placeholders + ")";
            long copied = 0;
            long binaryBytes = 0;
            try (PreparedStatement insert = target.prepareStatement(sql)) {
                while (rows.next()) {
                    for (int i = 1; i <= columns.size(); i++) {
                        Object value = rows.getObject(i);
                        if (value instanceof Blob blob) {
                            byte[] bytes = blob.getBytes(1, Math.toIntExact(blob.length()));
                            binaryBytes += bytes.length;
                            insert.setBytes(i, bytes);
                            blob.free();
                        } else if (value instanceof Clob clob) {
                            insert.setString(i, clob.getSubString(1, Math.toIntExact(clob.length())));
                            clob.free();
                        } else if (value instanceof byte[] bytes) {
                            binaryBytes += bytes.length;
                            insert.setBytes(i, bytes);
                        } else {
                            insert.setObject(i, value);
                        }
                    }
                    insert.executeUpdate();
                    copied++;
                }
            }
            if (count(target, table) != copied) throw new IllegalStateException("Row count mismatch: " + table);
            String binaryColumn = table.equals("books") ? "image_url"
                    : table.equals("board_posts_images") ? "data" : null;
            if (binaryColumn != null) {
                try (Statement check = target.createStatement();
                     ResultSet result = check.executeQuery("SELECT COALESCE(SUM(octet_length("
                             + binaryColumn + ")), 0) FROM " + table)) {
                    result.next();
                    if (result.getLong(1) != binaryBytes) {
                        throw new IllegalStateException("Binary byte count mismatch: " + table);
                    }
                }
            }
            return copied;
        }
    }

    private static long count(Connection connection, String table) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rows.next();
            return rows.getLong(1);
        }
    }

    private static void resetIdentity(Connection target, String table, long count) throws SQLException {
        if (count == 0) return;
        String sequence;
        try (PreparedStatement lookup = target.prepareStatement("SELECT pg_get_serial_sequence(?, 'id')")) {
            lookup.setString(1, table);
            try (ResultSet result = lookup.executeQuery()) {
                result.next();
                sequence = result.getString(1);
            }
        }
        if (sequence == null) throw new IllegalStateException("No identity sequence for " + table);
        long maxId;
        try (Statement statement = target.createStatement();
             ResultSet result = statement.executeQuery("SELECT MAX(id) FROM " + table)) {
            result.next();
            maxId = result.getLong(1);
        }
        try (PreparedStatement reset = target.prepareStatement("SELECT setval(CAST(? AS regclass), ?, true)")) {
            reset.setString(1, sequence);
            reset.setLong(2, maxId);
            reset.executeQuery().close();
        }
    }
}
