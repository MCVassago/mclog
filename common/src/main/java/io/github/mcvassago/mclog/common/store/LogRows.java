package io.github.mcvassago.mclog.common.store;

import io.github.mcvassago.mclog.api.model.LogEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * The reads of the {@code logs} table that are the same SQL on every JDBC
 * backend, and the mapping of one row to a {@link LogEntry}.
 */
final class LogRows {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private LogRows() {
    }

    /**
     * Reads the newest entries.
     *
     * @param connection The connection; left open.
     * @param limit      The most entries; at least one is asked for.
     * @return The entries, newest first.
     * @throws SQLException When the query fails.
     */
    static List<LogEntry> recent(Connection connection, int limit) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, contents, created_at FROM logs ORDER BY id DESC LIMIT ?")) {
            statement.setInt(1, Math.max(1, limit));
            List<LogEntry> entries = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    entries.add(entry(rs));
                }
            }
            return entries;
        }
    }

    /**
     * Counts the entries.
     *
     * @param connection The connection; left open.
     * @return The number of rows in {@code logs}.
     * @throws SQLException When the query fails.
     */
    static long count(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM logs")) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }

    /**
     * Reads the entry on the current row.
     *
     * @param rs The result set.
     * @return The entry.
     * @throws SQLException When a column cannot be read.
     */
    static LogEntry entry(ResultSet rs) throws SQLException {
        return new LogEntry(rs.getLong("id"), rs.getString("contents"), Timestamps.read(rs, "created_at"));
    }
}
