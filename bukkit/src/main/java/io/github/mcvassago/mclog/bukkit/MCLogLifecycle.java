package io.github.mcvassago.mclog.bukkit;

import io.github.mcengine.mclibs.bukkit.agent.AgentCommands;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import io.github.mcvassago.mclog.bukkit.command.MCLogCommand;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.github.mcvassago.mclog.bukkit.tools.CurrentPort;
import io.github.mcvassago.mclog.tools.LogTools;
import io.github.mcvassago.mclog.common.MCLogProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * MCLog's start and stop on SpigotMC, PaperMC and Folia.
 */
final class MCLogLifecycle {

    private final JavaPlugin plugin;

    /**
     * The server's scheduling; null until enabled.
     */
    private PlatformScheduler scheduler;

    /**
     * What the current settings built; null while not running.
     */
    private volatile MCLogRuntime runtime;

    /**
     * The runtime a reload is opening or closing; null otherwise.
     */
    private volatile MCLogRuntime spare;

    private final AtomicBoolean reloading = new AtomicBoolean();

    /**
     * @param plugin The plugin this starts and stops.
     */
    MCLogLifecycle(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Boots the plugin.
     */
    void start() {
        Logger logger = plugin.getLogger();
        PluginSettings.load(plugin, DefaultSettings.YAML);

        this.scheduler = PlatformSchedulers.create(plugin);
        try {
            this.runtime = new MCLogRuntime(plugin, this.scheduler, LogConfig.read(plugin.getConfig()));
            this.runtime.startCapture();
            registerProvider(this.runtime);
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "MCLog could not open its database: " + e.getMessage()
                    + " Fix the settings and run /mclog reload.", e);
        }

        registerCommand();
        registerTools();

        MCLogRuntime current = this.runtime;
        if (current != null) {
            logger.info("MCLog enabled in mode '" + current.config().mode().name().toLowerCase(Locale.ROOT)
                    + "' on " + current.provider().backend() + ".");
        }
    }

    /**
     * Reads the settings again. The new runtime opens beside the old one and
     * takes over in one step, so no event is missed and no server thread waits.
     * When it cannot open, the old one keeps running.
     *
     * @return A future holding whether the new settings are in use.
     */
    CompletableFuture<Boolean> reloadRuntime() {
        CompletableFuture<Boolean> done = new CompletableFuture<>();
        if (!this.reloading.compareAndSet(false, true)) {
            plugin.getLogger().warning("MCLog is still busy with the last reload.");
            done.complete(false);
            return done;
        }
        try {
            PluginSettings.load(plugin, DefaultSettings.YAML);
            LogConfig config = LogConfig.read(plugin.getConfig());
            this.scheduler.runAsync(() -> openNext(config, done));
        } catch (RuntimeException e) {
            reloadFailed(e, done);
        }
        return done;
    }

    private void openNext(LogConfig config, CompletableFuture<Boolean> done) {
        try {
            MCLogRuntime next = new MCLogRuntime(plugin, this.scheduler, config);
            this.spare = next;
            this.scheduler.runGlobal(() -> takeOver(next, done));
        } catch (RuntimeException e) {
            closeSpare();
            reloadFailed(e, done);
        }
    }

    private void takeOver(MCLogRuntime next, CompletableFuture<Boolean> done) {
        MCLogRuntime old = this.runtime;
        if (old != null) {
            old.stopCapture();
        }
        next.startCapture();
        this.runtime = next;
        this.spare = old;
        plugin.getServer().getServicesManager().unregisterAll(plugin);
        registerProvider(next);
        done.complete(true);
        this.scheduler.runAsync(() -> {
            closeSpare();
            this.reloading.set(false);
        });
    }

    private void reloadFailed(RuntimeException e, CompletableFuture<Boolean> done) {
        this.reloading.set(false);
        plugin.getLogger().log(Level.SEVERE, "MCLog could not use the new settings: " + e.getMessage(), e);
        done.complete(false);
    }

    private void closeSpare() {
        MCLogRuntime other = this.spare;
        if (other != null) {
            other.close();
            this.spare = null;
        }
    }

    /**
     * Registers the API other plugins load.
     *
     * @param current The runtime whose database is open.
     */
    private void registerProvider(MCLogRuntime current) {
        plugin.getServer().getServicesManager().register(MCLogProvider.class, current.provider(), plugin,
                ServicePriority.Normal);
    }

    /**
     * Offers the tools to every agent. Done once: the port forwards to
     * whichever runtime is running, so a reload never leaves MCAgents with
     * tools on a closed database.
     */
    private void registerTools() {
        AgentServices.find(plugin).ifPresent(service ->
                service.registerCategory(LogTools.CATEGORY_ID, LogTools.CATEGORY_DESCRIPTION));
        AgentServices.register(plugin, LogTools.registered(new CurrentPort(() -> {
            MCLogRuntime current = this.runtime;
            return (current == null) ? null : current.port();
        })));
    }

    /**
     * Wires {@code /mclog}.
     */
    private void registerCommand() {
        PluginCommand registered = plugin.getCommand("mclog");
        if (registered == null) {
            plugin.getLogger().severe("plugin.yml declares no 'mclog' command; the command is unavailable.");
            return;
        }
        MCLogCommand command = new MCLogCommand(plugin, this.scheduler, () -> this.runtime, this::reloadRuntime);
        registered.setExecutor(command);
        registered.setTabCompleter(command);
        PluginVersions.enable(plugin, "mclog", Permissions.VERSION);
        AgentCommands.enable(plugin, "mclog", "mcvassago.mclog");
        PluginLogs.enable(plugin, "mclog", "mcvassago.mclog");
    }

    /**
     * Shuts the plugin down: stops capturing, writes what is waiting within a
     * bounded time, and closes the database.
     */
    void stop() {
        MCLogRuntime current = this.runtime;
        this.runtime = null;
        plugin.getServer().getServicesManager().unregisterAll(plugin);
        if (current != null) {
            current.stopCapture();
            current.close();
        }
        // A reload that is still opening or closing one.
        closeSpare();
        plugin.getLogger().info("MCLog has been disabled.");
    }
}
