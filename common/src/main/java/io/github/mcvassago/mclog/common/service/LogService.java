package io.github.mcvassago.mclog.common.service;

import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.ModelNames;
import io.github.mcvassago.mclog.api.embedding.IEmbeddingClient;
import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.api.model.WriteResult;
import io.github.mcvassago.mclog.api.storage.ILogStore;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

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
     * The most text one embedding covers: models refuse more than about 8,000 tokens.
     */
    private static final int MAX_EMBEDDED = 16_000;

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
     * Stores an entry without an embedding, for when there is no time to wait for one.
     *
     * @param contents The entry's text.
     * @return The stored entry.
     * @throws LogException When the entry cannot be stored.
     */
    public LogEntry store(String contents) {
        if (contents == null || contents.isBlank()) {
            throw new LogException("A log entry needs contents.");
        }
        return this.store.insert(contents.strip());
    }

    /**
     * Stores an entry and its embedding.
     *
     * <p>The entry is stored first and kept whatever goes wrong with the
     * embedding, so nothing captured is lost to an outage or a wrong model
     * name; such an entry is found by {@link ILogStore#recent(int)} but not by
     * a vector search.</p>
     *
     * @param contents The entry's text.
     * @param target   Resolves the embedding service, model and key.
     * @return The stored entry and, when embedding failed, why.
     * @throws LogException When the entry itself cannot be stored.
     */
    public WriteResult write(String contents, Supplier<EmbeddingTarget> target) {
        LogEntry entry = store(contents);
        try {
            EmbeddingTarget to = target.get();
            String model = ModelNames.normalize(to.model());
            this.store.insertEmbedding(entry.id(), model, embed(to, model, entry.contents()));
            return new WriteResult(entry, Optional.empty());
        } catch (RuntimeException e) {
            return new WriteResult(entry, Optional.of(String.valueOf(e.getMessage())));
        }
    }

    /**
     * Finds the entries closest in meaning to a query.
     *
     * @param query  What to look for, such as a player's name or UUID and what
     *               they did.
     * @param target The embedding service, model and key; the model must be the
     *               one the entries were embedded with.
     * @param limit  The most matches.
     * @return The matches, closest first.
     * @throws LogException When the query cannot be embedded or the search fails.
     */
    public List<LogMatch> search(String query, EmbeddingTarget target, int limit) {
        if (query == null || query.isBlank()) {
            throw new LogException("A search needs a query.");
        }
        String model = ModelNames.normalize(target.model());
        return this.store.search(model, embed(target, model, query.strip()), limit);
    }

    private float[] embed(EmbeddingTarget target, String model, String text) {
        String input = (text.length() > MAX_EMBEDDED) ? text.substring(0, MAX_EMBEDDED) : text;
        return this.embeddings.embed(target.url(), model, target.token(), input);
    }
}
