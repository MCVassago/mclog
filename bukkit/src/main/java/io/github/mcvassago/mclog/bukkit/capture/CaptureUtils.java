package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcvassago.mclog.api.model.LogPlayer;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Set;

/**
 * Helpers shared by the event and packet capture.
 */
public final class CaptureUtils {

    /**
     * Commands of MCAgents and MCBackpack that take a key or a password, whatever the config lists.
     */
    private static final Set<String> OWN_SECRETS = Set.of("agents", "mcagents", "bp", "backpack");

    /**
     * Not instantiable.
     */
    private CaptureUtils() {
    }

    /**
     * Reads a player as plain data.
     *
     * @param player The player.
     * @return The name and UUID.
     */
    public static LogPlayer of(Player player) {
        return new LogPlayer(player.getUniqueId(), player.getName());
    }

    /**
     * Hides the arguments of a sensitive command.
     *
     * @param command The command line, with or without its slash.
     * @param redact  Commands whose arguments are never logged, lower-cased.
     * @return The line, or only the command name when it is sensitive.
     */
    public static String redact(String command, Set<String> redact) {
        String line = command.strip();
        String name = line.replaceFirst("^/", "").split(" ", 2)[0].toLowerCase(Locale.ROOT);
        int colon = name.indexOf(':');
        String bare = (colon >= 0) ? name.substring(colon + 1) : name;
        if ((redact.contains(bare) || OWN_SECRETS.contains(bare)) && line.contains(" ")) {
            return line.split(" ", 2)[0] + " [redacted]";
        }
        return line;
    }
}
