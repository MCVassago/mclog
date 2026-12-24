package io.github.mcvassago.mclog.api.model;

import java.util.Optional;

/**
 * The outcome of writing a log entry.
 *
 * @param entry          The stored entry.
 * @param embeddingError Why it has no embedding, so a search does not find it, or empty when it has one.
 */
public record WriteResult(LogEntry entry, Optional<String> embeddingError) {
}
