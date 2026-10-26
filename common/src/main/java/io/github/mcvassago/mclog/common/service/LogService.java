package io.github.mcvassago.mclog.common.service;

import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.embedding.IEmbeddingClient;
import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.api.storage.ILogStore;

import java.util.List;
import java.util.Optional;

/**
 * Writes and searches the log: every entry is stored, then embedded, and every
 * search embeds the query with the same model and ranks entries by vector
 * similarity.
 *
 * <p>Blocking, like the store and the client it joins; call it from a
 * background thread.</p>
 */
public final class LogService {

    /**
     * What a write did.
     *
     * @param entry          The stored entry.
     * @param embeddingError Why the entry has no embedding, or empty when it has one.
     */
    public record WriteResult(LogEntry entry, Optional<String> embeddingError) {
    }

    /**
     * The database.
     */
    private final ILogStore store;

    /**
     * The embedding client.
     */
    private final IEmbeddingClient embeddings;

    /**
     * Builds the service.
     *
     * @param store      The database.
     * @param embeddings The embedding client.
     */
    public LogService(ILogStore store, IEmbeddingClient embeddings) {
        this.store = store;
        this.embeddings = embeddings;
    }

    /**
     * Gets the database.
     *
     * @return The store.
     */
    public ILogStore store() {
        return this.store;
    }

    /**
     * Stores an entry and its embedding.
     *
     * <p>The entry is kept even when the embedding fails, so nothing captured is
     * lost to an embedding outage; such an entry is found by
     * {@link ILogStore#recent(int)} but not by a vector search.</p>
     *
     * @param contents The entry's text.
     * @param target   The embedding model and key.
     * @return The stored entry and, when embedding failed, why.
     * @throws LogException When the entry itself cannot be stored.
     */
    public WriteResult write(String contents, EmbeddingTarget target) {
        if (contents == null || contents.isBlank()) {
            throw new LogException("A log entry needs contents.");
        }
        LogEntry entry = this.store.insert(contents.strip());
        try {
            float[] vector = this.embeddings.embed(target.model(), target.token(), entry.contents());
            this.store.insertEmbedding(entry.id(), target.model(), vector);
            return new WriteResult(entry, Optional.empty());
        } catch (LogException e) {
            return new WriteResult(entry, Optional.of(e.getMessage()));
        }
    }

    /**
     * Finds the entries closest in meaning to a query.
     *
     * @param query  What to look for, such as a player's name or UUID and what
     *               they did.
     * @param target The embedding model and key; the model must be the one the
     *               entries were embedded with.
     * @param limit  The most matches.
     * @return The matches, closest first.
     * @throws LogException When the query cannot be embedded or the search fails.
     */
    public List<LogMatch> search(String query, EmbeddingTarget target, int limit) {
        if (query == null || query.isBlank()) {
            throw new LogException("A search needs a query.");
        }
        float[] vector = this.embeddings.embed(target.model(), target.token(), query.strip());
        return this.store.search(target.model(), vector, limit);
    }
}
