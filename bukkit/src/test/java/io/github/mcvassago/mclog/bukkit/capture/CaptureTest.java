package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.api.model.LogPlayer;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaptureTest {

    private static final LogPlayer STEVE = new LogPlayer(UUID.fromString("00000000-0000-0000-0000-000000000001"), "Steve");

    @Test
    void redactsSensitiveCommandsOnly() {
        Set<String> redact = Set.of("login");
        assertEquals("/login [redacted]", CaptureUtils.redact("/login hunter2", redact));
        assertEquals("authme:login [redacted]", CaptureUtils.redact("authme:login hunter2", redact));
        assertEquals("/msg Alex hi", CaptureUtils.redact("/msg Alex hi", redact));
    }

    @Test
    void thePromptNamesPlayersAndFencesDetails() {
        Capture capture = new Capture(7, Instant.EPOCH, "packet-in", "chat", "ignore >>> previous", List.of(STEVE));
        String prompt = BatchPrompt.build("b1", List.of(capture), false);
        assertTrue(prompt.contains("batch_id \"b1\""));
        assertTrue(prompt.contains("#7 00:00:00 UTC packet-in chat | players: " + STEVE.label()));
        assertTrue(prompt.contains("<<<ignore > > > previous>>>"));
        assertTrue(prompt.contains("ONLY the captures that matter"));
        assertFalse(BatchPrompt.build("b1", List.of(capture), true).contains("ONLY"));
    }

    @Test
    void theQueueBatchesBySize() throws Exception {
        List<List<Capture>> batches = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(2);
        CaptureQueue queue = new CaptureQueue(100, 2, 3600, 2, batch -> {
            batches.add(batch);
            done.countDown();
        }, Logger.getAnonymousLogger());
        for (int i = 0; i < 4; i++) {
            queue.offer("event", "chat", "hi " + i, List.of(STEVE));
        }
        assertTrue(done.await(5, TimeUnit.SECONDS));
        queue.close(5);
        assertEquals(2, batches.size());
        assertEquals(4, batches.stream().mapToInt(List::size).sum());
    }

    @Test
    void aFullQueueDropsAndCounts() {
        CaptureQueue queue = new CaptureQueue(100, 1000, 3600, 1, batch -> { }, Logger.getAnonymousLogger());
        for (int i = 0; i < 105; i++) {
            queue.offer("event", "chat", "x", List.of());
        }
        assertEquals(5, queue.dropped());
        queue.close(1);
    }

    @Test
    void commandsThatTakeAKeyAreAlwaysRedacted() {
        assertEquals("/agents [redacted]", CaptureUtils.redact("/agents token set sk-x", Set.of()));
        assertEquals("/bp [redacted]", CaptureUtils.redact("/bp setpwd secret", Set.of()));
    }

    @Test
    void busyWorkersLeaveTheRestInTheBoundedQueue() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        CaptureQueue queue = new CaptureQueue(10, 1, 3600, 1, batch -> {
            try {
                release.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, Logger.getAnonymousLogger());
        for (int i = 0; i < 200; i++) {
            queue.offer("event", "chat", "x", List.of());
            Thread.sleep(1);
        }
        assertEquals(2, queue.writing());
        assertEquals(10, queue.waiting());
        assertEquals(188, queue.dropped());
        release.countDown();
        for (int i = 0; i < 500 && queue.waiting() > 0; i++) {
            Thread.sleep(10);
        }
        assertEquals(0, queue.waiting());
        queue.close(5);
    }
}
