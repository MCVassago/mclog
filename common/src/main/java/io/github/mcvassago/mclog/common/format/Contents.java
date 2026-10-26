package io.github.mcvassago.mclog.common.format;

import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.api.model.LogPlayer;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Formatting rules every log entry follows.
 *
 * <p>The one that matters most: an entry names each involved player by exact
 * name and UUID. Embedding search for a player only finds entries whose text
 * names them, so {@link #withPlayers(String, Collection)} appends whoever the
 * agent left out.</p>
 */
public final class Contents {

    /**
     * The time shown in a plain entry.
     */
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'")
            .withZone(ZoneOffset.UTC);

    /**
     * The longest details text a plain entry or a prompt carries per capture.
     */
    public static final int MAX_DETAILS = 1500;

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private Contents() {
    }

    /**
     * Makes sure an entry names every player, appending
     * {@code Players: Name (uuid), ...} for any whose name or UUID is missing.
     *
     * @param contents The entry text.
     * @param players  The players the entry is about.
     * @return The text, unchanged when it already names everyone.
     */
    public static String withPlayers(String contents, Collection<LogPlayer> players) {
        String text = (contents == null) ? "" : contents.strip();
        String lower = text.toLowerCase(Locale.ROOT);
        List<String> missing = new ArrayList<>();
        for (LogPlayer player : unique(players)) {
            boolean named = lower.contains(player.name().toLowerCase(Locale.ROOT));
            boolean identified = lower.contains(player.uuid().toString().toLowerCase(Locale.ROOT));
            if (!named || !identified) {
                missing.add(player.label());
            }
        }
        if (missing.isEmpty()) {
            return text;
        }
        return text + (text.isEmpty() ? "" : "\n") + "Players: " + String.join(", ", missing);
    }

    /**
     * Writes a capture as a plain entry, for when the agent did not write it.
     *
     * @param capture The capture.
     * @return The entry, naming every player by name and UUID.
     */
    public static String plain(Capture capture) {
        StringBuilder out = new StringBuilder()
                .append('[').append(TIME.format(capture.time())).append("] ")
                .append(capture.source()).append(' ').append(capture.type());
        if (!capture.players().isEmpty()) {
            List<String> labels = new ArrayList<>();
            for (LogPlayer player : capture.players()) {
                labels.add(player.label());
            }
            out.append(" — players: ").append(String.join(", ", labels));
        }
        String details = truncate(capture.details());
        if (!details.isBlank()) {
            out.append(" — ").append(details);
        }
        return out.toString();
    }

    /**
     * Shortens a details text to {@link #MAX_DETAILS} characters.
     *
     * @param details The text.
     * @return The text, cut with an ellipsis when longer.
     */
    public static String truncate(String details) {
        String text = (details == null) ? "" : details.strip();
        return (text.length() > MAX_DETAILS) ? text.substring(0, MAX_DETAILS) + "…" : text;
    }

    /**
     * Drops repeated players, keeping the first of each UUID.
     *
     * @param players The players; may be null.
     * @return The players without repeats.
     */
    public static List<LogPlayer> unique(Collection<LogPlayer> players) {
        Map<UUID, LogPlayer> seen = new LinkedHashMap<>();
        if (players != null) {
            for (LogPlayer player : players) {
                if (player != null && player.uuid() != null && player.name() != null) {
                    seen.putIfAbsent(player.uuid(), player);
                }
            }
        }
        return new ArrayList<>(seen.values());
    }
}
