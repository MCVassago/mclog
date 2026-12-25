---
name: Capture Pipeline
description: How MCLog captures Bukkit events and Netty packets, queues them without blocking, and has the MCAgents agent write them into the log.
tags:
  - agents/domain
  - area/capture
related:
  - "[[log-entry-rules]]"
  - "[Add an Event Capture](../skills/add-event-capture/SKILL.md)"
  - "[[0002-agent-writes-log-through-one-tool]]"
  - "[[0003-netty-handler-for-packet-capture]]"
source-paths:
  - bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/capture/
  - common/src/main/java/io/github/mcvassago/mclog/common/service/LogService.java
updated: 2026-12-25
---

# Capture Pipeline

All capture code is in `bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/capture/`. Operator-facing behaviour is in `wiki/capture.md`.

## Structure

| Path | Role |
|------|------|
| `capture/event/` | One `@EventHandler` listener class per event, registered by `EventListeners.create`: `JoinEvent`, `QuitEvent`, `KickEvent`, `ChatEvent`, `CommandEvent`, `ConsoleCommandEvent`, `DeathEvent`, `GameModeEvent`, `WorldEvent` |
| `capture/network/` | Netty packet capture: `NetworkInjector`, `InjectOnJoin`, `EjectOnQuit`, `ChannelFinder`, `IncomingPacketHandler`, `OutgoingPacketHandler`, `PacketDescriber` |
| `capture/CaptureQueue.java` | Bounded queue that never blocks the caller |
| `capture/BatchWriter.java`, `BatchWorkers.java`, `BatchPrompt.java` | Cut batches, run them on a worker pool and build the agent prompt |
| `capture/PlainEntryWriter.java` | Fallback writer for captures the agent did not cover |
| `capture/AgentBudget.java`, `capture/network/PacketRate.java` | Limits on agent batches and on packets per player |
| `capture/CaptureUtils.java` | `of(player)` and `redact` helpers |

## Flow

A capture is offered to the queue, a flusher cuts batches by size or time, a worker prompts the agent, and the agent writes entries through `write_log_contents`.

```mermaid
graph TD
    E[Event or packet handler] --> Q[CaptureQueue]
    Q --> B[BatchWriter]
    B --> W[BatchWorkers]
    W --> A[MCAgents agent]
    A --> T[write_log_contents]
    T --> S[MCLogProvider, LogService, ILogStore]
```

## Rules and Invariants

- Handlers call `queue.offer(source, type, text, players)` and do nothing else; `offer` never blocks. ^offer-rule
- Event listeners run at `MONITOR` with `ignoreCancelled = true` and only read the event.
- No capture, prompt, database call or embedding runs on a server thread: [[0002-agent-writes-log-through-one-tool]].
- `offer` cleans every text with `Contents.clean`: keys are masked and the text becomes one line, so a player cannot forge another capture.
- The queue is the only backlog: `BatchWorkers.full()` stops the flusher at two batches per worker. A full queue drops new captures and counts them; the count is shown by `/mclog status`.
- `PacketRate` limits the packets of one player and direction. Events are never limited there, so a packet flood cannot hide a command.
- `Chat`, `Command` and `SystemChat` packets stay out of the default filters: they hold cancelled chat (passwords) and one copy per player.
- `AgentBudget` limits agent batches per hour (`queue.max_agent_batches_per_hour`).
- The packet handler always passes the packet through; if the Netty channel cannot be found, only events are captured: [[0003-netty-handler-for-packet-capture]].
- In mode `all` captures the agent left out are written by `PlainEntryWriter`; in mode `filter` they are dropped, except `BatchWriter.ALWAYS_KEPT` (commands, kicks, game modes). A batch the agent did not judge is always written. Config keys: [[plugin-config]].
- The agent's text never replaces the raw captures: [[log-entry-rules]].
- After `BatchWriter.hurry()` nothing waits for the agent or an embedding, so a stop writes everything as plain entries.
- Every entry names each player as `Name (uuid)`: [[log-entry-rules]].
