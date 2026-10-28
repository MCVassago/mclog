package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.common.format.Contents;
import io.github.mcvassago.mclog.common.service.EmbeddingTarget;
import io.github.mcvassago.mclog.common.service.LogService;
import io.github.mcvassago.mclog.tools.LogToolPort;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Writes captures into the log as plain entries, without the agent: what the
 * agent left out in mode {@code all}, or the whole batch when it cannot be
 * reached.
 */
final class PlainEntryWriter {

    /**
     * The tools' view of the server, which carries the log service.
     */
    private final LogToolPort port;

    /**
     * Where storage problems are reported.
     */
    private final WarningThrottle warnings;

    /**
     * Entries written plainly.
     */
    private final AtomicLong written = new AtomicLong();

    /**
     * Builds the writer.
     *
     * @param port     The tools' view of the server.
     * @param warnings Where storage problems are reported.
     */
    PlainEntryWriter(LogToolPort port, WarningThrottle warnings) {
        this.port = port;
        this.warnings = warnings;
    }

    /**
     * Writes one plain entry per capture, stopping at the first that cannot
     * be stored.
     *
     * @param captures The captures.
     */
    void write(List<Capture> captures) {
        LogService logs = this.port.logs();
        EmbeddingTarget embedding = this.port.embeddingTarget();
        for (Capture capture : captures) {
            try {
                LogService.WriteResult result = logs.write(Contents.plain(capture), embedding);
                this.written.incrementAndGet();
                result.embeddingError().ifPresent(error -> this.warnings.warn("embed",
                        "MCLog stored an entry without its embedding: " + error));
            } catch (LogException e) {
                this.warnings.warn("store", "MCLog could not store a log entry: " + e.getMessage());
                return;
            }
        }
    }

    /**
     * Counts the entries written plainly.
     *
     * @return The count since enable.
     */
    long written() {
        return this.written.get();
    }
}
