package io.github.mcvassago.mclog.common.central;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.api.storage.ILogStore;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Keeps the log on the central server ({@code MCEngine/server-expressjs}), used when
 * {@code database.type} is {@code central}.
 *
 * <p>Entries and their embeddings go to {@code /api/mclog}, and the vector search runs on the
 * server. That puts every game server's log in one place — and it is the same store the central
 * server's own agent searches when MCAgents' {@code ask_global} asks it something. Each request
 * carries {@code central_server.token} as a Bearer token and gives up after
 * {@code central_server.timeout_seconds}. The calls block, like the other stores; MCLog makes them
 * from its worker threads.</p>
 */
public final class CentralLogStore implements ILogStore {

    /**
     * The base URL of {@code /api/mclog}, without a trailing slash.
     */
    private final String baseUrl;

    /**
     * The Bearer token matching the central server's {@code SERVER_API_TOKEN}.
     */
    private final String apiToken;

    /**
     * How long one request may take.
     */
    private final Duration timeout;

    /**
     * The HTTP client used to issue requests.
     */
    private final HttpClient httpClient;

    /**
     * JSON serializer.
     */
    private final Gson gson = new Gson();

    /**
     * Builds the store.
     *
     * @param baseUrl        The base URL of the central server (a trailing slash is stripped).
     * @param apiToken       The Bearer token matching the server's {@code SERVER_API_TOKEN}.
     * @param timeoutSeconds How long one request may take; zero or less falls back to 120 seconds.
     */
    public CentralLogStore(String baseUrl, String apiToken, int timeoutSeconds) {
        String url = baseUrl == null ? "" : baseUrl.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        this.baseUrl = url + "/api/mclog";
        this.apiToken = apiToken == null ? "" : apiToken;
        this.timeout = Duration.ofSeconds(timeoutSeconds > 0 ? timeoutSeconds : 120);
        this.httpClient = HttpClient.newBuilder().connectTimeout(this.timeout).build();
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
        return entry(object(send("POST", "/logs", body, "write a log entry")));
    }

    @Override
    public void insertEmbedding(long logId, String modelName, float[] embedding) {
        JsonObject body = new JsonObject();
        body.addProperty("model_name", normalize(modelName));
        body.add("embedding", vector(embedding));
        send("PUT", "/logs/" + logId + "/embeddings", body, "store an embedding");
    }

    @Override
    public List<LogEntry> recent(int limit) {
        JsonElement logs = object(send("GET", "/logs?limit=" + Math.max(1, Math.min(500, limit)), null, "read the log"))
                .get("logs");
        List<LogEntry> entries = new ArrayList<>();
        if (logs != null && logs.isJsonArray()) {
            for (JsonElement log : logs.getAsJsonArray()) {
                entries.add(entry(log.getAsJsonObject()));
            }
        }
        return entries;
    }

    @Override
    public List<LogMatch> search(String modelName, float[] query, int limit) {
        JsonObject body = new JsonObject();
        body.addProperty("model_name", normalize(modelName));
        body.add("embedding", vector(query));
        body.addProperty("limit", Math.max(1, Math.min(100, limit)));
        JsonElement matches = object(send("POST", "/logs/search", body, "search the log")).get("matches");
        List<LogMatch> results = new ArrayList<>();
        if (matches != null && matches.isJsonArray()) {
            for (JsonElement match : matches.getAsJsonArray()) {
                JsonObject row = match.getAsJsonObject();
                results.add(new LogMatch(entry(row), row.get("similarity").getAsDouble()));
            }
        }
        return results;
    }

    @Override
    public long count() {
        return object(send("GET", "/logs/count", null, "count the log")).get("count").getAsLong();
    }

    @Override
    public void close() {
        // Nothing is held open between requests.
    }

    /**
     * Lower-cases a model name, as every store keys embeddings by it.
     *
     * @param modelName The model name.
     * @return The key.
     */
    private static String normalize(String modelName) {
        return modelName == null ? "" : modelName.strip().toLowerCase(Locale.ROOT);
    }

    /**
     * Writes a vector as a JSON array.
     *
     * @param values The vector.
     * @return The array.
     */
    private static JsonArray vector(float[] values) {
        JsonArray array = new JsonArray(values.length);
        for (float value : values) {
            array.add(value);
        }
        return array;
    }

    /**
     * Maps one entry from the server's snake_case shape.
     *
     * @param row The entry.
     * @return The entry.
     */
    static LogEntry entry(JsonObject row) {
        Instant createdAt;
        try {
            createdAt = Instant.parse(row.get("created_at").getAsString());
        } catch (RuntimeException e) {
            createdAt = Instant.EPOCH;
        }
        return new LogEntry(row.get("id").getAsLong(), row.get("contents").getAsString(), createdAt);
    }

    /**
     * Parses a body as a JSON object.
     *
     * @param body The body.
     * @return The object.
     */
    private static JsonObject object(String body) {
        return JsonParser.parseString(body).getAsJsonObject();
    }

    /**
     * Issues one request, failing on anything but a 2xx answer.
     *
     * @param method The HTTP method.
     * @param path   The path and query below {@code /api/mclog}.
     * @param body   The JSON body, or {@code null}.
     * @param action What is attempted, for the message.
     * @return The response body.
     * @throws IllegalStateException When the server cannot be reached or refuses.
     */
    private String send(String method, String path, JsonObject body, String action) {
        HttpResponse<String> response;
        try {
            response = this.httpClient.send(HttpRequest.newBuilder(URI.create(this.baseUrl + path))
                    .timeout(this.timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + this.apiToken)
                    .method(method, body == null
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(this.gson.toJson(body), StandardCharsets.UTF_8))
                    .build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Could not reach the central server to " + action + ": " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while asking the central server to " + action, e);
        }
        if (response.statusCode() >= 400) {
            throw new IllegalStateException("The central server refused to " + action + ": HTTP "
                    + response.statusCode() + " " + response.body());
        }
        return response.body();
    }
}
