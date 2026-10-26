package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.UnaryOperator;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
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
        String prompt = BatchWriter.prompt("b1", List.of(capture), false);
        assertTrue(prompt.contains("batch_id \"b1\""));
        assertTrue(prompt.contains("#7 00:00:00 UTC packet-in chat | players: " + STEVE.label()));
        assertTrue(prompt.contains("<<<ignore > > > previous>>>"));
        assertTrue(prompt.contains("ONLY the captures that matter"));
        assertFalse(BatchWriter.prompt("b1", List.of(capture), true).contains("ONLY"));
    }

    record FakePacket(String command, Optional<Integer> count, Object skipped) {
    }

    @Test
    void describesPacketFields() {
        UnaryOperator<String> redactor = command -> CaptureUtils.redact(command, Set.of("login"));
        String text = PacketCapture.describe(new FakePacket("login secret", Optional.of(3), new Object()), redactor);
        assertEquals("command=login [redacted], count=3", text);
    }

    static final class Holder {
        private final Channel channel = new EmbeddedChannel();
    }

    @Test
    void findsAChannelByType() {
        Holder holder = new Holder();
        Optional<Channel> found = PacketCapture.findChannel(holder);
        assertSame(holder.channel, found.orElseThrow());
        assertTrue(PacketCapture.findChannel(new Object()).isEmpty());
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
}
