package io.github.mcvassago.mclog.common;

import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.common.format.Contents;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentsTest {

    private static final LogPlayer STEVE = new LogPlayer(UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5"), "Steve");
    private static final LogPlayer ALEX = new LogPlayer(UUID.fromString("61699b2e-d327-4a01-9f1e-0ea8c3f06bc6"), "Alex");

    @Test
    void appendsOnlyPlayersTheTextDoesNotFullyName() {
        String text = "Steve (069a79f4-44e9-4726-a5be-fca90e38aaf5) attacked Alex.";
        String result = Contents.withPlayers(text, List.of(STEVE, ALEX, STEVE));
        assertEquals(text + "\nPlayers: Alex (61699b2e-d327-4a01-9f1e-0ea8c3f06bc6)", result);
        assertEquals(text, Contents.withPlayers(text, List.of(STEVE)));
    }

    @Test
    void plainEntriesNameEveryPlayer() {
        Capture capture = new Capture(7, Instant.parse("2026-10-26T12:00:00Z"), "packet_out",
                "ClientboundSystemChatPacket", "You were paid 5 coins", List.of(STEVE));
        String plain = Contents.plain(capture);
        assertTrue(plain.startsWith("[2026-10-26 12:00:00 UTC] packet_out ClientboundSystemChatPacket"), plain);
        assertTrue(plain.contains(STEVE.label()));
        assertTrue(plain.endsWith("You were paid 5 coins"));
    }
}
