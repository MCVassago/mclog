package io.github.mcvassago.mclog.common;

import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.common.store.SqliteLogStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteLogStoreTest {

    @Test
    void storesEntriesAndSearchesByCosine(@TempDir Path dir) {
        try (SqliteLogStore store = new SqliteLogStore(dir.resolve("mclog.db"))) {
            store.initialize();
            LogEntry chat = store.insert("Steve (069a79f4-44e9-4726-a5be-fca90e38aaf5) said hello");
            LogEntry mine = store.insert("Alex (61699b2e-d327-4a01-9f1e-0ea8c3f06bc6) broke a diamond ore");
            store.insert("Unembedded entry");
            store.insertEmbedding(chat.id(), "openai/text-embedding-3-small", new float[]{1, 0, 0});
            store.insertEmbedding(mine.id(), "openai/text-embedding-3-small", new float[]{0, 1, 0});
            store.insertEmbedding(mine.id(), "other/model", new float[]{1, 0, 0});

            assertTrue(chat.id() > 0);
            assertTrue(Duration.between(chat.createdAt(), Instant.now()).abs().toMinutes() < 5, chat.createdAt().toString());
            assertEquals(3, store.count());

            List<LogMatch> matches = store.search("openai/text-embedding-3-small", new float[]{0.1f, 0.9f, 0}, 5);
            assertEquals(2, matches.size());
            assertEquals(mine.id(), matches.get(0).entry().id());
            assertTrue(matches.get(0).similarity() > matches.get(1).similarity());

            assertEquals(1, store.search("openai/text-embedding-3-small", new float[]{1, 0, 0}, 1).size());

            List<LogEntry> recent = store.recent(2);
            assertEquals("Unembedded entry", recent.get(0).contents());
            assertEquals(mine.id(), recent.get(1).id());
        }
    }

    @Test
    void replacesAnEmbeddingForTheSameModel(@TempDir Path dir) {
        try (SqliteLogStore store = new SqliteLogStore(dir.resolve("mclog.db"))) {
            store.initialize();
            LogEntry entry = store.insert("entry");
            store.insertEmbedding(entry.id(), "a/b", new float[]{1, 0});
            store.insertEmbedding(entry.id(), "a/b", new float[]{0, 1});
            List<LogMatch> matches = store.search("a/b", new float[]{0, 1}, 5);
            assertEquals(1, matches.size());
            assertEquals(1.0, matches.get(0).similarity(), 1e-6);
        }
    }

    @Test
    void prunesOnlyOldEntriesWithTheirEmbeddings(@TempDir Path dir) {
        try (SqliteLogStore store = new SqliteLogStore(dir.resolve("mclog.db"))) {
            store.initialize();
            for (int i = 0; i < 501; i++) {
                store.insert("entry " + i);
            }
            store.insertEmbedding(1, "a/b", new float[]{1, 0});
            assertEquals(0, store.prune(Instant.now().minusSeconds(3600)));
            assertEquals(501, store.count());
            assertEquals(501, store.prune(Instant.now().plusSeconds(3600)));
            assertEquals(0, store.count());
            assertTrue(store.search("a/b", new float[]{1, 0}, 5).isEmpty());
        }
    }
}
