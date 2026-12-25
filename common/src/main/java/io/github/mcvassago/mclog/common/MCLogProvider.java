package io.github.mcvassago.mclog.common;

import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.api.model.WriteResult;
import io.github.mcvassago.mclog.api.storage.ILogStore;
import io.github.mcvassago.mclog.common.service.EmbeddingTarget;
import io.github.mcvassago.mclog.common.service.LogService;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * The whole API of MCLog.
 *
 * <p>MCLog registers it with Bukkit's services manager while its database is open, so a plugin that
 * soft-depends on MCLog reaches it with
 * {@code Bukkit.getServicesManager().load(MCLogProvider.class)}. {@code /mclog reload} replaces it:
 * look it up at every use and never keep it. A replaced provider throws a
 * {@code RejectedExecutionException}.</p>
 *
 * <p>Every function that returns a future runs on MCLog's database threads, so it may be called on
 * any thread, including a game thread. The future completes on such a thread: go back to a game
 * thread before touching the server, and never call {@code join()} or {@code get()} on a game thread.
 * A failed future carries the {@code LogException} or other error as its cause.</p>
 */
public final class MCLogProvider {

    private final LogService logs;
    private final ILogStore store;
    private final Supplier<EmbeddingTarget> embedding;
    private final Executor runner;

    /**
     * @param logs      Writes and searches entries with their embeddings.
     * @param store     The log database.
     * @param embedding The embedding service, model and key, asked at every write and search.
     * @param runner    The threads the database work runs on.
     */
    public MCLogProvider(LogService logs, ILogStore store, Supplier<EmbeddingTarget> embedding, Executor runner) {
        this.logs = Objects.requireNonNull(logs, "logs");
        this.store = Objects.requireNonNull(store, "store");
        this.embedding = Objects.requireNonNull(embedding, "embedding");
        this.runner = Objects.requireNonNull(runner, "runner");
    }

    /**
     * Stores one entry and its embedding. Name every player involved as {@code Name (uuid)}, so a
     * search for either finds the entry.
     *
     * @param contents The entry's text; surrounding space is removed.
     * @return A future holding the stored entry. When only the embedding failed, the entry is stored
     *         and the result says why. It fails when the text is null or blank, or the entry could not
     *         be stored.
     */
    public CompletableFuture<WriteResult> write(String contents) {
        return CompletableFuture.supplyAsync(() -> logs.write(contents, embedding), runner);
    }

    /**
     * Stores one entry without an embedding, so it needs no AI service. {@link #recent} shows it,
     * {@link #search} never finds it.
     *
     * @param contents The entry's text; surrounding space is removed.
     * @return A future holding the stored entry. It fails when the text is null or blank, or the
     *         entry could not be stored.
     */
    public CompletableFuture<LogEntry> store(String contents) {
        return CompletableFuture.supplyAsync(() -> logs.store(contents), runner);
    }

    /**
     * Finds the entries closest in meaning to a query. Each call asks the embedding service once.
     * Only entries embedded with the current model are found.
     *
     * @param query What to look for, in plain words.
     * @param limit The most to return; kept between 1 and 100.
     * @return A future holding the matches, closest first. It fails when the query is null or blank,
     *         or the embedding service or database failed.
     */
    public CompletableFuture<List<LogMatch>> search(String query, int limit) {
        return CompletableFuture.supplyAsync(() -> logs.search(query, embedding.get(), ReadLimit.clamp(limit)), runner);
    }

    /**
     * Reads the newest entries.
     *
     * @param limit The most to return; kept between 1 and 100.
     * @return A future holding the entries, newest first. It fails when the read did.
     */
    public CompletableFuture<List<LogEntry>> recent(int limit) {
        return CompletableFuture.supplyAsync(() -> store.recent(ReadLimit.clamp(limit)), runner);
    }

    /**
     * Counts the stored entries.
     *
     * @return A future holding the count. It fails when the read did.
     */
    public CompletableFuture<Long> count() {
        return CompletableFuture.supplyAsync(store::count, runner);
    }

    /**
     * Names the database in use. Never blocks.
     *
     * @return {@code sqlite}, {@code postgresql} or {@code central}.
     */
    public String backend() {
        return store.backend();
    }

    /**
     * Names the model entries are embedded and searched with now. Never blocks.
     *
     * @return The model as configured, which should be {@code {platform}/{model}}.
     */
    public String embeddingModel() {
        return embedding.get().model();
    }
}
