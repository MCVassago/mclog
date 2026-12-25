package io.github.mcvassago.mclog.bukkit.capture.network;

import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Captures the packets one player sends ({@code packet-in}).
 *
 * <p>Runs on Netty's threads: it only reads the packet, never changes or
 * holds it, and always passes it on.</p>
 */
public final class IncomingPacketHandler extends ChannelInboundHandlerAdapter {

    /**
     * The capture source.
     */
    private static final String SOURCE = "packet-in";

    /**
     * Where captures go.
     */
    private final CaptureQueue queue;

    /**
     * Which incoming packets are captured.
     */
    private final LogConfig.PacketFilter filter;

    /**
     * Hides sensitive command arguments.
     */
    private final UnaryOperator<String> redactor;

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
     * @param filter Which incoming packets are captured.
     * @param redact Commands whose arguments are never logged, lower-cased.
     * @param player The player whose channel this is.
     */
    public IncomingPacketHandler(CaptureQueue queue, LogConfig.PacketFilter filter, Set<String> redact,
                                 LogPlayer player) {
        this.queue = queue;
        this.filter = filter;
        this.redactor = command -> CaptureUtils.redact(command, redact);
        this.player = player;
    }

    @Override
    public void channelRead(ChannelHandlerContext context, Object message) throws Exception {
        capture(message);
        super.channelRead(context, message);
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
            // Only what a player typed as a command can hold a password;
            // redacting other text would hide messages such as "Login successful".
            boolean command = name.toLowerCase(Locale.ROOT).contains("command");
            this.queue.offer(SOURCE, name, PacketDescriber.describe(message,
                    command ? this.redactor : UnaryOperator.identity()), List.of(this.player));
        } catch (RuntimeException | LinkageError e) {
            // Capture is best effort; the packet always goes through.
        }
    }
}
