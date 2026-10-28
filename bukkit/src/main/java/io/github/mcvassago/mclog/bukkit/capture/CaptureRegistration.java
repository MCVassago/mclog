package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcvassago.mclog.bukkit.capture.event.EventListeners;
import io.github.mcvassago.mclog.bukkit.capture.network.EjectOnQuit;
import io.github.mcvassago.mclog.bukkit.capture.network.IncomingPacketHandler;
import io.github.mcvassago.mclog.bukkit.capture.network.InjectOnJoin;
import io.github.mcvassago.mclog.bukkit.capture.network.NetworkInjector;
import io.github.mcvassago.mclog.bukkit.capture.network.OutgoingPacketHandler;
import io.github.mcvassago.mclog.bukkit.capture.network.PacketHandler;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.github.mcvassago.mclog.bukkit.platform.PlatformSupport;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/**
 * Starts the capture {@code config.yml} turns on — the event listeners and
 * the packet handlers — and stops it again.
 */
public final class CaptureRegistration implements AutoCloseable {

    /**
     * Adds and removes the packet handlers; null when packets are off.
     */
    private final NetworkInjector packets;

    /**
     * The listeners this registration registered.
     */
    private final List<Listener> listeners = new ArrayList<>();

    /**
     * Registers the event listeners and injects the packet handlers into
     * every online player's channel, each on that player's own thread.
     *
     * @param plugin   The plugin.
     * @param platform The platform's scheduling.
     * @param config   The settings.
     * @param queue    Where every capture goes.
     */
    public CaptureRegistration(JavaPlugin plugin, PlatformSupport platform, LogConfig config, CaptureQueue queue) {
        if (config.events()) {
            for (Listener listener : EventListeners.create(queue, config.redactCommands())) {
                listen(plugin, listener);
            }
        }
        if (config.packets()) {
            this.packets = new NetworkInjector(player -> new PacketHandler(
                    new IncomingPacketHandler(queue, config.incoming(), config.redactCommands(), player),
                    new OutgoingPacketHandler(queue, config.outgoing(), player)), plugin.getLogger());
            listen(plugin, new InjectOnJoin(this.packets));
            listen(plugin, new EjectOnQuit(this.packets));
            for (Player player : Bukkit.getOnlinePlayers()) {
                platform.createSenderExecutor(plugin, player).execute(() -> this.packets.inject(player));
            }
        } else {
            this.packets = null;
        }
    }

    /**
     * Registers a listener and remembers it for {@link #close()}.
     *
     * @param plugin   The plugin.
     * @param listener The listener.
     */
    private void listen(JavaPlugin plugin, Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        this.listeners.add(listener);
    }

    /**
     * Unregisters the listeners and removes the packet handlers.
     */
    @Override
    public void close() {
        for (Listener listener : this.listeners) {
            HandlerList.unregisterAll(listener);
        }
        if (this.packets != null) {
            this.packets.close();
        }
    }
}
