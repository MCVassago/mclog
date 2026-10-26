package io.github.mcvassago.mclog.bukkit;

import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.ModelNames;
import io.github.mcvassago.mclog.api.storage.ILogStore;
import io.github.mcvassago.mclog.bukkit.bridge.MCAgentsBridge;
import io.github.mcvassago.mclog.bukkit.capture.BatchWriter;
import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import io.github.mcvassago.mclog.bukkit.capture.PacketCapture;
import io.github.mcvassago.mclog.bukkit.capture.event.EventListeners;
import io.github.mcvassago.mclog.bukkit.config.AgentsSettings;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.github.mcvassago.mclog.bukkit.config.MCAgentsGlobal;
import io.github.mcvassago.mclog.bukkit.platform.PlatformSupport;
import io.github.mcvassago.mclog.bukkit.tools.BukkitLogToolPort;
import io.github.mcvassago.mclog.common.embedding.JdkHttpPoster;
import io.github.mcvassago.mclog.common.embedding.OpenRouterEmbeddingClient;
import io.github.mcvassago.mclog.common.service.EmbeddingTarget;
import io.github.mcvassago.mclog.common.service.LogService;
import io.github.mcvassago.mclog.common.store.PostgresLogStore;
import io.github.mcvassago.mclog.common.store.SqliteLogStore;
import io.github.mcvassago.mclog.tools.LogToolPort;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Everything one enable (or reload) of MCLog builds from {@code config.yml},
 * and tears down again on disable.
 */
public final class MCLogRuntime implements AutoCloseable {

    /**
     * The placeholder MCAgents ships for "no key".
     */
    static final String TOKEN_PLACEHOLDER = "openrouter_api_key";

    /**
     * A chat model id that cannot embed, replaced by the default embedding model.
     */
    static final String FREE_ROUTER = "openrouter/free";

    /**
     * The settings.
     */
    private final LogConfig config;

    /**
     * The database.
     */
    private final ILogStore store;

    /**
     * The tools' view of the server.
     */
    private final LogToolPort port;

    /**
     * Runs database and embedding work for tools and commands.
     */
    private final ExecutorService background;

    /**
     * The capture queue and its workers.
     */
    private final CaptureQueue queue;

    /**
     * The agent writer.
     */
    private final BatchWriter writer;

    /**
     * The packet capture; null when packets are off.
     */
    private final PacketCapture packets;

    /**
     * The listeners this runtime registered.
     */
    private final List<Listener> listeners = new ArrayList<>();

    /**
     * Builds and starts a runtime.
     *
     * @param plugin   The plugin.
     * @param platform The platform's scheduling.
     * @param bridge   The bound MCAgents bridge.
     * @param config   The settings.
     * @throws LogException When the database cannot be opened.
     */
    public MCLogRuntime(JavaPlugin plugin, PlatformSupport platform, MCAgentsBridge bridge, LogConfig config) {
        this.config = config;
        this.store = "postgresql".equals(config.databaseType())
                ? new PostgresLogStore(config.postgres(), plugin.getLogger())
                : new SqliteLogStore(plugin.getDataFolder().toPath().resolve(config.sqliteFile()));
        try {
            this.store.initialize();
        } catch (RuntimeException e) {
            this.store.close();
            throw e;
        }
        AgentsSettings agents = config.agents();
        MCAgentsGlobal global = new MCAgentsGlobal();
        LogService logs = new LogService(this.store,
                new OpenRouterEmbeddingClient(new JdkHttpPoster(Duration.ofSeconds(30)),
                        OpenRouterEmbeddingClient.DEFAULT_BASE_URL));
        this.background = Executors.newFixedThreadPool(2, daemon("MCLog-db"));
        this.port = new BukkitLogToolPort(plugin, platform, logs, () -> embeddingTarget(agents, global),
                this.background);
        this.writer = new BatchWriter(config, bridge, this.port, () -> agentTarget(config, global),
                plugin.getLogger());
        LogConfig.QueueSettings queue = config.queue();
        this.queue = new CaptureQueue(queue.capacity(), queue.batchSize(), queue.flushSeconds(), queue.workers(),
                this.writer::write, plugin.getLogger());

        if (config.events()) {
            for (Listener listener : EventListeners.create(this.queue, config.redactCommands())) {
                listen(plugin, listener);
            }
        }
        if (config.packets()) {
            this.packets = new PacketCapture(this.queue, config.incoming(), config.outgoing(),
                    command -> CaptureUtils.redact(command, config.redactCommands()), plugin.getLogger());
            listen(plugin, new PacketLifecycle(this.packets));
            for (Player player : Bukkit.getOnlinePlayers()) {
                platform.createSenderExecutor(plugin, player).execute(() -> this.packets.inject(player));
            }
        } else {
            this.packets = null;
        }
    }

