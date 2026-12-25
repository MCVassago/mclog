package io.github.mcvassago.mclog.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.common.format.Contents;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * {@code write_log_contents}: stores one formatted log entry covering some of
 * the captures in an open batch, and embeds it.
 *
 * <p>Server only: it is handed to MCLog's own background agent for a batch
 * and is never registered for other agents. Whatever the agent writes, the
 * stored entry names every involved player as {@code Name (uuid)}, taken from
 * the captures rather than from the agent.</p>
 */
final class WriteLogContentsTool implements AgentTool {

    /**
     * The most captures one entry covers, so an entry stays below the size a store takes.
     */
    private static final int MAX_CAPTURES = 25;

    /**
     * The server side.
     */
    private final LogToolPort port;

    /**
     * The batches the agent may write from.
     */
    private final OpenBatches batches;

    /**
     * Builds the tool.
     *
     * @param port    The server side.
     * @param batches The open batches.
     */
    WriteLogContentsTool(LogToolPort port, OpenBatches batches) {
        this.port = port;
        this.batches = batches;
    }

    @Override
    public String getName() {
        return "write_log_contents";
    }

    @Override
    public String getDescription() {
        return "Writes one entry to the server's activity log. Write a clear, self-contained sentence or short "
                + "paragraph about what happened, naming every involved player as 'Name (uuid)' exactly as the "
                + "captures give them. List the capture numbers the entry covers, at most " + MAX_CAPTURES + ". The raw "
                + "captures are stored below your text. Call it once per entry.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {"
                + "\"batch_id\": {\"type\": \"string\", \"description\": \"The batch id from the prompt.\"},"
                + "\"capture_ids\": {\"type\": \"array\", \"items\": {\"type\": \"integer\"}, "
                + "\"description\": \"The capture numbers this entry covers.\"},"
                + "\"contents\": {\"type\": \"string\", \"description\": \"The formatted log entry.\"}"
                + "}, \"required\": [\"batch_id\", \"capture_ids\", \"contents\"]}";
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
        return ToolAccess.serverOnly(caller, () -> {
            String batchId = LogArguments.required(arguments, "batch_id");
            List<Long> ids = LogArguments.ids(arguments, "capture_ids");
            String contents = LogArguments.required(arguments, "contents");
            OpenBatches.Batch batch = this.batches.get(batchId).orElse(null);
            if (batch == null) {
                return CompletableFuture.completedFuture("Error: Batch '" + batchId + "' is not open.");
            }
            if (ids.isEmpty()) {
                return CompletableFuture.completedFuture("Error: List the capture numbers the entry covers.");
            }
            if (ids.size() > MAX_CAPTURES) {
                return CompletableFuture.completedFuture("Error: One entry covers at most " + MAX_CAPTURES
                        + " captures; write several entries.");
            }
            List<Capture> covered = new ArrayList<>();
            for (long id : ids) {
                Capture capture = batch.capture(id).orElse(null);
                if (capture == null) {
                    return CompletableFuture.completedFuture("Error: Capture " + id + " is not in batch '"
                            + batchId + "'.");
                }
                covered.add(capture);
            }
            return this.port.log().write(Contents.withEvidence(contents, covered)).thenApply(result -> {
                batch.markWritten(ids);
                return "Written as log entry #" + result.entry().id()
                        + result.embeddingError().map(e -> " (not embedded: " + e + ")").orElse("") + ".";
            });
        });
    }
}
