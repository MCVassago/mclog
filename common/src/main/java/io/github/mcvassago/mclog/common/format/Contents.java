package io.github.mcvassago.mclog.common.format;

import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.api.model.LogPlayer;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;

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
     * Line breaks and other control characters.
     */
    private static final Pattern UNPRINTABLE = Pattern.compile("[\\p{Cc}\\u2028\\u2029]+");

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private Contents() {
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
     * Makes a captured text safe to store: no key in clear text, and one line,
     * so a player cannot write a line that looks like another capture.
     *
     * @param details The captured text.
     * @return The text to keep.
     */
    public static String clean(String details) {
        return truncate(UNPRINTABLE.matcher(SecretMask.mask((details == null) ? "" : details)).replaceAll(" "));
    }

    /**
     * Joins what the agent wrote with the captures it is about. The first line
     * is the agent's; every line after it is raw evidence.
     *
     * @param summary  The agent's text.
     * @param captures The captures it covers.
     * @return The entry.
     */
    public static String withEvidence(String summary, Collection<Capture> captures) {
        StringBuilder out = new StringBuilder("AI summary: ").append(clean(summary));
        for (Capture capture : captures) {
            out.append('\n').append(plain(capture));
        }
        return out.toString();
    }
}
