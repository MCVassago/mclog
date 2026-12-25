package io.github.mcvassago.mclog.bukkit.capture.network;

import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Captures the packets the server and every plugin send one player
 * ({@code packet-out}), including messages that never pass through a Bukkit
 * event.
 *
 * <p>Runs on Netty's threads: it only reads the packet, never changes or
 * holds it, and always passes it on.</p>
 */
public final class OutgoingPacketHandler extends ChannelOutboundHandlerAdapter {

    /**
     * The capture source.
     */
    private static final String SOURCE = "packet-out";

    /**
     * Where captures go.
     */
    private final CaptureQueue queue;

    /**
     * Which outgoing packets are captured.
     */
    private final LogConfig.PacketFilter filter;

    /**
     * The player whose channel this is.
     */
    private final LogPlayer player;

    /**
     * Limits what is captured.
     */
    private final PacketRate rate = new PacketRate();

    /**
     * Builds the handler.
     *
     * @param queue  Where captures go.
     * @param filter Which outgoing packets are captured.
     * @param player The player whose channel this is.
     */
    public OutgoingPacketHandler(CaptureQueue queue, LogConfig.PacketFilter filter, LogPlayer player) {
        this.queue = queue;
        this.filter = filter;
        this.player = player;
    }

    @Override
    public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) throws Exception {
        capture(message);
        super.write(context, message, promise);
    }

    /**
     * Queues a packet when the filter selects it. Never throws.
     *
     * @param message The packet.
     */
    private void capture(Object message) {
        try {
            if (!PacketDescriber.isPacket(message)) {
                return;
            }
            String name = message.getClass().getSimpleName();
            if (!this.filter.matches(name)) {
                return;
            }
            if (!this.rate.take()) {
                this.queue.drop();
                return;
            }
            // Outgoing text is never redacted: it would hide messages such as "Login successful".
            this.queue.offer(SOURCE, name, PacketDescriber.describe(message, UnaryOperator.identity()),
                    List.of(this.player));
        } catch (RuntimeException | LinkageError e) {
            // Capture is best effort; the packet always goes through.
        }
    }
}
