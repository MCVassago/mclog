package io.github.mcvassago.mclog.common.central;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.api.model.LogMatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Runs {@link CentralLogStore} against a local HTTP stub of the central server's {@code /api/mclog}
 * routes.
 */
class CentralLogStoreTest {

    /** The stub central server. */
    private HttpServer server;

    /** Canned answers by "METHOD path". */
    private final Map<String, String> answers = new ConcurrentHashMap<>();

    /** Request bodies by "METHOD path". */
    private final Map<String, String> bodies = new ConcurrentHashMap<>();

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/mclog/", exchange -> {
            String key = exchange.getRequestMethod() + " " + exchange.getRequestURI();
            bodies.put(key, new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String answer = answers.get(key);
            int status = answer == null ? 404 : answer.isEmpty() ? 204 : 200;
            byte[] bytes = answer == null ? "{\"error\":{\"code\":\"not_found\"}}".getBytes(StandardCharsets.UTF_8)
                    : answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) {
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            }
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private CentralLogStore store() {
        return new CentralLogStore("http://127.0.0.1:" + server.getAddress().getPort() + "/", "t", 5);
    }

    @Test
    @DisplayName("Inserts, counts and lists entries")
    void insertsAndReads() {
        answers.put("POST /api/mclog/logs", "{\"id\":7,\"contents\":\"Steve joined\",\"created_at\":\"2026-10-27T10:00:00.000Z\"}");
        answers.put("GET /api/mclog/logs/count", "{\"count\":1}");
        answers.put("GET /api/mclog/logs?limit=5", "{\"logs\":[{\"id\":7,\"contents\":\"Steve joined\",\"created_at\":\"2026-10-27T10:00:00.000Z\"}]}");

        CentralLogStore store = store();
        store.initialize();
        LogEntry entry = store.insert("Steve joined");

        assertEquals(new LogEntry(7, "Steve joined", Instant.parse("2026-10-27T10:00:00Z")), entry);
        assertEquals(1, store.count());
        assertEquals(List.of(entry), store.recent(5));
        assertEquals("central", store.backend());
    }

    @Test
    @DisplayName("Stores embeddings and searches with a lower-cased model name")
    void embedsAndSearches() {
        answers.put("PUT /api/mclog/logs/7/embeddings", "");
        answers.put("POST /api/mclog/logs/search", "{\"matches\":[{\"id\":7,\"contents\":\"Steve joined\",\"created_at\":\"2026-10-27T10:00:00.000Z\",\"similarity\":0.93}]}");

        store().insertEmbedding(7, "OpenAI/Text-Embedding-3-Small", new float[] {0.5f, -1f});
        List<LogMatch> matches = store().search("openai/text-embedding-3-small", new float[] {0.5f, -1f}, 3);

        JsonObject sent = JsonParser.parseString(bodies.get("PUT /api/mclog/logs/7/embeddings")).getAsJsonObject();
        assertEquals("openai/text-embedding-3-small", sent.get("model_name").getAsString());
        assertEquals(2, sent.getAsJsonArray("embedding").size());
        assertEquals(3, JsonParser.parseString(bodies.get("POST /api/mclog/logs/search")).getAsJsonObject().get("limit").getAsInt());
        assertEquals(1, matches.size());
        assertEquals(0.93, matches.get(0).similarity(), 1e-9);
    }

    @Test
    @DisplayName("A refused request fails with the status")
    void refusalFails() {
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> store().count());
        assertEquals(true, error.getMessage().contains("HTTP 404"));
    }

    @Test
    @DisplayName("Deletes old entries through the prune route")
    void prunes() {
        answers.put("POST /api/mclog/logs/prune", "{\"deleted\":3}");

        assertEquals(3, store().prune(Instant.ofEpochMilli(1_000)));
        assertEquals("{\"before\":1000}", bodies.get("POST /api/mclog/logs/prune"));
    }
}
