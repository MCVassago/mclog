package io.github.mcvassago.mclog.bukkit.capture.network;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Removes a leaving player's packet handler, last, so their final packets are
 * captured.
 */
public final class EjectOnQuit implements Listener {

    /**
     * Removes the handler.
     */
    private final NetworkInjector injector;

    /**
     * Builds the listener.
     *
     * @param injector Removes the handler.
     */
    public EjectOnQuit(NetworkInjector injector) {
        this.injector = injector;
    }

    /**
     * Forgets a leaving player.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.injector.eject(event.getPlayer().getUniqueId());
    }
}
