package io.github.mcvassago.mclog.bukkit.capture;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Logs each kind of warning at most once per gap, so a lasting fault — no
 * key, an unreachable database — does not flood the console batch after
 * batch.
 */
final class WarningThrottle {

    /**
     * The shortest gap between two identical warnings.
     */
    private static final long WARNING_GAP_MILLIS = TimeUnit.MINUTES.toMillis(5);

    /**
     * When each warning was last logged.
     */
    private final Map<String, Long> warned = new ConcurrentHashMap<>();

    /**
     * The plugin logger.
     */
    private final Logger logger;

    /**
     * Builds the throttle.
     *
     * @param logger The plugin logger.
     */
    WarningThrottle(Logger logger) {
        this.logger = logger;
    }

    /**
     * Logs a warning at most once per {@link #WARNING_GAP_MILLIS} per key.
     *
     * @param key     The warning's kind.
     * @param message The warning.
     */
    void warn(String key, String message) {
        long now = System.currentTimeMillis();
        Long last = this.warned.get(key);
        if (last == null || now - last >= WARNING_GAP_MILLIS) {
            this.warned.put(key, now);
            this.logger.warning(message);
        }
    }
}
