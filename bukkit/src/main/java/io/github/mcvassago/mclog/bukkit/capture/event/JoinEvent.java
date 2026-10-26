package io.github.mcvassago.mclog.bukkit.capture.event;

import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.List;

/**
 * Captures a player joining, noting a first join.
 */
public final class JoinEvent implements Listener {

    /**
     * Where captures go.
     */
    private final CaptureQueue queue;

    /**
     * Builds the listener.
     *
     * @param queue Where captures go.
     */
    public JoinEvent(CaptureQueue queue) {
        this.queue = queue;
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
                + (player.hasPlayedBefore() ? "." : " for the first time."), List.of(CaptureUtils.of(player)));
    }
}
