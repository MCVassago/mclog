package io.github.mcvassago.mclog.common.concurrent;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Names MCLog's own threads and makes them daemons, so they never hold the
 * server open.
 */
public final class DaemonThreads {

    /**
     * Prevents instantiation: this class is a holder of static factories.
     */
    private DaemonThreads() {
    }

    /**
     * Builds a factory of daemon threads named {@code {prefix}-1},
     * {@code {prefix}-2} and so on.
     *
     * @param prefix The name prefix.
     * @return The factory.
     */
    public static ThreadFactory named(String prefix) {
        AtomicInteger count = new AtomicInteger();
        return runnable -> {
            Thread thread = new Thread(runnable, prefix + "-" + count.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
