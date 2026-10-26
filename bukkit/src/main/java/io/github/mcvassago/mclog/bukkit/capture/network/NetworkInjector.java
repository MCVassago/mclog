package io.github.mcvassago.mclog.bukkit.capture.network;

import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * Adds MCLog's handler to each player's Netty channel, just before
 * Minecraft's own {@code packet_handler}, and removes it again.
 *
 * <p>The channel is found by {@link ChannelFinder}. When it cannot be found
 * the player is simply not packet-captured, and one warning is logged.</p>
 */
public final class NetworkInjector {

    /**
     * The handler's name in the pipeline.
     */
    public static final String HANDLER = "mclog_capture";

    /**
     * The handler Minecraft reads packets in, which MCLog's sits before.
     */
    private static final String PACKET_HANDLER = "packet_handler";

    /**
     * Builds a fresh handler for one player's channel.
     */
    private final Function<LogPlayer, ChannelHandler> handlers;

    /**
     * The plugin logger.
     */
    private final Logger logger;

    /**
     * The channel of each injected player.
     */
    private final Map<UUID, Channel> channels = new ConcurrentHashMap<>();

    /**
     * True once a failed lookup was logged.
     */
    private volatile boolean warned;

    /**
     * Builds the injector.
     *
     * @param handlers Builds a fresh handler for one player's channel.
     * @param logger   The plugin logger.
     */
    public NetworkInjector(Function<LogPlayer, ChannelHandler> handlers, Logger logger) {
        this.handlers = handlers;
        this.logger = logger;
    }

    /**
     * Adds the handler to a player's channel. Call it where the player may be
     * touched: the join event, or the player's own thread.
     *
     * @param player The player.
     */
    public void inject(Player player) {
        LogPlayer who = CaptureUtils.of(player);
        Optional<Channel> found = ChannelFinder.channelOf(player);
        if (found.isEmpty()) {
            if (!this.warned) {
                this.warned = true;
                this.logger.warning("MCLog could not find the network channel of " + player.getName()
                        + "; packets are not captured on this server build.");
            }
            return;
        }
        Channel channel = found.get();
        this.channels.put(who.uuid(), channel);
        channel.eventLoop().execute(() -> {
            try {
                if (channel.pipeline().get(HANDLER) == null && channel.isOpen()) {
                    if (channel.pipeline().get(PACKET_HANDLER) != null) {
                        channel.pipeline().addBefore(PACKET_HANDLER, HANDLER, this.handlers.apply(who));
                    } else {
                        channel.pipeline().addLast(HANDLER, this.handlers.apply(who));
                    }
                }
            } catch (RuntimeException e) {
                this.logger.fine("MCLog could not add its packet handler for " + who.name() + ": " + e);
            }
        });
    }

    /**
     * Removes the handler from a player's channel.
     *
     * @param uuid The player.
     */
    public void eject(UUID uuid) {
        Channel channel = this.channels.remove(uuid);
        if (channel != null) {
            remove(channel);
        }
    }

    /**
     * Removes the handler from every channel.
     */
    public void close() {
        for (UUID uuid : List.copyOf(this.channels.keySet())) {
            eject(uuid);
        }
    }

    /**
     * Removes the handler from one channel, on its event loop.
     *
     * @param channel The channel.
     */
    private static void remove(Channel channel) {
        try {
            channel.eventLoop().execute(() -> {
                try {
                    if (channel.pipeline().get(HANDLER) != null) {
                        channel.pipeline().remove(HANDLER);
                    }
                } catch (RuntimeException e) {
                    // The channel closed first; nothing is left to remove.
                }
            });
        } catch (RuntimeException e) {
            // The event loop has shut down with the server.
        }
    }
}
