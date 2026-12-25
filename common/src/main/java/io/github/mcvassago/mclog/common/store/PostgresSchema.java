package io.github.mcvassago.mclog.common.store;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * Creates the PostgreSQL log's tables and the pgvector extension, when they
 * do not exist yet. The schema is the one {@link PostgresLogStore} documents.
 */
final class PostgresSchema {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private PostgresSchema() {
    }

    /**
     * Creates the extension, the tables and the index.
     *
     * @param connection The connection; left open.
     * @param logger     Where a missing right to create the extension is reported.
     * @throws SQLException When a table or the index cannot be created.
     */
    static void create(Connection connection, Logger logger) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            try {
                statement.execute("CREATE EXTENSION IF NOT EXISTS vector");
            } catch (SQLException e) {
                // A user without the right to create extensions can still use
                // one an administrator already created; the table below fails
                // with a clear message when it is truly missing.
                logger.warning("Could not create the pgvector extension (" + e.getMessage()
                        + "); continuing in case it already exists.");
            }
            statement.execute("CREATE TABLE IF NOT EXISTS logs ("
                    + "id BIGSERIAL PRIMARY KEY, "
                    + "contents TEXT NOT NULL, "
                    + "created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            statement.execute("CREATE INDEX IF NOT EXISTS idx_logs_created_at ON logs (created_at)");
            statement.execute("CREATE TABLE IF NOT EXISTS log_embeddings ("
                    + "log_id BIGINT NOT NULL, "
                    + "model_name VARCHAR(255) NOT NULL, "
                    + "embedding VECTOR(" + PostgresLogStore.DIMENSIONS + ") NOT NULL, "
                    + "PRIMARY KEY (log_id, model_name), "
                    + "FOREIGN KEY (log_id) REFERENCES logs (id) ON DELETE CASCADE)");
            statement.execute("CREATE INDEX IF NOT EXISTS idx_log_embeddings_model ON log_embeddings (model_name)");
        }
    }
}
