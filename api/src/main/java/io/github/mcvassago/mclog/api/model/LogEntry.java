package io.github.mcvassago.mclog.api.model;

import java.time.Instant;

/**
 * One row of the {@code logs} table.
 *
 * @param id        The generated id.
 * @param contents  The entry as the agent wrote it, naming every involved player
 *                  by name and UUID.
 * @param createdAt When the entry was stored.
 */
public record LogEntry(long id, String contents, Instant createdAt) {
}
