package io.github.mcvassago.mclog.common;

import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.common.log.PluginLog;
import io.github.mcvassago.mclog.api.storage.ILogStore;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks which changes reach the log, and that nothing secret does. */
class StoreLogEntriesTest {

    private final List<String> written = new ArrayList<>();
    private final ILogStore storage = PluginLog.to(this::write).observe(ILogStore.class, fake(), StoreLogEntries::describe);
    private Object answer;

    @Test
    void changesAreWrittenAndReadsAreNot() {
        answer = 4L;
        storage.prune(Instant.EPOCH);
        answer = null;
        storage.insert("SECRET");
        answer = List.of();
        storage.recent(5);

        assertEquals(String.join("\n",
            "entries.deleted {before=1970-01-01T00:00:00Z, count=4, result=done}"), String.join("\n", written));
    }

    /** A storage that answers every call with {@link #answer}. */
    private ILogStore fake() {
        return (ILogStore) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{ILogStore.class},
            (proxy, method, arguments) -> method.getReturnType() == CompletableFuture.class
                ? CompletableFuture.completedFuture(answer) : answer);
    }

    private void write(LogEntry entry) {
        written.add(entry.type() + " " + entry.attributes());
    }
}
