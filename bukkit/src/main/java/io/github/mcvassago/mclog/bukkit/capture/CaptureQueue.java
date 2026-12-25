package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.common.concurrent.DaemonThreads;
import io.github.mcvassago.mclog.common.format.Contents;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * The bounded queue every capture goes into, and the flusher that cuts it
 * into batches.
 *
 * <p>{@link #offer} never blocks and never touches the server: it is called
 * from server threads, region threads and Netty threads alike. A flusher
 * thread cuts the queue into batches, by size or after a delay, and hands
 * each to {@link BatchWorkers}, so several batches are written at once
 * without ever running on a server thread.</p>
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
     * Captures dropped because the queue was full or a player sent too many packets.
     */
    private final AtomicLong dropped = new AtomicLong();

    /**
     * Captures per batch.
     */
    private final int batchSize;

    /**
     * Cuts batches.
     */
    private final ScheduledExecutorService flusher;

    /**
     * Writes batches.
     */
    private final BatchWorkers workers;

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
        this.flusher = Executors.newSingleThreadScheduledExecutor(DaemonThreads.named("MCLog-flush"));
        this.workers = new BatchWorkers(workers, writer, this::flushSoon, logger);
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
                Contents.clean(details), players);
        if (!this.queue.offer(capture)) {
            drop();
            return;
        }
        if (this.queue.size() >= this.batchSize) {
            flushSoon();
        }
    }

    /**
     * Counts a capture that was not taken.
     */
    public void drop() {
        this.dropped.incrementAndGet();
    }

    /**
     * Cuts full batches on the flusher's thread.
     */
    private void flushSoon() {
        try {
            this.flusher.execute(this::flushFull);
        } catch (RejectedExecutionException e) {
            // The queue is closing; close() hands the rest over.
        }
    }

    /**
     * Hands every full batch to the workers, as long as they have room: what
     * they cannot take stays in the bounded queue.
     */
    private void flushFull() {
        while (this.queue.size() >= this.batchSize) {
            if (this.workers.full() || !submit()) {
                return;
            }
        }
    }

    /**
     * Hands everything waiting to the workers.
     */
    private void flushAll() {
        while (!this.queue.isEmpty()) {
            if (this.workers.full() || !submit()) {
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
        return !batch.isEmpty() && this.workers.submit(batch);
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
     * Counts the dropped captures: the queue was full, or a player sent too many packets.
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
        return this.workers.writing();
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
        this.workers.close(seconds);
    }

    /**
     * Stops at once, with a short grace period.
     */
    @Override
    public void close() {
        close(10);
    }
}
