package io.github.mcvassago.mclog.bukkit.capture.event;

import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;

import java.util.List;

/**
 * Captures a player moving between worlds.
 */
public final class WorldEvent implements Listener {

    /**
     * Where captures go.
     */
    private final CaptureQueue queue;

    /**
     * Builds the listener.
     *
     * @param queue Where captures go.
     */
    public WorldEvent(CaptureQueue queue) {
        this.queue = queue;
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
                List.of(CaptureUtils.of(event.getPlayer())));
    }
}
