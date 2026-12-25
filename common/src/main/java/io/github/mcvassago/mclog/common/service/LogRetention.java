package io.github.mcvassago.mclog.common.service;

import io.github.mcvassago.mclog.api.storage.ILogStore;
import io.github.mcvassago.mclog.common.concurrent.DaemonThreads;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Deletes entries older than {@code database.retention_days}: shortly after
 * the start, and then once a day.
 */
public final class LogRetention implements AutoCloseable {

    private static final long DAY_MINUTES = Duration.ofDays(1).toMinutes();

    private final ILogStore store;
    private final int days;
    private final Logger logger;
    private final ScheduledExecutorService timer =
            Executors.newSingleThreadScheduledExecutor(DaemonThreads.named("MCLog-retention"));

    /**
     * Starts the daily run.
     *
     * @param store  The database.
     * @param days   How many days an entry is kept; 0 keeps everything.
     * @param logger The plugin logger.
     */
    public LogRetention(ILogStore store, int days, Logger logger) {
        this.store = store;
        this.days = days;
        this.logger = logger;
        if (days > 0) {
            this.timer.scheduleWithFixedDelay(() -> run(Instant.now()), 1, DAY_MINUTES, TimeUnit.MINUTES);
        }
    }

    /**
     * Deletes what is too old at a time.
     *
     * @param now The time.
     */
    void run(Instant now) {
        try {
            long deleted = this.store.prune(now.minus(Duration.ofDays(this.days)));
            if (deleted > 0) {
                this.logger.info("MCLog deleted " + deleted + " log entries older than " + this.days + " days.");
            }
        } catch (RuntimeException e) {
            // An exception that leaves here would end the daily run.
            this.logger.warning("MCLog could not delete old log entries: " + e.getMessage());
        }
    }

    /** Stops the daily run and lets a running one end, so the database can close. */
    @Override
    public void close() {
        this.timer.shutdown();
        try {
            this.timer.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
