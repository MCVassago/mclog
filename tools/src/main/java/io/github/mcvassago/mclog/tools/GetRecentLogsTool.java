package io.github.mcvassago.mclog.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;
import io.github.mcvassago.mclog.api.model.LogEntry;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * {@code get_recent_logs}: the newest log entries, for "what just happened"
 * questions a meaning search answers poorly.
 *
 * <p>For operators or players with {@value LogTools#SEARCH_PERMISSION}.</p>
 */
final class GetRecentLogsTool implements AgentTool {

    /**
     * The number of entries when the AI asks for none.
     */
    static final int DEFAULT_LIMIT = 10;

    /**
     * The most entries one call returns.
     */
    static final int MAX_LIMIT = 50;

    /**
     * The server side.
     */
    private final LogToolPort port;

    /**
     * Builds the tool.
     *
     * @param port The server side.
     */
    GetRecentLogsTool(LogToolPort port) {
        this.port = port;
    }

    @Override
    public String getName() {
        return "get_recent_logs";
    }

    @Override
    public String getDescription() {
        return "Gets the newest entries of the server's activity log, newest first. Use it for what happened just "
                + "now; use get_log_contents to search older activity.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {"
                + "\"limit\": {\"type\": \"integer\", \"description\": \"How many entries to return, 1 to " + MAX_LIMIT
                + ". Defaults to " + DEFAULT_LIMIT + ".\"}"
                + "}, \"required\": []}";
    }

    @Override
    public List<String> getCategories() {
        return List.of(LogTools.CATEGORY_ID);
    }

    /**
     * Gates the tool on the node its own action already requires, so a player
     * without it is never offered the tool.
     *
     * @return the node.
     */
    @Override
    public String getPermission() {
        return LogTools.SEARCH_PERMISSION;
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return ToolAccess.operatorOr(this.port, caller, LogTools.SEARCH_PERMISSION, () -> {
            int limit = ToolArguments.integer(arguments, "limit", DEFAULT_LIMIT, 1, MAX_LIMIT);
            return CompletableFuture.supplyAsync(() -> format(this.port.logs().store().recent(limit)),
                    this.port.background());
        });
    }

    /**
     * Writes the entries as the answer.
     *
     * @param entries The entries, newest first.
     * @return The answer text.
     */
    static String format(List<LogEntry> entries) {
        if (entries.isEmpty()) {
            return "The log is empty.";
        }
        StringBuilder out = new StringBuilder("Newest log entries:");
        for (LogEntry entry : entries) {
            out.append("\n#").append(entry.id()).append(" [").append(entry.createdAt()).append("]\n")
                    .append(entry.contents());
        }
        return out.toString();
    }
}
