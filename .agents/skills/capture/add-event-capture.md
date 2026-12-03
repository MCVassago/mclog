---
name: Add an Event Capture
description: Steps for capturing a new Bukkit event into the MCLog capture queue.
---

# Add an Event Capture

Rule this task must keep: [Log Entry Rules](../../rules/log-entries.md) (every player
involved is named).

## Steps

1. **Write the listener.** Add a `public final` class in
   `bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/capture/event/`, named after the
   event like `KickEvent`, that implements `Listener` and takes the `CaptureQueue` in its
   constructor.
2. **Handle at `MONITOR`.** Annotate the handler
   `@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)` and only read
   the event.
3. **Offer the capture.** Call `queue.offer("event", "<type>", "<text>", players)`, building
   each involved player with `CaptureUtils.of(player)`. Pass any command text through
   `CaptureUtils.redact` with the `redact` set, as `CommandEvent` does. `offer` never
   blocks, so do no other work in the handler.
4. **Register it.** Add the listener to `EventListeners.create`. It is then switched by the
   existing `capture.events` key, so no new config key is needed.
5. **Docs.** Add the type to the Bukkit events table in `wiki/capture.md`, and to the
   `capture.events` comment in all four `platforms/*/src/main/resources/config.yml`.
