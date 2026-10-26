package io.github.mcvassago.mclog.bukkit.capture.event;

import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.List;

/**
 * Captures a chat message that was not cancelled.
 */
public final class ChatEvent implements Listener {

    /**
     * Where captures go.
     */
    private final CaptureQueue queue;

    /**
     * Builds the listener.
     *
     * @param queue Where captures go.
     */
    public ChatEvent(CaptureQueue queue) {
        this.queue = queue;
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
                List.of(CaptureUtils.of(event.getPlayer())));
    }
}
