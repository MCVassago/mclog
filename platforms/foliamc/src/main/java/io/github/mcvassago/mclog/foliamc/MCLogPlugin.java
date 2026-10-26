package io.github.mcvassago.mclog.foliamc;

import io.github.mcvassago.mclog.bukkit.AbstractMCLogPlugin;
import io.github.mcvassago.mclog.bukkit.platform.PlatformSupport;

/**
 * FoliaMC entry point.
 *
 * <p>Installs FoliaMC support and inherits the whole lifecycle from
 * {@link AbstractMCLogPlugin}.</p>
 */
public class MCLogPlugin extends AbstractMCLogPlugin {

    /** {@inheritDoc} */
    @Override
    protected PlatformSupport createPlatformSupport() {
        return new FoliaPlatformSupport();
    }
}
