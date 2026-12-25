package io.github.mcvassago.mclog.common;

import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.model.WriteResult;
import io.github.mcvassago.mclog.common.service.EmbeddingTarget;
import io.github.mcvassago.mclog.common.service.LogService;
import io.github.mcvassago.mclog.common.store.SqliteLogStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogServiceTest {

    @Test
    void writesEmbedsAndFindsByMeaning(@TempDir Path dir) {
        try (SqliteLogStore store = new SqliteLogStore(dir.resolve("mclog.db"))) {
            store.initialize();
            LogService service = new LogService(store, (url, model, token, input) ->
                    input.contains("diamond") ? new float[]{0, 1} : new float[]{1, 0});
            EmbeddingTarget target = new EmbeddingTarget("https://ai.test", "OpenAI/Text-Embedding-3-Small", "k");

            assertTrue(service.write("Steve said hi", () -> target).embeddingError().isEmpty());
            service.write("Alex mined diamond", () -> target);

            assertEquals("Alex mined diamond", service.search("who found diamond", target, 1).get(0).entry().contents());
        }
    }

    @Test
    void keepsTheEntryWhenEmbeddingFails(@TempDir Path dir) {
        try (SqliteLogStore store = new SqliteLogStore(dir.resolve("mclog.db"))) {
            store.initialize();
            LogService service = new LogService(store, (url, model, token, input) -> {
                throw new LogException("down");
            });
            WriteResult result = service.write("kept", () -> new EmbeddingTarget("https://ai.test", "a/b", "k"));
            assertEquals("down", result.embeddingError().orElseThrow());
            assertEquals(1, store.count());
        }
    }

    @Test
    void keepsTheEntryWithAWrongModelName(@TempDir Path dir) {
        try (SqliteLogStore store = new SqliteLogStore(dir.resolve("mclog.db"))) {
            store.initialize();
            LogService service = new LogService(store, (url, model, token, input) -> new float[]{1});
            WriteResult result = service.write("kept",
                    () -> new EmbeddingTarget("https://ai.test", "text-embedding-3-small", "k"));
            assertTrue(result.embeddingError().orElseThrow().contains("{platform}/{model}"));
            assertEquals(1, store.count());
        }
    }
}
