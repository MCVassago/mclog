package io.github.mcvassago.mclog.bukkit.capture.network;

import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.mclogtest.ClientboundPlayerChatPacket;
import net.minecraft.mclogtest.ClientboundSystemChatPacket;
import net.minecraft.mclogtest.ServerboundChatCommandPacket;
import net.minecraft.mclogtest.ServerboundSignUpdatePacket;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.UnaryOperator;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkCaptureTest {

    private static final LogPlayer STEVE = new LogPlayer(UUID.fromString("00000000-0000-0000-0000-000000000001"), "Steve");

    private static final LogConfig.PacketFilter ALL = new LogConfig.PacketFilter(List.of(), List.of());

    record FakePacket(String command, Optional<Integer> count, Object skipped) {
    }

    @Test
    void describesPacketFields() {
        UnaryOperator<String> redactor = command -> CaptureUtils.redact(command, Set.of("login"));
        String text = PacketDescriber.describe(new FakePacket("login secret", Optional.of(3), new Object()), redactor);
        assertEquals("command=login [redacted], count=3", text);
    }

    static final class Holder {
        private final Channel channel = new EmbeddedChannel();
    }

    @Test
    void findsAChannelByType() {
        Holder holder = new Holder();
        Optional<Channel> found = ChannelFinder.findChannel(holder);
        assertSame(holder.channel, found.orElseThrow());
        assertTrue(ChannelFinder.findChannel(new Object()).isEmpty());
    }

    @Test
    void onePipelineEntryCapturesBothDirectionsAndPassesEveryPacketOn() throws Exception {
        List<Capture> captured = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(2);
        CaptureQueue queue = new CaptureQueue(100, 1, 3600, 1, batch -> {
            captured.addAll(batch);
            batch.forEach(capture -> done.countDown());
        }, Logger.getAnonymousLogger());
        EmbeddedChannel channel = new EmbeddedChannel();
        channel.pipeline().addLast(NetworkInjector.HANDLER, new PacketHandler(
                new IncomingPacketHandler(queue, ALL, Set.of("login"), STEVE),
                new OutgoingPacketHandler(queue, ALL, STEVE)));

        ServerboundChatCommandPacket in = new ServerboundChatCommandPacket("login hunter2");
        ClientboundSystemChatPacket out = new ClientboundSystemChatPacket("login successful");
        Object plain = "not a packet";
        channel.writeInbound(in, plain);
        channel.writeOutbound(out, plain);

        assertSame(in, channel.readInbound());
        assertSame(plain, channel.readInbound());
        assertSame(out, channel.readOutbound());
        assertSame(plain, channel.readOutbound());
        assertNotNull(channel.pipeline().get(NetworkInjector.HANDLER));
        assertEquals(1, channel.pipeline().names().stream().filter(n -> n.startsWith("mclog")).count());

        assertTrue(done.await(5, TimeUnit.SECONDS));
        queue.close(5);
        assertEquals(2, captured.size());
        Capture first = captured.stream().filter(c -> "packet-in".equals(c.source())).findFirst().orElseThrow();
        assertEquals("ServerboundChatCommandPacket", first.type());
        assertEquals("command=login [redacted]", first.details());
        assertEquals(List.of(STEVE), first.players());
        Capture second = captured.stream().filter(c -> "packet-out".equals(c.source())).findFirst().orElseThrow();
        assertEquals("ClientboundSystemChatPacket", second.type());
        assertEquals("content=login successful", second.details());
    }

    @Test
    void readsTheTextOfSignsAndSignedChat() {
        assertEquals("lines=[bad; word]", PacketDescriber.describe(
                new ServerboundSignUpdatePacket(new String[]{"bad", "word"}), UnaryOperator.identity()));
        assertEquals("body=content=hello", PacketDescriber.describe(
                new ClientboundPlayerChatPacket(new ClientboundPlayerChatPacket.Body("hello")),
                UnaryOperator.identity()));
    }

    @Test
    void aFloodOfPacketsIsLimitedPerPlayer() {
        AtomicLong nanos = new AtomicLong();
        PacketRate rate = new PacketRate(nanos::get);
        for (int i = 0; i < 20; i++) {
            assertTrue(rate.take());
        }
        assertFalse(rate.take());
        nanos.addAndGet(200_000_000L);
        assertTrue(rate.take());
        assertFalse(rate.take());
    }
}
