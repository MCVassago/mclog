package io.github.mcvassago.mclog.bukkit.capture.event;

import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import io.github.mcvassago.mclog.bukkit.capture.CaptureUtils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerCommandEvent;

import java.util.List;
import java.util.Set;

/**
 * Captures a console or command-block command, with sensitive arguments
 * redacted.
 *
 * <p>Named for its sender rather than for Bukkit's {@link ServerCommandEvent},
 * which it listens to.</p>
 */
public final class ConsoleCommandEvent implements Listener {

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
    public ConsoleCommandEvent(CaptureQueue queue, Set<String> redact) {
        this.queue = queue;
        this.redact = redact;
    }

    /**
     * Logs a console or command-block command.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onServerCommand(ServerCommandEvent event) {
        this.queue.offer("event", "server-command", event.getSender().getName() + " ran /"
                + CaptureUtils.redact(event.getCommand(), this.redact).replaceFirst("^/", ""), List.of());
    }
}
