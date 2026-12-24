package io.github.mcvassago.mclog.bukkit;

import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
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
        plugin.saveDefaultConfig();
        if (!plugin.getConfig().getBoolean("enable", false)) {
            logger.warning("Plugin is set to 'enable: false' in config.yml. Shutting down MCLog...");
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            return;
        }

        this.scheduler = PlatformSchedulers.create(plugin);
        try {
            this.runtime = new MCLogRuntime(plugin, this.scheduler, LogConfig.read(plugin.getConfig()));
            registerProvider(this.runtime);
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "MCLog could not open its database; fix config.yml and run /mclog reload.", e);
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
     * Rereads {@code config.yml} and rebuilds the runtime. The old runtime
     * writes what it holds and closes first.
     *
     * @return True when the new settings are in use.
     */
    public synchronized boolean reloadRuntime() {
        try {
            plugin.reloadConfig();
            LogConfig config = LogConfig.read(plugin.getConfig());
            MCLogRuntime old = this.runtime;
            this.runtime = null;
            plugin.getServer().getServicesManager().unregisterAll(plugin);
            if (old != null) {
                old.close();
            }
            this.runtime = new MCLogRuntime(plugin, this.scheduler, config);
            registerProvider(this.runtime);
            return true;
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not reload config.yml.", e);
            return false;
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
            current.close();
        }
        plugin.getLogger().info("MCLog has been disabled.");
    }
}
