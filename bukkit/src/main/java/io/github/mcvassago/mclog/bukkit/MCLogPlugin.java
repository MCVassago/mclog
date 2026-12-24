package io.github.mcvassago.mclog.bukkit;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * The class the server loads. It only hands the server's calls to {@link MCLogLifecycle};
 * the API of the plugin is {@code MCLogProvider}.
 */
public final class MCLogPlugin extends JavaPlugin {

    private MCLogLifecycle lifecycle;

    @Override
    public void onEnable() {
        lifecycle = new MCLogLifecycle(this);
        lifecycle.start();
    }

    @Override
    public void onDisable() {
        lifecycle.stop();
    }
}
