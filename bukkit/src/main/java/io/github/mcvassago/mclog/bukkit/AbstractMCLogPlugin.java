package io.github.mcvassago.mclog.bukkit;

import io.github.mcvassago.mclog.bukkit.platform.PlatformSupport;
import org.bukkit.plugin.java.JavaPlugin;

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
        this.platformSupport = createPlatformSupport();
        getLogger().info("MCLog enabled.");
    }

    /**
     * Shuts the plugin down.
     */
    @Override
    public void onDisable() {
        getLogger().info("MCLog has been disabled.");
    }
}
