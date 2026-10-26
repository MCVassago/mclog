package io.github.mcvassago.mclog.common;

import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.common.embedding.HttpPoster;
import io.github.mcvassago.mclog.common.embedding.OpenRouterEmbeddingClient;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenRouterEmbeddingClientTest {

    @Test
    void postsTheModelAndInputAndReadsTheVector() {
        Map<String, String> seen = new HashMap<>();
        HttpPoster http = (url, headers, body) -> {
            seen.put("url", url);
            seen.put("auth", headers.get("Authorization"));
            seen.put("body", body);
            return new HttpPoster.Response(200, "{\"data\":[{\"embedding\":[0.5,-0.25]}],\"model\":\"x\"}");
        };
        float[] vector = new OpenRouterEmbeddingClient(http, "https://example.test/api/v1/")
                .embed("openai/text-embedding-3-small", "sk-or-test", "Steve joined");
        assertArrayEquals(new float[]{0.5f, -0.25f}, vector);
        assertEquals("https://example.test/api/v1/embeddings", seen.get("url"));
        assertEquals("Bearer sk-or-test", seen.get("auth"));
        assertTrue(seen.get("body").contains("\"model\":\"openai/text-embedding-3-small\""));
        assertTrue(seen.get("body").contains("\"input\":\"Steve joined\""));
    }

    @Test
    void failuresAreReadable() {
        OpenRouterEmbeddingClient refused = new OpenRouterEmbeddingClient(
                (url, headers, body) -> new HttpPoster.Response(401, "{\"error\":\"bad key\"}"), "");
        LogException status = assertThrows(LogException.class, () -> refused.embed("a/b", "k", "x"));
        assertTrue(status.getMessage().contains("401"));

        OpenRouterEmbeddingClient empty = new OpenRouterEmbeddingClient(
                (url, headers, body) -> new HttpPoster.Response(200, "{\"data\":[]}"), "");
        assertThrows(LogException.class, () -> empty.embed("a/b", "k", "x"));

        assertThrows(LogException.class, () -> empty.embed("a/b", " ", "x"));
    }
}
