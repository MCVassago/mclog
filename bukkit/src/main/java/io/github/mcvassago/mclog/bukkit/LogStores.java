package io.github.mcvassago.mclog.bukkit;

import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.storage.ILogStore;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.github.mcvassago.mclog.common.central.CentralLogStore;
import io.github.mcvassago.mclog.common.store.PostgresLogStore;
import io.github.mcvassago.mclog.common.store.SqliteLogStore;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Opens the log store {@code database.type} selects.
 */
final class LogStores {

    /**
     * Prevents instantiation: this class is a holder of static factories.
     */
    private LogStores() {
    }

    /**
     * Builds the selected store and initializes it, closing it again when
     * that fails.
     *
     * @param plugin The plugin, for its data folder and logger.
     * @param config The settings.
     * @return The open store.
     * @throws LogException When the database cannot be opened.
     */
    static ILogStore open(JavaPlugin plugin, LogConfig config) {
        ILogStore store = switch (config.databaseType()) {
            case "postgresql" -> new PostgresLogStore(config.postgres(), plugin.getLogger());
            case "central" -> new CentralLogStore(config.central().url(), config.central().token(),
                    config.central().timeoutSeconds());
            default -> new SqliteLogStore(plugin.getDataFolder().toPath().resolve(config.sqliteFile()));
        };
        try {
            store.initialize();
        } catch (RuntimeException e) {
            store.close();
            throw e;
        }
        return store;
    }
}
