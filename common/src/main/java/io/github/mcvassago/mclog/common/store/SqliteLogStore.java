package io.github.mcvassago.mclog.common.store;

import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.api.storage.ILogStore;
import io.github.mcvassago.mclog.common.vector.Vectors;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The log in a local SQLite file, the zero-configuration default.
 *
 * <p>The schema follows the reference PostgreSQL one, adapted to SQLite: the id
 * is an {@code INTEGER PRIMARY KEY AUTOINCREMENT} and the embedding, which
 * SQLite has no type for, is stored as its {@code [a,b,c]} literal. A search
 * reads every embedding of the query's model and ranks them by cosine
 * similarity in Java, which suits the size of a single server's log.</p>
 *
 * <p>SQLite allows one writer, so the store keeps one connection and runs every
 * statement under its lock.</p>
 */
public final class SqliteLogStore implements ILogStore {

    /**
     * The database file.
     */
    private final Path file;

    /**
     * The open connection; null until {@link #initialize()}.
     */
    private Connection connection;

    /**
     * Builds a store over a file, which is created on {@link #initialize()}.
     *
     * @param file The database file.
     */
    public SqliteLogStore(Path file) {
        this.file = file;
    }

    @Override
    public String backend() {
        return "sqlite";
    }

    @Override
    public int dimensions() {
        return 0;
    }

    @Override
    public synchronized void initialize() {
        try {
            Path parent = this.file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            this.connection = DriverManager.getConnection("jdbc:sqlite:" + this.file.toAbsolutePath());
            try (Statement statement = this.connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                statement.execute("PRAGMA journal_mode = WAL");
                statement.execute("CREATE TABLE IF NOT EXISTS logs ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "contents TEXT NOT NULL, "
                        + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
                statement.execute("CREATE TABLE IF NOT EXISTS log_embeddings ("
                        + "log_id INTEGER NOT NULL, "
                        + "model_name VARCHAR(255) NOT NULL, "
                        + "embedding TEXT NOT NULL, "
                        + "PRIMARY KEY (log_id, model_name), "
                        + "FOREIGN KEY (log_id) REFERENCES logs (id) ON DELETE CASCADE)");
                statement.execute("CREATE INDEX IF NOT EXISTS idx_log_embeddings_model ON log_embeddings (model_name)");
            }
        } catch (Exception e) {
            throw new LogException("Could not open the SQLite log at " + this.file + ": " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized LogEntry insert(String contents) {
        try (PreparedStatement insert = connection().prepareStatement(
                "INSERT INTO logs (contents) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            insert.setString(1, contents);
            insert.executeUpdate();
            long id;
            try (ResultSet keys = insert.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new LogException("SQLite returned no id for the new log entry.");
                }
                id = keys.getLong(1);
            }
            try (PreparedStatement read = connection().prepareStatement("SELECT id, contents, created_at FROM logs WHERE id = ?")) {
                read.setLong(1, id);
                try (ResultSet rs = read.executeQuery()) {
                    if (!rs.next()) {
                        throw new LogException("The new log entry " + id + " could not be read back.");
                    }
                    return entry(rs);
                }
            }
        } catch (SQLException e) {
            throw new LogException("Could not write a log entry: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized void insertEmbedding(long logId, String modelName, float[] embedding) {
        try (PreparedStatement statement = connection().prepareStatement(
                "INSERT INTO log_embeddings (log_id, model_name, embedding) VALUES (?, ?, ?) "
                        + "ON CONFLICT (log_id, model_name) DO UPDATE SET embedding = excluded.embedding")) {
            statement.setLong(1, logId);
            statement.setString(2, modelName);
            statement.setString(3, Vectors.toLiteral(embedding));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new LogException("Could not write the embedding of log entry " + logId + ": " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized List<LogEntry> recent(int limit) {
        try (PreparedStatement statement = connection().prepareStatement(
                "SELECT id, contents, created_at FROM logs ORDER BY id DESC LIMIT ?")) {
            statement.setInt(1, Math.max(1, limit));
            List<LogEntry> entries = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    entries.add(entry(rs));
                }
            }
            return entries;
        } catch (SQLException e) {
            throw new LogException("Could not read the log: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized List<LogMatch> search(String modelName, float[] query, int limit) {
        int size = Math.max(1, limit);
        PriorityQueue<LogMatch> best = new PriorityQueue<>(Comparator.comparingDouble(LogMatch::similarity));
        try (PreparedStatement statement = connection().prepareStatement(
                "SELECT l.id, l.contents, l.created_at, e.embedding FROM log_embeddings e "
                        + "JOIN logs l ON l.id = e.log_id WHERE e.model_name = ?")) {
            statement.setString(1, modelName);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    double similarity = Vectors.cosine(query, Vectors.parse(rs.getString("embedding")));
                    if (best.size() < size) {
                        best.add(new LogMatch(entry(rs), similarity));
                    } else if (similarity > best.peek().similarity()) {
                        best.poll();
                        best.add(new LogMatch(entry(rs), similarity));
                    }
                }
            }
        } catch (SQLException e) {
            throw new LogException("Could not search the log: " + e.getMessage(), e);
        }
        List<LogMatch> matches = new ArrayList<>(best);
        matches.sort(Comparator.comparingDouble(LogMatch::similarity).reversed());
        return matches;
    }

    @Override
    public synchronized long count() {
        try (Statement statement = connection().createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM logs")) {
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new LogException("Could not count the log: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized void close() {
        if (this.connection != null) {
            try {
                this.connection.close();
            } catch (SQLException e) {
                // Closing on shutdown; nothing is left to save.
            }
            this.connection = null;
        }
    }

    /**
     * Gets the open connection.
     *
     * @return The connection.
     * @throws LogException When the store was never initialized or is closed.
     */
    private Connection connection() {
        if (this.connection == null) {
            throw new LogException("The SQLite log is not open.");
        }
        return this.connection;
    }

    /**
     * Reads the entry on the current row.
     *
     * @param rs The result set.
     * @return The entry.
     * @throws SQLException When a column cannot be read.
     */
    private static LogEntry entry(ResultSet rs) throws SQLException {
        return new LogEntry(rs.getLong("id"), rs.getString("contents"), Timestamps.read(rs, "created_at"));
    }
}
