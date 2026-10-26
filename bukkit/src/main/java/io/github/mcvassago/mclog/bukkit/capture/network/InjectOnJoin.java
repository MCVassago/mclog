package io.github.mcvassago.mclog.bukkit.capture.network;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Adds a joining player's packet handler, early, so their first packets are
 * captured.
 */
public final class InjectOnJoin implements Listener {

    /**
     * Adds the handler.
     */
    private final NetworkInjector injector;

    /**
     * Builds the listener.
     *
     * @param injector Adds the handler.
     */
    public InjectOnJoin(NetworkInjector injector) {
        this.injector = injector;
    }

    /**
     * Injects a joining player.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        this.injector.inject(event.getPlayer());
    }
}
