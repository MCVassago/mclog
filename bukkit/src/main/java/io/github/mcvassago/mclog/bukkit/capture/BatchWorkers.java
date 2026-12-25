package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.common.concurrent.DaemonThreads;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The fixed pool of threads that hand batches to the writer, several at once,
 * never on a server thread.
 */
final class BatchWorkers {

    /**
     * Batches being written now.
     */
    private final AtomicInteger writing = new AtomicInteger();

    /**
     * Writes one batch; runs on a worker.
     */
    private final Consumer<List<Capture>> writer;

    /**
     * Runs after every batch.
     */
    private final Runnable finished;

    /**
     * The most batches running and waiting.
     */
    private final int limit;

    /**
     * The plugin logger.
     */
    private final Logger logger;

    /**
     * The pool.
     */
    private final ExecutorService pool;

    /**
     * Builds and starts the workers.
     *
     * @param workers Batches written at the same time.
     * @param writer  Writes one batch; called on a worker thread.
     * @param finished Runs after every batch, when there is room for another.
     * @param logger  The plugin logger.
     */
    BatchWorkers(int workers, Consumer<List<Capture>> writer, Runnable finished, Logger logger) {
        this.finished = finished;
        // One waiting batch per worker keeps every worker busy.
        this.limit = workers * 2;
        this.writer = writer;
        this.logger = logger;
        this.pool = Executors.newFixedThreadPool(workers, DaemonThreads.named("MCLog-writer"));
    }

    /**
     * Hands one batch to a worker.
     *
     * @param batch The captures, oldest first.
     * @return False when the workers are stopped and the batch was not taken.
     */
    boolean submit(List<Capture> batch) {
        if (this.pool.isShutdown()) {
            return false;
        }
        this.writing.incrementAndGet();
        try {
            this.pool.execute(() -> {
                try {
                    this.writer.accept(batch);
                } catch (RuntimeException e) {
                    this.logger.log(Level.WARNING, "MCLog could not write a batch of " + batch.size()
                            + " capture(s).", e);
                } finally {
                    this.writing.decrementAndGet();
                    this.finished.run();
                }
            });
            return true;
        } catch (RejectedExecutionException e) {
            this.writing.decrementAndGet();
            return false;
        }
    }

    /** {@return whether every worker is busy and has its next batch waiting} */
    boolean full() {
        return this.writing.get() >= this.limit;
    }

    /**
     * Counts the batches being written.
     *
     * @return The count.
     */
    int writing() {
        return this.writing.get();
    }

    /**
     * Stops taking batches and gives the running ones a bounded time.
     *
     * @param seconds The longest to wait.
     */
    void close(int seconds) {
        this.pool.shutdown();
        try {
            if (!this.pool.awaitTermination(seconds, TimeUnit.SECONDS)) {
                this.pool.shutdownNow();
                this.logger.warning("MCLog stopped before every capture was written.");
            }
        } catch (InterruptedException e) {
            this.pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
