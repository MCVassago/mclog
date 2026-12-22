package io.github.mcvassago.mclog.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * {@code get_player_uuid}: a player's exact name and UUID from a name, so a
 * log search can name them the way entries do.
 *
 * <p>For normal players: a name and UUID are public, so any online player or
 * the server may ask.</p>
 */
final class GetPlayerUuidTool implements AgentTool {

    /**
     * The server side.
     */
    private final LogToolPort port;

    /**
     * Builds the tool.
     *
     * @param port The server side.
     */
    GetPlayerUuidTool(LogToolPort port) {
        this.port = port;
    }

    @Override
    public String getName() {
        return "get_player_uuid";
    }

    @Override
    public String getDescription() {
        return "Gets a Minecraft player's UUID and exact name from their name. Use it before searching the log for "
                + "a player, because log entries name players as 'Name (uuid)'.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {"
                + "\"name\": {\"type\": \"string\", \"description\": \"The player's name, in any case.\"}"
                + "}, \"required\": [\"name\"]}";
    }

    @Override
    public List<String> getCategories() {
        return List.of(LogTools.CATEGORY_ID);
    }

    @Override
    public String getPermission() {
        return LogTools.TOOL_PERMISSION_PREFIX + getName();
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return ToolAccess.anyone(this.port, caller, () -> {
            String name = LogArguments.required(arguments, "name");
            return CompletableFuture.completedFuture(this.port.playerByName(name)
                    .map(player -> player.name() + "'s UUID is " + player.uuid() + ".")
                    .orElse("Error: No player named '" + name + "' has played on this server."));
        });
    }
}
