package io.github.mcvassago.mclog.papermc;

import io.github.mcvassago.mclog.bukkit.AbstractMCLogPlugin;
import io.github.mcvassago.mclog.bukkit.platform.PlatformSupport;

/**
 * PaperMC entry point.
 *
 * <p>Installs PaperMC support and inherits the whole lifecycle from
 * {@link AbstractMCLogPlugin}.</p>
 */
public class MCLogPlugin extends AbstractMCLogPlugin {

    /** {@inheritDoc} */
    @Override
    protected PlatformSupport createPlatformSupport() {
        return new PaperPlatformSupport();
    }
}
