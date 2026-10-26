package io.github.mcvassago.mclog.tools;

import java.util.List;

/**
 * Every MCLog tool, and the category MCAgents files them under.
 */
public final class LogTools {

    /**
     * The category id the tools are registered under.
     */
    public static final String CATEGORY_ID = "mclog";

    /**
     * The category description shown to the agent when it picks a category.
     */
    public static final String CATEGORY_DESCRIPTION = "The server's activity log: look up a player's UUID or name, "
            + "search what happened on the server by meaning, and read the newest log entries.";

    /**
     * The node a non-operator player needs to read the log.
     */
    public static final String SEARCH_PERMISSION = "mcvassago.mclog.search";

    /**
     * Prevents instantiation: this class is a holder of static factories.
     */
    private LogTools() {
    }

    /**
     * Builds the tools registered with MCAgents for every agent to use.
     *
     * @param port The server side.
     * @return {@code get_player_uuid}, {@code get_player_name},
     *         {@code get_log_contents} and {@code get_recent_logs}.
     */
    public static List<PluginTool> registered(LogToolPort port) {
        return List.of(new GetPlayerUuidTool(port), new GetPlayerNameTool(port), new GetLogContentsTool(port),
                new GetRecentLogsTool(port));
    }

    /**
     * Builds the tool MCLog's own agent writes entries with. It is not
     * registered with MCAgents: MCLog hands it to its agent for each batch.
     *
     * @param port    The server side.
     * @param batches The open batches.
     * @return {@code write_log_contents}.
     */
    public static PluginTool writer(LogToolPort port, OpenBatches batches) {
        return new WriteLogContentsTool(port, batches);
    }
}
