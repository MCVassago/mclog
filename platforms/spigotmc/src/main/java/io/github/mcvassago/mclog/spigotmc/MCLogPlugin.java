package io.github.mcvassago.mclog.spigotmc;

import io.github.mcvassago.mclog.bukkit.AbstractMCLogPlugin;
import io.github.mcvassago.mclog.bukkit.platform.PlatformSupport;

/**
 * SpigotMC entry point.
 *
 * <p>Installs SpigotMC support and inherits the whole lifecycle from
 * {@link AbstractMCLogPlugin}.</p>
 */
public class MCLogPlugin extends AbstractMCLogPlugin {

    /** {@inheritDoc} */
    @Override
    protected PlatformSupport createPlatformSupport() {
        return new SpigotPlatformSupport();
    }
}