    /**
     * Resolves the embedding model and key.
     *
     * @param agents The {@code agents} block.
     * @param global MCAgents' own settings.
     * @return The target; the default embedding model when none usable is set.
     */
    static EmbeddingTarget embeddingTarget(AgentsSettings agents, AgentsSettings.Global global) {
        String model = agents.resolveModel(AgentsSettings.Modality.EMBEDDINGS, global);
        if (model.isBlank() || FREE_ROUTER.equals(model)) {
            model = ModelNames.DEFAULT_EMBEDDING_MODEL;
        }
        return new EmbeddingTarget(model, token(agents, global));
    }

    /**
     * Resolves the agent's model and key: {@code text} in mode {@code all},
     * {@code decisions} (or {@code text} when it is unset) in mode {@code filter}.
     *
     * @param config The settings.
     * @param global MCAgents' own settings.
     * @return The target.
     */
    static BatchWriter.AgentTarget agentTarget(LogConfig config, AgentsSettings.Global global) {
        AgentsSettings agents = config.agents();
        String model = "";
        if (config.mode() == LogConfig.Mode.FILTER) {
            model = agents.resolveModel(AgentsSettings.Modality.DECISIONS, global);
        }
        if (model.isBlank()) {
            model = agents.resolveModel(AgentsSettings.Modality.TEXT, global);
        }
        return new BatchWriter.AgentTarget(model, token(agents, global));
    }

    /**
     * Resolves the key, treating MCAgents' placeholder as no key.
     *
     * @param agents The {@code agents} block.
     * @param global MCAgents' own settings.
     * @return The key, or blank.
     */
    private static String token(AgentsSettings agents, AgentsSettings.Global global) {
        String token = agents.resolveToken(global);
        return TOKEN_PLACEHOLDER.equalsIgnoreCase(token) ? "" : token;
    }

    /**
     * Registers a listener and remembers it for {@link #close()}.
     *
     * @param plugin   The plugin.
     * @param listener The listener.
     */
    private void listen(JavaPlugin plugin, Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        this.listeners.add(listener);
    }

    /**
     * Gets the settings.
     *
     * @return The settings.
     */
    public LogConfig config() {
        return this.config;
    }

    /**
     * Gets the tools' view of the server.
     *
     * @return The port.
     */
    public LogToolPort port() {
        return this.port;
    }

    /**
     * Gets the capture queue.
     *
     * @return The queue.
     */
    public CaptureQueue queue() {
        return this.queue;
    }

    /**
     * Gets the agent writer.
     *
     * @return The writer.
     */
    public BatchWriter writer() {
        return this.writer;
    }

    /**
     * Gets the database.
     *
     * @return The store.
     */
    public ILogStore store() {
        return this.store;
    }

    /**
     * Stops capturing, writes what is waiting within the batch timeout, and
     * closes the database.
     */
    @Override
    public void close() {
        for (Listener listener : this.listeners) {
            HandlerList.unregisterAll(listener);
        }
        if (this.packets != null) {
            this.packets.close();
        }
        // Bounded so a slow agent cannot hold a server shutdown for minutes.
        this.queue.close(Math.min(this.config.queue().timeoutSeconds(), 15));
        this.background.shutdown();
        try {
            this.background.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        this.store.close();
    }

    /**
     * Daemon threads with a name.
     *
     * @param prefix The name prefix.
     * @return The factory.
     */
    private static ThreadFactory daemon(String prefix) {
        AtomicInteger count = new AtomicInteger();
        return runnable -> {
            Thread thread = new Thread(runnable, prefix + "-" + count.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }

    /**
     * Adds and removes each player's packet handler as they join and leave.
     *
     * @param packets The packet capture.
     */
    private record PacketLifecycle(PacketCapture packets) implements Listener {

        /**
         * Injects a joining player.
         *
         * @param event The event.
         */
        @EventHandler(priority = EventPriority.LOWEST)
        public void onJoin(PlayerJoinEvent event) {
            this.packets.inject(event.getPlayer());
        }

        /**
         * Forgets a leaving player.
         *
         * @param event The event.
         */
        @EventHandler(priority = EventPriority.MONITOR)
        public void onQuit(PlayerQuitEvent event) {
            this.packets.eject(event.getPlayer().getUniqueId());
        }
    }
}
