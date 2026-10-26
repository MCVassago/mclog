package io.github.mcvassago.mclog.bukkit.capture.event;

import io.github.mcvassago.mclog.bukkit.capture.CaptureQueue;
import org.bukkit.event.Listener;

import java.util.List;
import java.util.Set;

/**
 * Builds every event capture listener, in the order they are registered.
 */
public final class EventListeners {

    /**
     * Not instantiable.
     */
    private EventListeners() {
    }

    /**
     * Builds the listeners.
     *
     * @param queue  Where captures go.
     * @param redact Commands whose arguments are never logged, lower-cased.
     * @return One listener per captured event.
     */
    public static List<Listener> create(CaptureQueue queue, Set<String> redact) {
        return List.of(
                new JoinEvent(queue),
                new QuitEvent(queue),
                new KickEvent(queue),
                new ChatEvent(queue),
                new CommandEvent(queue, redact),
                new ConsoleCommandEvent(queue, redact),
                new DeathEvent(queue),
                new GameModeEvent(queue),
                new WorldEvent(queue));
    }
}
