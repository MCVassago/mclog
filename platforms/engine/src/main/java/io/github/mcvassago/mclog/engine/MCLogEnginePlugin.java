package io.github.mcvassago.mclog.engine;

import io.github.mcvassago.mclog.bukkit.AbstractMCLogPlugin;
import io.github.mcvassago.mclog.bukkit.platform.BukkitPlatformSupport;
import io.github.mcvassago.mclog.bukkit.platform.PlatformSupport;

/**
 * The entry point on SpigotMC, PaperMC and Folia.
 *
 * <p>Detects Folia when the plugin enables and installs its region-aware
 * support; every other server gets the Bukkit scheduler. Everything else is
 * inherited from {@link AbstractMCLogPlugin}.</p>
 */
public class MCLogEnginePlugin extends AbstractMCLogPlugin {

    /** {@inheritDoc} */
    @Override
    protected PlatformSupport createPlatformSupport() {
        return isFolia() ? new FoliaPlatformSupport() : new BukkitPlatformSupport();
    }

    /** The regionised server class exists only on Folia and its forks. */
    private static boolean isFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
