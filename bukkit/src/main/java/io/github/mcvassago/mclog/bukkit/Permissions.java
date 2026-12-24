package io.github.mcvassago.mclog.bukkit;

import io.github.mcvassago.mclog.tools.LogTools;

/**
 * The permission nodes, as declared in {@code plugin.yml}.
 */
public final class Permissions {

    /**
     * The {@code /mclog} command itself, declared as its {@code permission} in
     * {@code plugin.yml}. Every subcommand node grants it as a child, so a
     * holder of any one of them can run the command.
     */
    public static final String USE = "mcvassago.mclog.use";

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
     * Check for a newer version with {@code /mclog version check}.
     */
    public static final String VERSION = "mcvassago.mclog.version";

    /**
     * Prevents instantiation: this class is a holder of constants.
     */
    private Permissions() {
    }
}
