package io.github.mcvassago.mclog.bukkit.capture.event;

import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerKickEvent;

import java.util.List;

/**
 * Captures a player being kicked, with the reason.
 */
public final class KickEvent implements Listener {

    /**
     * Where captures go.
     */
    private final CaptureQueue queue;

    /**
     * Builds the listener.
     *
     * @param queue Where captures go.
     */
    public KickEvent(CaptureQueue queue) {
        this.queue = queue;
    }

    /**
     * Logs a kick.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        this.queue.offer("event", "kick", event.getPlayer().getName() + " was kicked: " + event.getReason(),
                List.of(CaptureUtils.of(event.getPlayer())));
    }
}
