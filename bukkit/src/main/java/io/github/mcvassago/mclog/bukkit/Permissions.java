package io.github.mcvassago.mclog.bukkit;

import io.github.mcvassago.mclog.tools.LogTools;

/**
 * The permission nodes, as declared in {@code plugin.yml}.
 */
public final class Permissions {

    /**
     * {@code /mclog help}.
     */
    public static final String HELP = "mcvassago.mclog.help";

    /**
     * {@code /mclog status}.
     */
    public static final String STATUS = "mcvassago.mclog.status";

    /**
     * {@code /mclog search} and {@code /mclog recent}, and the AI log tools.
     */
    public static final String SEARCH = LogTools.SEARCH_PERMISSION;

    /**
     * {@code /mclog reload}.
     */
    public static final String RELOAD = "mcvassago.mclog.reload";

    /**
     * Prevents instantiation: this class is a holder of constants.
     */
    private Permissions() {
    }
}
