---
name: add-event-capture
description: Captures a new Bukkit event into the MCLog capture queue. Use when another server event must appear in the log.
metadata:
  tags: agents/skill area/capture
  related: "capture-pipeline log-entry-rules"
  updated: "2026-12-26"
---

# Add an Event Capture

Outcome: A new event listener registered in `EventListeners.create` that feeds `CaptureQueue`.

## Rules

- A handler only calls `queue.offer`, which never blocks. No prompt, database call or embedding runs on a server thread.
- Listeners run at `MONITOR` with `ignoreCancelled = true` and only read the event.
- Every entry names each player as `Name (uuid)`, so pass the players.

## When to Use

- A new Bukkit event must be logged.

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
   `capture.events` comment in `bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/DefaultSettings.java`.

## Verification

- `./gradlew build` passes, with `GITHUB_ACTOR` and `GITHUB_TOKEN` set, and the type is listed in `wiki/capture.md`.

## Related

- [[capture-pipeline]]
- [[log-entry-rules]]
