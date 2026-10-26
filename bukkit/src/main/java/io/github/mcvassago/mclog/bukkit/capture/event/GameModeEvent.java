package io.github.mcvassago.mclog.bukkit.capture.event;

import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerGameModeChangeEvent;

import java.util.List;

/**
 * Captures a player's game mode change.
 */
public final class GameModeEvent implements Listener {

    /**
     * Where captures go.
     */
    private final CaptureQueue queue;

    /**
     * Builds the listener.
     *
     * @param queue Where captures go.
     */
    public GameModeEvent(CaptureQueue queue) {
        this.queue = queue;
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
                List.of(CaptureUtils.of(event.getPlayer())));
    }
}
