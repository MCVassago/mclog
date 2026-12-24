package io.github.mcvassago.mclog.bukkit;

import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.common.http.JdkHttpTransport;
import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.storage.ILogStore;
import io.github.mcvassago.mclog.bukkit.capture.BatchWriter;
import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureRegistration;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.github.mcvassago.mclog.bukkit.tools.BukkitLogToolPort;
import io.github.mcvassago.mclog.common.MCLogProvider;
import io.github.mcvassago.mclog.common.concurrent.DaemonThreads;
import io.github.mcvassago.mclog.common.embedding.OpenRouterEmbeddingClient;
import io.github.mcvassago.mclog.common.service.LogService;
import io.github.mcvassago.mclog.tools.LogToolPort;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Everything one enable (or reload) of MCLog builds from {@code config.yml},
 * and tears down again on disable.
 *
 * <p>The store comes from {@link LogStores}, the models and key from
 * {@link AgentTargets}, and the listeners and packet handlers from
 * {@link CaptureRegistration}; this class wires them together and owns their
 * lifecycle.</p>
 */
public final class MCLogRuntime implements AutoCloseable {

    /**
     * How long one embedding request may take.
     */
    private static final Duration EMBEDDING_TIMEOUT = Duration.ofSeconds(30);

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
    private final MCLogProvider provider;

    /**
     * What the AI tools and the capture writers use.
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
     * The registered listeners and packet handlers.
     */
    private final CaptureRegistration capture;

    /**
     * Builds and starts a runtime.
     *
     * @param plugin   The plugin.
     * @param scheduler The server's scheduling.
     * @param config   The settings.
     * @throws LogException When the database cannot be opened.
     */
    public MCLogRuntime(JavaPlugin plugin, PlatformScheduler scheduler, LogConfig config) {
        this.config = config;
        this.store = LogStores.open(plugin, config);
        AgentsSettings agents = config.agents();
        Supplier<Optional<AgentService>> service = () -> AgentServices.find(plugin);
        LogService logs = new LogService(this.store,
                new OpenRouterEmbeddingClient(new JdkHttpTransport(EMBEDDING_TIMEOUT, EMBEDDING_TIMEOUT, false),
                        OpenRouterEmbeddingClient.DEFAULT_BASE_URL));
        this.background = Executors.newFixedThreadPool(2 + config.queue().workers(),
                DaemonThreads.named("MCLog-db"));
        this.provider = new MCLogProvider(logs, this.store,
                () -> AgentTargets.embedding(agents, service.get()), this.background);
        this.port = new BukkitLogToolPort(scheduler, this.provider);
        this.writer = new BatchWriter(config, service, this.port, () -> AgentTargets.agent(config, service.get()),
                plugin.getLogger());
        LogConfig.QueueSettings queue = config.queue();
        this.queue = new CaptureQueue(queue.capacity(), queue.batchSize(), queue.flushSeconds(), queue.workers(),
                this.writer::write, plugin.getLogger());
        this.capture = new CaptureRegistration(plugin, scheduler, config, this.queue);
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
     * Gets the API of MCLog on this runtime's database.
     *
     * @return The provider.
     */
    public MCLogProvider provider() {
        return this.provider;
    }

    /**
     * Stops capturing, writes what is waiting within the batch timeout, and
     * closes the database.
     */
    @Override
    public void close() {
        this.capture.close();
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
}
