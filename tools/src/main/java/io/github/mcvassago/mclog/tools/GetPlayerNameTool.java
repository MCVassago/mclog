package io.github.mcvassago.mclog.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * {@code get_player_name}: a player's exact name from a UUID.
 *
 * <p>For normal players: a name and UUID are public, so any online player or
 * the server may ask.</p>
 */
final class GetPlayerNameTool implements AgentTool {

    /**
     * The server side.
     */
    private final LogToolPort port;

    /**
     * Builds the tool.
     *
     * @param port The server side.
     */
    GetPlayerNameTool(LogToolPort port) {
        this.port = port;
    }

    @Override
    public String getName() {
        return "get_player_name";
    }

    @Override
    public String getDescription() {
        return "Gets a Minecraft player's exact name from their UUID, for example a UUID read in a log entry.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {"
                + "\"uuid\": {\"type\": \"string\", \"description\": \"The player's UUID, with dashes.\"}"
                + "}, \"required\": [\"uuid\"]}";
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
            String text = LogArguments.required(arguments, "uuid");
            UUID uuid;
            try {
                uuid = UUID.fromString(text);
            } catch (IllegalArgumentException e) {
                return CompletableFuture.completedFuture("Error: '" + text + "' is not a UUID.");
            }
            return CompletableFuture.completedFuture(this.port.playerByUuid(uuid)
                    .map(player -> "The player with UUID " + player.uuid() + " is " + player.name() + ".")
                    .orElse("Error: No player with UUID " + uuid + " has played on this server."));
        });
    }
}
