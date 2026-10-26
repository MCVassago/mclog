package io.github.mcvassago.mclog.bukkit.capture.network;

import io.netty.channel.CombinedChannelDuplexHandler;

/**
 * The one pipeline entry MCLog adds to a player's channel: the incoming and
 * outgoing handlers joined, so the channel carries a single
 * {@link NetworkInjector#HANDLER} entry as before the split.
 */
public final class PacketHandler extends CombinedChannelDuplexHandler<IncomingPacketHandler, OutgoingPacketHandler> {

    /**
     * Joins the two directions.
     *
     * @param incoming Captures what the player sends.
     * @param outgoing Captures what the player is sent.
     */
    public PacketHandler(IncomingPacketHandler incoming, OutgoingPacketHandler outgoing) {
        super(incoming, outgoing);
    }
}
