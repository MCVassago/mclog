package io.github.mcvassago.mclog.common.service;

import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.storage.ILogStore;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The daily deletion of old entries.
 */
class LogRetentionTest {

    @Test
    void deletesWhatIsOlderThanTheDaysAndSurvivesAFailure() {
        List<Object> asked = new ArrayList<>();
        ILogStore store = (ILogStore) Proxy.newProxyInstance(ILogStore.class.getClassLoader(),
                new Class<?>[]{ILogStore.class}, (proxy, method, arguments) -> {
                    asked.add(arguments[0]);
                    throw new LogException("down");
                });
        Logger logger = Logger.getAnonymousLogger();
        logger.setLevel(Level.OFF);
        try (LogRetention retention = new LogRetention(store, 30, logger)) {
            retention.run(Instant.parse("2026-12-31T00:00:00Z"));
        }
        assertEquals(List.of(Instant.parse("2026-12-01T00:00:00Z")), asked);
    }
}
