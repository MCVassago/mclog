package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.common.MCLogProvider;
import io.github.mcvassago.mclog.common.format.Contents;
import io.github.mcvassago.mclog.tools.LogToolPort;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;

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
     * Writes one plain entry per capture. After the first failed embedding the
     * rest is stored without one, so an AI service that is down never holds up
     * the log.
     *
     * @param captures The captures.
     * @param hurry    True while MCLog stops: nothing is embedded then.
     */
    void write(List<Capture> captures, BooleanSupplier hurry) {
        MCLogProvider log = this.port.log();
        boolean embed = true;
        for (Capture capture : captures) {
            try {
                // A batch worker thread, so waiting is fine and keeps the entries in order.
                if (embed && !hurry.getAsBoolean()) {
                    Optional<String> error = log.write(Contents.plain(capture)).join().embeddingError();
                    embed = error.isEmpty();
                    error.ifPresent(why -> this.warnings.warn("embed",
                            "MCLog stored entries without their embedding: " + why));
                } else {
                    log.store(Contents.plain(capture)).join();
                }
                this.written.incrementAndGet();
            } catch (CompletionException | RejectedExecutionException e) {
                Throwable cause = (e.getCause() != null) ? e.getCause() : e;
                this.warnings.warn("store", "MCLog could not store a log entry: " + cause.getMessage());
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
