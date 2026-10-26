package io.github.mcvassago.mclog.bukkit.capture.event;

import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.List;
import java.util.Set;

/**
 * Captures a player's command, with sensitive arguments redacted.
 */
public final class CommandEvent implements Listener {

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
    public CommandEvent(CaptureQueue queue, Set<String> redact) {
        this.queue = queue;
        this.redact = redact;
    }

    /**
     * Logs a player's command.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        this.queue.offer("event", "command", event.getPlayer().getName() + " ran "
                + CaptureUtils.redact(event.getMessage(), this.redact), List.of(CaptureUtils.of(event.getPlayer())));
    }
}
