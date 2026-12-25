package io.github.mcvassago.mclog.common;

import io.github.mcengine.mclibs.common.http.HttpCall;
import io.github.mcengine.mclibs.common.http.HttpResult;
import io.github.mcengine.mclibs.common.http.HttpTransport;
import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.common.embedding.OpenRouterEmbeddingClient;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenRouterEmbeddingClientTest {

    @Test
    void postsTheModelAndInputAndReadsTheVector() {
        List<HttpCall> seen = new ArrayList<>();
        HttpTransport http = call -> {
            seen.add(call);
            return answer(200, "{\"data\":[{\"embedding\":[0.5,-0.25]}],\"model\":\"x\"}").send(call);
        };
        float[] vector = new OpenRouterEmbeddingClient(http)
                .embed("https://example.test/api/v1", "openai/text-embedding-3-small", "sk-or-test", "Steve joined");
        assertArrayEquals(new float[]{0.5f, -0.25f}, vector);
        assertEquals("https://example.test/api/v1/embeddings", seen.get(0).uri().toString());
        assertEquals("Bearer sk-or-test", seen.get(0).headers().get("Authorization"));
        assertTrue(seen.get(0).body().contains("\"model\":\"openai/text-embedding-3-small\""));
        assertTrue(seen.get(0).body().contains("\"input\":\"Steve joined\""));
    }

    @Test
    void failuresAreReadable() {
        OpenRouterEmbeddingClient refused = new OpenRouterEmbeddingClient(
                answer(401, "{\"error\":\"bad key\"}"));
        LogException status = assertThrows(LogException.class, () -> refused.embed("https://example.test", "a/b", "k", "x"));
        assertTrue(status.getMessage().contains("401"));

        OpenRouterEmbeddingClient empty = new OpenRouterEmbeddingClient(
                answer(200, "{\"data\":[]}"));
        assertThrows(LogException.class, () -> empty.embed("https://example.test", "a/b", "k", "x"));

        assertThrows(LogException.class, () -> empty.embed("https://example.test", "a/b", " ", "x"));

        OpenRouterEmbeddingClient offline = new OpenRouterEmbeddingClient(
                call -> CompletableFuture.failedFuture(new IOException("no route")));
        LogException failed = assertThrows(LogException.class, () -> offline.embed("https://example.test", "a/b", "k", "x"));
        assertEquals("The embedding request failed: no route", failed.getMessage());
    }

    /**
     * Builds a transport that always gives the same answer.
     *
     * @param status The status code.
     * @param body   The body text.
     * @return The transport.
     */
    @Test
    void aBrokenKeyIsNeverQuoted() {
        OpenRouterEmbeddingClient client = new OpenRouterEmbeddingClient(answer(200, "{}"));
        LogException error = assertThrows(LogException.class,
                () -> client.embed("https://example.test", "a/b", "sk-\u200bsecret", "x"));
        assertFalse(error.getMessage().contains("secret"));
        assertThrows(LogException.class, () -> client.embed("", "a/b", "k", "x"));
    }

    private static HttpTransport answer(int status, String body) {
        return call -> CompletableFuture.completedFuture(
                new HttpResult(status, Map.of(), body.getBytes(StandardCharsets.UTF_8), call.uri()));
    }
}
