package io.github.mcvassago.mclog.common;

/** How many entries one read may return. */
final class ReadLimit {

    /** The most entries one read returns. */
    static final int MAX = 100;

    private ReadLimit() {
    }

    /**
     * Keeps a read limit between 1 and {@value #MAX}.
     *
     * @param limit The requested limit.
     * @return The limit used.
     */
    static int clamp(int limit) {
        return Math.clamp(limit, 1, MAX);
    }
}
