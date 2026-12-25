package io.github.mcvassago.mclog.bukkit.config;

import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.bukkit.agent.AgentsConfig;
import io.github.mcvassago.mclog.common.store.PostgresSettings;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * {@code config.yml}, read once per enable or reload into plain values.
 *
 * @param mode           How the agent treats captures.
 * @param agents         The {@code agents} block.
 * @param databaseType   {@code sqlite}, {@code postgresql} or {@code central}.
 * @param retentionDays  How many days an entry is kept; 0 keeps everything.
 * @param sqliteFile     The SQLite file, relative to the plugin folder.
 * @param postgres       The PostgreSQL connection.
 * @param central        The central server, used when {@code databaseType} is {@code central}.
 * @param queue          The capture queue and its workers.
 * @param events         True to capture Bukkit events.
 * @param redactCommands Commands whose arguments are never logged, lower-cased.
 * @param packets        True to capture packets.
 * @param incoming       The client-to-server packet filter.
 * @param outgoing       The server-to-client packet filter.
 */
public record LogConfig(Mode mode, AgentsSettings agents, String databaseType, int retentionDays, String sqliteFile,
                        PostgresSettings postgres, CentralSettings central, QueueSettings queue, boolean events, Set<String> redactCommands,
                        boolean packets, PacketFilter incoming, PacketFilter outgoing) {

    /**
     * How the agent treats captures.
     */
    public enum Mode {
        /** The agent writes every capture up; nothing is left out. */
        ALL,
        /** The agent writes only the captures it judges important. */
        FILTER;

        /**
         * Reads a mode, defaulting to {@link #ALL}.
         *
         * @param value The configured text.
         * @return The mode.
         */
        static Mode parse(String value) {
            return "filter".equalsIgnoreCase((value == null) ? "" : value.strip()) ? FILTER : ALL;
        }
    }

    /**
     * The top-level {@code central_server} block, the same in every plugin on the network.
     *
     * @param url            The central server's base URL.
     * @param token          The issued key of this game server, or the master key.
     * @param timeoutSeconds How long one request may take.
     */
    public record CentralSettings(String url, String token, int timeoutSeconds) {
    }

    /**
     * The capture queue and its workers.
     *
     * @param capacity       The most captures waiting.
     * @param batchSize      Captures per agent prompt.
     * @param flushSeconds   The longest a capture waits for its batch.
     * @param workers        Batches written at the same time.
     * @param timeoutSeconds The longest one batch may take.
     * @param maxAgentBatchesPerHour The most batches the agent is asked to write in one hour.
     */
    public record QueueSettings(int capacity, int batchSize, int flushSeconds, int workers, int timeoutSeconds,
                                int maxAgentBatchesPerHour) {
    }

    /**
     * Reads the file.
     *
     * @param config The root of {@code config.yml}.
     * @return The settings, with every value clamped to a usable range.
     */
    public static LogConfig read(ConfigurationSection config) {
        PostgresSettings postgres = new PostgresSettings(
                config.getString("database.postgresql.host", "localhost"),
                config.getInt("database.postgresql.port", 5432),
                config.getString("database.postgresql.database", "mclog"),
                config.getString("database.postgresql.username", "mclog"),
                config.getString("database.postgresql.password", ""),
                config.getBoolean("database.postgresql.ssl", false),
                clamp(config.getInt("database.postgresql.pool_size", 4), 1, 32));
        CentralSettings central = new CentralSettings(
                config.getString("central_server.url", ""),
                config.getString("central_server.token", ""),
                clamp(config.getInt("central_server.timeout_seconds", 120), 1, 3600));
        QueueSettings queue = new QueueSettings(
                clamp(config.getInt("queue.capacity", 10000), 100, 1_000_000),
                clamp(config.getInt("queue.batch_size", 25), 1, 100),
                clamp(config.getInt("queue.flush_seconds", 10), 1, 3600),
                clamp(config.getInt("queue.workers", 2), 1, 16),
                clamp(config.getInt("queue.timeout_seconds", 120), 10, 3600),
                clamp(config.getInt("queue.max_agent_batches_per_hour", 120), 0, 100_000));
        Set<String> redact = config.getStringList("capture.redact_commands").stream()
                .map(command -> command.strip().toLowerCase(Locale.ROOT).replaceFirst("^/", ""))
                .filter(command -> !command.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        return new LogConfig(
                Mode.parse(config.getString("mode", "all")),
                AgentsConfig.read(config),
                config.getString("database.type", "sqlite").strip().toLowerCase(Locale.ROOT),
                clamp(config.getInt("database.retention_days", 30), 0, 36_500),
                config.getString("database.sqlite.file", "mclog.db"),
                postgres,
                central,
                queue,
                config.getBoolean("capture.events", true),
                redact,
                config.getBoolean("capture.packets.enabled", true),
                new PacketFilter(config.getStringList("capture.packets.incoming.include"),
                        config.getStringList("capture.packets.incoming.exclude")),
                new PacketFilter(config.getStringList("capture.packets.outgoing.include"),
                        config.getStringList("capture.packets.outgoing.exclude")));
    }

    /**
     * Keeps a number in a range.
     *
     * @param value The number.
     * @param min   The smallest allowed.
     * @param max   The largest allowed.
     * @return The number, clamped.
     */
    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    /**
     * Which packets one direction captures, by name.
     *
     * @param include Name parts that select a packet; empty selects all.
     * @param exclude Name parts that drop a packet, winning over {@code include}.
     */
    public record PacketFilter(List<String> include, List<String> exclude) {

        /**
         * Lower-cases the parts and drops blanks.
         */
        public PacketFilter {
            include = normalize(include);
            exclude = normalize(exclude);
        }

        /**
         * Reports whether a packet is captured.
         *
         * @param packetName The packet class's simple name.
         * @return True when it matches {@code include} and not {@code exclude}.
         */
        public boolean matches(String packetName) {
            String name = packetName.toLowerCase(Locale.ROOT);
            if (this.exclude.stream().anyMatch(name::contains)) {
                return false;
            }
            return this.include.isEmpty() || this.include.stream().anyMatch(name::contains);
        }

        /**
         * Lower-cases the parts and drops blanks.
         *
         * @param parts The configured parts; may be null.
         * @return The parts.
         */
        private static List<String> normalize(List<String> parts) {
            return (parts == null) ? List.of() : parts.stream().filter(p -> p != null && !p.isBlank())
                    .map(p -> p.strip().toLowerCase(Locale.ROOT)).toList();
        }
    }
}
