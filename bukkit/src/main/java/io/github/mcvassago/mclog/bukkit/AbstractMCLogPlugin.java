package io.github.mcvassago.mclog.bukkit;

import io.github.mcvassago.mclog.bukkit.bridge.MCAgentsBridge;
import io.github.mcvassago.mclog.bukkit.command.MCLogCommand;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.github.mcvassago.mclog.bukkit.platform.PlatformSupport;
import io.github.mcvassago.mclog.bukkit.tools.CurrentPort;
import io.github.mcvassago.mclog.tools.LogTools;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared bootstrap for every platform entry point.
 *
 * <p>The lifecycle is identical on SpigotMC, PaperMC and Folia; what differs is
 * gathered behind {@link PlatformSupport}, so a subclass supplies one object and
 * inherits everything else.</p>
 */
public abstract class AbstractMCLogPlugin extends JavaPlugin {

    /**
     * The platform's scheduling support; null until enabled.
     */
    private PlatformSupport platformSupport;

    /**
     * The binding to MCAgents; null until enabled.
     */
    private MCAgentsBridge bridge;

    /**
     * What the current settings built; null while not running.
     */
    private volatile MCLogRuntime runtime;

    /**
     * Constructs the shared bootstrap; Bukkit constructs the plugin itself.
     */
    protected AbstractMCLogPlugin() {
    }

    /**
     * Supplies the support object for the platform this plugin runs on.
     *
     * @return The platform's support object.
     */
    protected abstract PlatformSupport createPlatformSupport();

    /**
     * Boots the plugin.
     */
    @Override
    public void onEnable() {
        Logger logger = getLogger();
        saveDefaultConfig();
        if (!getConfig().getBoolean("enable", false)) {
            logger.warning("Plugin is set to 'enable: false' in config.yml. Shutting down MCLog...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.platformSupport = createPlatformSupport();
        this.bridge = new MCAgentsBridge(logger);
        this.bridge.bind();
        try {
            this.runtime = new MCLogRuntime(this, this.platformSupport, this.bridge, LogConfig.read(getConfig()));
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "MCLog could not open its database; fix config.yml and run /mclog reload.", e);
        }

        registerCommand();
        // Registered once: the port forwards to whichever runtime is running,
        // so a reload never leaves MCAgents with tools on a closed database.
        this.bridge.register(LogTools.registered(new CurrentPort(() -> {
            MCLogRuntime current = this.runtime;
            return (current == null) ? null : current.port();
        })));

        MCLogRuntime current = this.runtime;
        if (current != null) {
            logger.info("MCLog enabled in mode '" + current.config().mode().name().toLowerCase(Locale.ROOT)
                    + "' on " + current.store().backend() + ".");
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
            reloadConfig();
            LogConfig config = LogConfig.read(getConfig());
            MCLogRuntime old = this.runtime;
            this.runtime = null;
            if (old != null) {
                old.close();
            }
            if (!this.bridge.isAvailable()) {
                this.bridge.bind();
            }
            this.runtime = new MCLogRuntime(this, this.platformSupport, this.bridge, config);
            return true;
        } catch (RuntimeException e) {
            getLogger().log(Level.SEVERE, "Could not reload config.yml.", e);
            return false;
        }
    }

    /**
     * Wires {@code /mclog}.
     */
    private void registerCommand() {
        PluginCommand registered = getCommand("mclog");
        if (registered == null) {
            getLogger().severe("plugin.yml declares no 'mclog' command; the command is unavailable.");
            return;
        }
        MCLogCommand command = new MCLogCommand(this, this.platformSupport, () -> this.runtime, this::reloadRuntime);
        registered.setExecutor(command);
        registered.setTabCompleter(command);
    }

    /**
     * Shuts the plugin down: stops capturing, writes what is waiting within a
     * bounded time, and closes the database.
     */
    @Override
    public void onDisable() {
        MCLogRuntime current = this.runtime;
        this.runtime = null;
        if (current != null) {
            current.close();
        }
        getLogger().info("MCLog has been disabled.");
    }
}
