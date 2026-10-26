package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcvassago.mclog.api.model.LogPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerCommandEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Captures the Bukkit events worth logging.
 *
 * <p>Every handler runs at {@link EventPriority#MONITOR}, ignores cancelled
 * events, reads only what the event already carries and hands it to the
 * queue, so it costs the server thread — or, on Folia, the region thread —
 * almost nothing.</p>
 */
public final class EventCapture implements Listener {

    /**
     * Where captures go.
     */
    private final CaptureQueue queue;

    /**
     * Commands whose arguments are never logged.
     */
    private final Set<String> redact;

    /**
     * Builds the listener.
     *
     * @param queue  Where captures go.
     * @param redact Commands whose arguments are never logged, lower-cased.
     */
    public EventCapture(CaptureQueue queue, Set<String> redact) {
        this.queue = queue;
        this.redact = redact;
    }

    /**
     * Reads a player as plain data.
     *
     * @param player The player.
     * @return The name and UUID.
     */
    static LogPlayer of(Player player) {
        return new LogPlayer(player.getUniqueId(), player.getName());
    }

    /**
     * Logs a join.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        this.queue.offer("event", "join", player.getName() + " joined in world " + player.getWorld().getName()
                + (player.hasPlayedBefore() ? "." : " for the first time."), List.of(of(player)));
    }

    /**
     * Logs a quit.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.queue.offer("event", "quit", event.getPlayer().getName() + " left the server.", List.of(of(event.getPlayer())));
    }

    /**
     * Logs a kick.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        this.queue.offer("event", "kick", event.getPlayer().getName() + " was kicked: " + event.getReason(),
                List.of(of(event.getPlayer())));
    }

    /**
     * Logs a chat message.
     *
     * @param event The event.
     */
    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        this.queue.offer("event", "chat", event.getPlayer().getName() + " said: " + event.getMessage(),
                List.of(of(event.getPlayer())));
    }

    /**
     * Logs a player's command.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        this.queue.offer("event", "command", event.getPlayer().getName() + " ran " + redact(event.getMessage()),
                List.of(of(event.getPlayer())));
    }

    /**
     * Logs a console or command-block command.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onServerCommand(ServerCommandEvent event) {
        this.queue.offer("event", "server-command", event.getSender().getName() + " ran /"
                + redact(event.getCommand()).replaceFirst("^/", ""), List.of());
    }

    /**
     * Logs a death, with the killer when a player made it.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        Player dead = event.getEntity();
        List<LogPlayer> players = new ArrayList<>(List.of(of(dead)));
        Player killer = dead.getKiller();
        if (killer != null) {
            players.add(of(killer));
        }
        String message = event.getDeathMessage();
        this.queue.offer("event", "death", (message == null || message.isBlank())
                ? dead.getName() + " died" + (killer == null ? "." : ", killed by " + killer.getName() + ".")
                : message, players);
    }

    /**
     * Logs a game mode change.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameMode(PlayerGameModeChangeEvent event) {
        this.queue.offer("event", "gamemode", event.getPlayer().getName() + " changed game mode from "
                + event.getPlayer().getGameMode() + " to " + event.getNewGameMode() + ".",
                List.of(of(event.getPlayer())));
    }

    /**
     * Logs a world change.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent event) {
        this.queue.offer("event", "world", event.getPlayer().getName() + " moved from world "
                + event.getFrom().getName() + " to " + event.getPlayer().getWorld().getName() + ".",
                List.of(of(event.getPlayer())));
    }

    /**
     * Hides the arguments of a sensitive command.
     *
     * @param command The command line, with or without its slash.
     * @return The line, or only the command name when it is sensitive.
     */
    public String redact(String command) {
        String line = command.strip();
        String name = line.replaceFirst("^/", "").split(" ", 2)[0].toLowerCase(Locale.ROOT);
        int colon = name.indexOf(':');
        String bare = (colon >= 0) ? name.substring(colon + 1) : name;
        if (this.redact.contains(bare) && line.contains(" ")) {
            return line.split(" ", 2)[0] + " [redacted]";
        }
        return line;
    }
}
