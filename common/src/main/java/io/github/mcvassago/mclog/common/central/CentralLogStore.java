package io.github.mcvassago.mclog.common.central;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.api.storage.ILogStore;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the log on the central server ({@code MCEngine/server-axum}), used when
 * {@code database.type} is {@code central}.
 *
 * <p>Entries and their embeddings go to {@code /api/mclog}, and the vector search runs on the
 * server. That puts every game server's log in one place — and it is the same store the central
 * server's own agent searches when MCAgents' {@code ask_global} asks it something. Requests go
 * through {@link CentralHttp}, which carries {@code central_server.token} as a Bearer token and
 * gives up after {@code central_server.timeout_seconds}; {@link CentralJson} maps the bodies. The
 * calls block, like the other stores; MCLog makes them from its worker threads.</p>
 */
public final class CentralLogStore implements ILogStore {

    /**
     * Issues the requests.
     */
    private final CentralHttp http;

    /**
     * Builds the store.
     *
     * @param baseUrl        The base URL of the central server (a trailing slash is stripped).
     * @param apiToken       The Bearer token matching the server's {@code MCCENTRAL_SERVER_API_KEY}.
     * @param timeoutSeconds How long one request may take.
     */
    public CentralLogStore(String baseUrl, String apiToken, int timeoutSeconds) {
        this.http = new CentralHttp(baseUrl, apiToken, timeoutSeconds);
    }

    @Override
    public String backend() {
        return "central";
    }

    @Override
    public int dimensions() {
        // The server stores vectors of any length; it fixes none.
        return 0;
    }

    @Override
    public void initialize() {
        // The central server creates and migrates its own tables; one count proves the URL and token.
        count();
    }

    @Override
    public LogEntry insert(String contents) {
        JsonObject body = new JsonObject();
        body.addProperty("contents", contents);
        return CentralJson.entry(CentralJson.object(this.http.send("POST", "/logs", body, "write a log entry")));
    }

    @Override
    public void insertEmbedding(long logId, String modelName, float[] embedding) {
        JsonObject body = new JsonObject();
        body.addProperty("model_name", CentralJson.normalize(modelName));
        body.add("embedding", CentralJson.vector(embedding));
        this.http.send("PUT", "/logs/" + logId + "/embeddings", body, "store an embedding");
    }

    @Override
    public List<LogEntry> recent(int limit) {
        JsonElement logs = CentralJson.object(this.http.send("GET", "/logs?limit=" + Math.max(1, Math.min(500, limit)),
                null, "read the log")).get("logs");
        List<LogEntry> entries = new ArrayList<>();
        if (logs != null && logs.isJsonArray()) {
            for (JsonElement log : logs.getAsJsonArray()) {
                entries.add(CentralJson.entry(log.getAsJsonObject()));
            }
        }
        return entries;
    }

    @Override
    public List<LogMatch> search(String modelName, float[] query, int limit) {
        JsonObject body = new JsonObject();
        body.addProperty("model_name", CentralJson.normalize(modelName));
        body.add("embedding", CentralJson.vector(query));
        body.addProperty("limit", Math.max(1, Math.min(100, limit)));
        JsonElement matches = CentralJson.object(this.http.send("POST", "/logs/search", body, "search the log"))
                .get("matches");
        List<LogMatch> results = new ArrayList<>();
        if (matches != null && matches.isJsonArray()) {
            for (JsonElement match : matches.getAsJsonArray()) {
                JsonObject row = match.getAsJsonObject();
                results.add(new LogMatch(CentralJson.entry(row), row.get("similarity").getAsDouble()));
            }
        }
        return results;
    }

    @Override
    public long count() {
        return CentralJson.object(this.http.send("GET", "/logs/count", null, "count the log")).get("count").getAsLong();
    }

    @Override
    public long prune(Instant before) {
        JsonObject body = new JsonObject();
        body.addProperty("before", before.toEpochMilli());
        return CentralJson.object(this.http.send("POST", "/logs/prune", body, "delete old log entries"))
                .get("deleted").getAsLong();
    }

    @Override
    public void close() {
        this.http.close();
    }
}
