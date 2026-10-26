package io.github.mcvassago.mclog.bukkit.capture.event;

import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Captures a player's death, with the killer when a player made it.
 */
public final class DeathEvent implements Listener {

    /**
     * Where captures go.
     */
    private final CaptureQueue queue;

    /**
     * Builds the listener.
     *
     * @param queue Where captures go.
     */
    public DeathEvent(CaptureQueue queue) {
        this.queue = queue;
    }

    /**
     * Logs a death, with the killer when a player made it.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        Player dead = event.getEntity();
        List<LogPlayer> players = new ArrayList<>(List.of(CaptureUtils.of(dead)));
        Player killer = dead.getKiller();
        if (killer != null) {
            players.add(CaptureUtils.of(killer));
        }
        String message = event.getDeathMessage();
        this.queue.offer("event", "death", (message == null || message.isBlank())
                ? dead.getName() + " died" + (killer == null ? "." : ", killed by " + killer.getName() + ".")
                : message, players);
    }
}
