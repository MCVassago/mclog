package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.common.format.Contents;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The bounded queue every capture goes into, and the threads that drain it.
 *
 * <p>{@link #offer} never blocks and never touches the server: it is called
 * from server threads, region threads and Netty threads alike. A flusher
 * thread cuts the queue into batches, by size or after a delay, and a fixed
 * pool of workers hands each batch to the writer, so several batches are
 * written at once without ever running on a server thread.</p>
 */
public final class CaptureQueue implements AutoCloseable {

    /**
     * The waiting captures.
     */
    private final BlockingQueue<Capture> queue;

    /**
     * The next capture number.
     */
    private final AtomicLong ids = new AtomicLong();

    /**
     * Captures dropped because the queue was full.
     */
    private final AtomicLong dropped = new AtomicLong();

    /**
     * Batches being written now.
     */
    private final AtomicInteger writing = new AtomicInteger();

    /**
     * Captures per batch.
     */
    private final int batchSize;

    /**
     * Writes one batch; runs on a worker.
     */
    private final Consumer<List<Capture>> writer;

    /**
     * The plugin logger.
     */
    private final Logger logger;

    /**
     * Cuts batches.
     */
    private final ScheduledExecutorService flusher;

    /**
     * Writes batches.
     */
    private final ExecutorService workers;

    /**
     * Builds and starts the queue.
     *
     * @param capacity     The most captures waiting.
     * @param batchSize    Captures per batch.
     * @param flushSeconds The longest a capture waits for its batch.
     * @param workers      Batches written at the same time.
     * @param writer       Writes one batch; called on a worker thread.
     * @param logger       The plugin logger.
     */
    public CaptureQueue(int capacity, int batchSize, int flushSeconds, int workers,
                        Consumer<List<Capture>> writer, Logger logger) {
        this.queue = new ArrayBlockingQueue<>(capacity);
        this.batchSize = batchSize;
        this.writer = writer;
        this.logger = logger;
        this.flusher = Executors.newSingleThreadScheduledExecutor(threads("MCLog-flush"));
        this.workers = Executors.newFixedThreadPool(workers, threads("MCLog-writer"));
        this.flusher.scheduleWithFixedDelay(this::flushAll, flushSeconds, flushSeconds, TimeUnit.SECONDS);
    }

    /**
     * Queues a capture; drops it when the queue is full.
     *
     * @param source  Where it came from, such as {@code event} or {@code packet-in}.
     * @param type    What it is, such as {@code chat}.
     * @param details What happened.
     * @param players Every player involved.
     */
    public void offer(String source, String type, String details, List<LogPlayer> players) {
        Capture capture = new Capture(this.ids.incrementAndGet(), Instant.now(), source, type,
                Contents.truncate(details), players);
        if (!this.queue.offer(capture)) {
            this.dropped.incrementAndGet();
            return;
        }
        if (this.queue.size() >= this.batchSize) {
            this.flusher.execute(this::flushFull);
        }
    }

    /**
     * Hands every full batch to the workers.
     */
    private void flushFull() {
        while (this.queue.size() >= this.batchSize) {
            if (!submit()) {
                return;
            }
        }
    }

    /**
     * Hands everything waiting to the workers.
     */
    private void flushAll() {
        while (!this.queue.isEmpty()) {
            if (!submit()) {
                return;
            }
        }
    }

    /**
     * Takes one batch off the queue and hands it to a worker.
     *
     * @return False when there was nothing to take or the workers are stopped.
     */
    private boolean submit() {
        List<Capture> batch = new ArrayList<>(this.batchSize);
        this.queue.drainTo(batch, this.batchSize);
        if (batch.isEmpty() || this.workers.isShutdown()) {
            return false;
        }
        this.writing.incrementAndGet();
        try {
            this.workers.execute(() -> {
                try {
                    this.writer.accept(batch);
                } catch (RuntimeException e) {
                    this.logger.log(Level.WARNING, "MCLog could not write a batch of " + batch.size()
                            + " capture(s).", e);
                } finally {
                    this.writing.decrementAndGet();
                }
            });
            return true;
        } catch (RejectedExecutionException e) {
            this.writing.decrementAndGet();
            return false;
        }
    }

    /**
     * Counts the waiting captures.
     *
     * @return The queue length.
     */
    public int waiting() {
        return this.queue.size();
    }

    /**
     * Counts the captures dropped because the queue was full.
     *
     * @return The count since enable.
     */
    public long dropped() {
        return this.dropped.get();
    }

    /**
     * Counts the batches being written.
     *
     * @return The count.
     */
    public int writing() {
        return this.writing.get();
    }

    /**
     * Writes what is waiting and stops, giving the workers a bounded time.
     *
     * @param seconds The longest to wait for the workers.
     */
    public void close(int seconds) {
        this.flusher.shutdown();
        try {
            this.flusher.awaitTermination(seconds, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        while (!this.queue.isEmpty() && submit()) {
            // Hand the rest over before the workers stop taking new batches.
        }
        this.workers.shutdown();
        try {
            if (!this.workers.awaitTermination(seconds, TimeUnit.SECONDS)) {
                this.workers.shutdownNow();
                this.logger.warning("MCLog stopped before every capture was written.");
            }
        } catch (InterruptedException e) {
            this.workers.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Stops at once, with a short grace period.
     */
    @Override
    public void close() {
        close(10);
    }

    /**
     * Names the threads, as daemons so they never hold the server open.
     *
     * @param prefix The name prefix.
     * @return The factory.
     */
    private static ThreadFactory threads(String prefix) {
        AtomicInteger count = new AtomicInteger();
        return runnable -> {
            Thread thread = new Thread(runnable, prefix + "-" + count.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
