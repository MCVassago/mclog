package io.github.mcvassago.mclog.api.storage;

import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.api.model.LogMatch;

import java.time.Instant;
import java.util.List;

/**
 * The log database: the {@code logs} table and its {@code log_embeddings}.
 *
 * <pre>
 * logs           (id, contents, created_at)
 * log_embeddings (log_id, model_name, embedding)  PRIMARY KEY (log_id, model_name)
 * </pre>
 *
 * <p>Every method blocks on the database, so it is called from a background
 * thread and never from a server thread. Implementations are thread safe.
 * Failures are thrown as {@link io.github.mcvassago.mclog.api.LogException}.</p>
 */
public interface ILogStore extends AutoCloseable {

    /**
     * Gets the backend's name, such as {@code sqlite}.
     *
     * @return The name.
     */
    String backend();

    /**
     * Gets the embedding size the backend's column requires.
     *
     * @return The number of dimensions, or 0 when any size is stored.
     */
    int dimensions();

    /**
     * Creates the tables and index when they do not exist.
     */
    void initialize();

    /**
     * Stores one entry.
     *
     * @param contents The entry's text.
     * @return The stored row.
     */
    LogEntry insert(String contents);

    /**
     * Stores, or replaces, an entry's embedding for one model.
     *
     * @param logId     The entry's id.
     * @param modelName The model, {@code {platform}/{model}} lower-cased.
     * @param embedding The vector.
     */
    void insertEmbedding(long logId, String modelName, float[] embedding);

    /**
     * Gets the newest entries.
     *
     * @param limit The most entries to return.
     * @return The entries, newest first.
     */
    List<LogEntry> recent(int limit);

    /**
     * Finds the entries whose embedding by one model is closest to a query
     * vector.
     *
     * @param modelName The model the query was embedded with.
     * @param query     The query vector.
     * @param limit     The most matches to return.
     * @return The matches, closest first.
     */
    List<LogMatch> search(String modelName, float[] query, int limit);

    /**
     * Counts the stored entries.
     *
     * @return The number of rows in {@code logs}.
     */
    long count();

    /**
     * Deletes old entries with their embeddings.
     *
     * @param before Every entry stored before this time is deleted.
     * @return How many entries were deleted.
     */
    long prune(Instant before);

    /**
     * Releases the connections; the store is not used afterwards.
     */
    @Override
    void close();
}
