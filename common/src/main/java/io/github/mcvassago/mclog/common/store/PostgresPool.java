package io.github.mcvassago.mclog.common.store;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcvassago.mclog.api.LogException;

/**
 * Opens the HikariCP pool the PostgreSQL log borrows connections from.
 * HikariCP and the driver are downloaded by the server through plugin.yml's
 * {@code libraries}.
 */
final class PostgresPool {

    /**
     * Prevents instantiation: this class is a holder of static factories.
     */
    private PostgresPool() {
    }

    /**
     * Opens a pool.
     *
     * @param settings Where the database is.
     * @return The pool.
     * @throws LogException When it cannot be opened.
     */
    static HikariDataSource open(PostgresSettings settings) {
        try {
            HikariConfig config = new HikariConfig();
            config.setPoolName("MCLog");
            config.setDriverClassName("org.postgresql.Driver");
            config.setJdbcUrl(settings.jdbcUrl());
            config.setUsername(settings.username());
            config.setPassword(settings.password());
            config.setMaximumPoolSize(Math.max(1, settings.poolSize()));
            return new HikariDataSource(config);
        } catch (RuntimeException e) {
            throw new LogException("Could not connect to the PostgreSQL log at " + settings.jdbcUrl() + ": "
                    + e.getMessage(), e);
        }
    }
}
