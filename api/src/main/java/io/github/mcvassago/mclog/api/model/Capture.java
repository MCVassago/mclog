package io.github.mcvassago.mclog.api.model;

import java.time.Instant;
import java.util.List;

/**
 * One thing that happened on the server, captured before the agent writes it
 * up: an event, a command, or a packet in either direction.
 *
 * @param id        The capture's number within the running server, used to
 *                  refer to it while the agent works on it.
 * @param time      When it happened.
 * @param source    What produced it: {@code event}, {@code command},
 *                  {@code packet_in} (client to server) or {@code packet_out}
 *                  (server to client).
 * @param type      The event, command or packet type, such as
 *                  {@code PlayerJoinEvent} or {@code ClientboundSystemChatPacket}.
 * @param details   What happened, in plain text.
 * @param players   Every player involved, in order of relevance.
 */
public record Capture(long id, Instant time, String source, String type, String details, List<LogPlayer> players) {

    /**
     * Copies the player list so the capture cannot change.
     */
    public Capture {
        players = (players == null) ? List.of() : List.copyOf(players);
        details = (details == null) ? "" : details;
    }
}
