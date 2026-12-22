package io.github.mcvassago.mclog.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;
import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.api.model.LogPlayer;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * {@code get_log_contents}: searches the log by meaning, through the stored
 * embeddings.
 *
 * <p>For operators or players with {@value LogTools#SEARCH_PERMISSION}: the log
 * records what every player did, so it is not public.</p>
 */
final class GetLogContentsTool implements AgentTool {

    /**
     * The number of matches when the AI asks for none.
     */
    static final int DEFAULT_LIMIT = 5;

    /**
     * The most matches one call returns.
     */
    static final int MAX_LIMIT = 20;

    /**
     * The server side.
     */
    private final LogToolPort port;

    /**
     * Builds the tool.
     *
     * @param port The server side.
     */
    GetLogContentsTool(LogToolPort port) {
        this.port = port;
    }

    @Override
    public String getName() {
        return "get_log_contents";
    }

    @Override
    public String getDescription() {
        return "Searches the server's activity log by meaning and returns the closest entries first. "
                + "Describe what you are looking for, such as 'who broke blocks near spawn' or "
                + "'Steve's chat about trading'. Pass a player to narrow the search to them.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {"
                + "\"query\": {\"type\": \"string\", \"description\": \"What to look for, in plain words.\"},"
                + "\"player\": {\"type\": \"string\", \"description\": \"Optional. A player's name or UUID the entries "
                + "should be about.\"},"
                + "\"limit\": {\"type\": \"integer\", \"description\": \"How many entries to return, 1 to " + MAX_LIMIT
                + ". Defaults to " + DEFAULT_LIMIT + ".\"}"
                + "}, \"required\": [\"query\"]}";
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
            String query = LogArguments.required(arguments, "query");
            String player = ToolArguments.text(arguments, "player");
            int limit = ToolArguments.integer(arguments, "limit", DEFAULT_LIMIT, 1, MAX_LIMIT);
            String fullQuery = query;
            if (!player.isEmpty()) {
                Optional<LogPlayer> found = this.find(player);
                if (found.isEmpty()) {
                    return CompletableFuture.completedFuture("Error: No player '" + player
                            + "' has played on this server.");
                }
                fullQuery = found.get().label() + ": " + query;
            }
            String search = fullQuery;
            return CompletableFuture.supplyAsync(() -> format(this.port.logs()
                    .search(search, this.port.embeddingTarget(), limit)), this.port.background());
        });
    }

    /**
     * Resolves a player from a name or a UUID.
     *
     * @param player The name or UUID.
     * @return The player, or empty when unknown.
     */
    private Optional<LogPlayer> find(String player) {
        try {
            return this.port.playerByUuid(UUID.fromString(player));
        } catch (IllegalArgumentException e) {
            return this.port.playerByName(player);
        }
    }

    /**
     * Writes the matches as the answer.
     *
     * @param matches The matches, closest first.
     * @return The answer text.
     */
    static String format(List<LogMatch> matches) {
        if (matches.isEmpty()) {
            return "No log entries match.";
        }
        StringBuilder out = new StringBuilder("Closest log entries:");
        for (LogMatch match : matches) {
            out.append("\n#").append(match.entry().id())
                    .append(" [").append(match.entry().createdAt()).append("] (similarity ")
                    .append(String.format(Locale.ROOT, "%.3f", match.similarity())).append(")\n")
                    .append(match.entry().contents());
        }
        return out.toString();
    }
}
