package io.github.mcvassago.mclog.common.store;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.api.storage.ILogStore;
import io.github.mcvassago.mclog.common.vector.Vectors;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * The log in PostgreSQL with the pgvector extension — the reference schema:
 *
 * <pre>
 * CREATE TABLE logs (
 *     id BIGSERIAL PRIMARY KEY,
 *     contents TEXT NOT NULL,
 *     created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
 * );
 *
 * CREATE TABLE log_embeddings (
 *     log_id BIGINT NOT NULL,
 *     model_name VARCHAR(255) NOT NULL,
 *     embedding VECTOR(1536) NOT NULL,
 *     PRIMARY KEY (log_id, model_name),
 *     FOREIGN KEY (log_id) REFERENCES logs (id) ON DELETE CASCADE
 * );
 *
 * CREATE INDEX idx_log_embeddings_model ON log_embeddings (model_name);
 * </pre>
 *
 * <p>A search orders by pgvector's cosine distance, {@code <=>}, in the
 * database. Connections come from a HikariCP pool; HikariCP and the driver are
 * downloaded by the server through plugin.yml's {@code libraries}.</p>
 */
public final class PostgresLogStore implements ILogStore {

    /**
     * The size of {@code log_embeddings.embedding}.
     */
    public static final int DIMENSIONS = 1536;

    /**
     * Where the database is.
     */
    private final PostgresSettings settings;

    /**
     * Where a missing pgvector extension is reported.
     */
    private final Logger logger;

    /**
     * The pool; null until {@link #initialize()}.
     */
    private volatile HikariDataSource pool;

    /**
     * Builds a store; nothing connects until {@link #initialize()}.
     *
     * @param settings Where the database is.
     * @param logger   Where setup problems are reported.
     */
    public PostgresLogStore(PostgresSettings settings, Logger logger) {
        this.settings = settings;
        this.logger = logger;
    }

    @Override
    public String backend() {
        return "postgresql";
    }

    @Override
    public int dimensions() {
        return DIMENSIONS;
    }

    @Override
    public void initialize() {
        try {
            HikariConfig config = new HikariConfig();
            config.setPoolName("MCLog");
            config.setDriverClassName("org.postgresql.Driver");
            config.setJdbcUrl(this.settings.jdbcUrl());
            config.setUsername(this.settings.username());
            config.setPassword(this.settings.password());
            config.setMaximumPoolSize(Math.max(1, this.settings.poolSize()));
            this.pool = new HikariDataSource(config);
        } catch (RuntimeException e) {
            throw new LogException("Could not connect to the PostgreSQL log at " + this.settings.jdbcUrl() + ": "
                    + e.getMessage(), e);
        }
        try (Connection connection = this.pool.getConnection(); Statement statement = connection.createStatement()) {
            try {
                statement.execute("CREATE EXTENSION IF NOT EXISTS vector");
            } catch (SQLException e) {
                // A user without the right to create extensions can still use
                // one an administrator already created; the table below fails
                // with a clear message when it is truly missing.
                this.logger.warning("Could not create the pgvector extension (" + e.getMessage()
                        + "); continuing in case it already exists.");
            }
            statement.execute("CREATE TABLE IF NOT EXISTS logs ("
                    + "id BIGSERIAL PRIMARY KEY, "
                    + "contents TEXT NOT NULL, "
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            statement.execute("CREATE TABLE IF NOT EXISTS log_embeddings ("
                    + "log_id BIGINT NOT NULL, "
                    + "model_name VARCHAR(255) NOT NULL, "
                    + "embedding VECTOR(" + DIMENSIONS + ") NOT NULL, "
                    + "PRIMARY KEY (log_id, model_name), "
                    + "FOREIGN KEY (log_id) REFERENCES logs (id) ON DELETE CASCADE)");
            statement.execute("CREATE INDEX IF NOT EXISTS idx_log_embeddings_model ON log_embeddings (model_name)");
        } catch (SQLException e) {
            close();
            throw new LogException("Could not create the PostgreSQL log tables (is pgvector installed?): "
                    + e.getMessage(), e);
        }
    }

    @Override
    public LogEntry insert(String contents) {
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO logs (contents) VALUES (?) RETURNING id, contents, created_at")) {
            statement.setString(1, contents);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new LogException("PostgreSQL returned no row for the new log entry.");
                }
                return entry(rs);
            }
        } catch (SQLException e) {
            throw new LogException("Could not write a log entry: " + e.getMessage(), e);
        }
    }

    @Override
    public void insertEmbedding(long logId, String modelName, float[] embedding) {
        if (embedding.length != DIMENSIONS) {
            throw new LogException("The embedding of log entry " + logId + " has " + embedding.length
                    + " dimensions; log_embeddings stores " + DIMENSIONS + ". Use a " + DIMENSIONS
                    + "-dimension model such as openai/text-embedding-3-small.");
        }
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO log_embeddings (log_id, model_name, embedding) VALUES (?, ?, ?::vector) "
                             + "ON CONFLICT (log_id, model_name) DO UPDATE SET embedding = EXCLUDED.embedding")) {
            statement.setLong(1, logId);
            statement.setString(2, modelName);
            statement.setString(3, Vectors.toLiteral(embedding));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new LogException("Could not write the embedding of log entry " + logId + ": " + e.getMessage(), e);
        }
    }

    @Override
    public List<LogEntry> recent(int limit) {
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(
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
    public List<LogMatch> search(String modelName, float[] query, int limit) {
        if (query.length != DIMENSIONS) {
            throw new LogException("The query embedding has " + query.length + " dimensions; log_embeddings stores "
                    + DIMENSIONS + ".");
        }
        String vector = Vectors.toLiteral(query);
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT l.id, l.contents, l.created_at, 1 - (e.embedding <=> ?::vector) AS similarity "
                             + "FROM log_embeddings e JOIN logs l ON l.id = e.log_id "
                             + "WHERE e.model_name = ? ORDER BY e.embedding <=> ?::vector LIMIT ?")) {
            statement.setString(1, vector);
            statement.setString(2, modelName);
            statement.setString(3, vector);
            statement.setInt(4, Math.max(1, limit));
            List<LogMatch> matches = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    matches.add(new LogMatch(entry(rs), rs.getDouble("similarity")));
                }
            }
            return matches;
        } catch (SQLException e) {
            throw new LogException("Could not search the log: " + e.getMessage(), e);
        }
    }

    @Override
    public long count() {
        try (Connection connection = connection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM logs")) {
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new LogException("Could not count the log: " + e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        HikariDataSource current = this.pool;
        this.pool = null;
        if (current != null) {
            current.close();
        }
    }

    /**
     * Borrows a pooled connection.
     *
     * @return The connection, to be closed by the caller.
     * @throws SQLException When none can be had.
     */
    private Connection connection() throws SQLException {
        HikariDataSource current = this.pool;
        if (current == null) {
            throw new SQLException("The PostgreSQL log is not open.");
        }
        return current.getConnection();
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
