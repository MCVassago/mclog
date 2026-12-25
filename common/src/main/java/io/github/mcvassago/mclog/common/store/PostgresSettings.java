package io.github.mcvassago.mclog.common.store;

import io.github.mcengine.mclibs.common.MCLibsProvider;

/**
 * Where the PostgreSQL log lives.
 *
 * <p>The password is handed to the driver only and never logged.</p>
 *
 * @param host     The server's host name.
 * @param port     The server's port.
 * @param database The database name.
 * @param username The user.
 * @param password The password.
 * @param ssl      True to refuse a server without a valid certificate; false encrypts when the server can.
 * @param poolSize The most connections kept open.
 */
public record PostgresSettings(String host, int port, String database, String username, String password,
                               boolean ssl, int poolSize) {

    /**
     * Builds the JDBC URL.
     *
     * @return The URL, without credentials.
     */
    public String jdbcUrl() {
        return MCLibsProvider.postgresqlUrl(this.host, this.port, this.database, this.ssl);
    }

    /**
     * Hides the password from a printed record.
     *
     * @return The settings without the password.
     */
    @Override
    public String toString() {
        return "PostgresSettings[" + jdbcUrl() + ", user " + this.username + ", pool " + this.poolSize + "]";
    }
}
