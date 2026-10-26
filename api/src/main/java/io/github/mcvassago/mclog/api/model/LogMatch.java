package io.github.mcvassago.mclog.api.model;

/**
 * A log entry found by a vector search, with how close it is to the query.
 *
 * @param entry      The entry.
 * @param similarity The cosine similarity to the query, from -1 to 1; higher is closer.
 */
public record LogMatch(LogEntry entry, double similarity) {
}
