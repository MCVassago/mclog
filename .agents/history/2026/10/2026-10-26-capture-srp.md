---
name: 2026-10-26 Capture Single Responsibility Split
description: Task record for splitting EventCapture and PacketCapture into single-responsibility classes, with identical behaviour, through release 0.2.0.
tags:
  - agents/history
  - area/capture
date: 2026-10-26
---

# Capture SRP refactor

**Status:** complete

## Goal

Make the capture code follow the Single Responsibility Principle: one class per Bukkit
event, separate inbound and outbound Netty handlers, the channel lookup and injection in
their own classes, and the shared helpers in one utility class.

## Objective

* `EventCapture` is replaced by one `Listener` per event in
  `io.github.mcvassago.mclog.bukkit.capture.event`, each with exactly one
  `@EventHandler` carrying the same priority and `ignoreCancelled` as before.
* `PacketCapture` is replaced by classes in
  `io.github.mcvassago.mclog.bukkit.capture.network`: `IncomingPacketHandler`
  (`channelRead`), `OutgoingPacketHandler` (`write`), `NetworkInjector`
  (inject/eject) and the reflection lookup and packet description beside them.
* `CaptureUtils` holds `of(Player)` and `redact(String, Set<String>)`, used by both.
* Every new class takes only the dependencies it uses through its constructor.
* Behaviour is identical: same capture sources, types, text, players, redaction,
  pipeline position and handler name. `./gradlew build` passes.

## Detail

* `bukkit` stays pure Bukkit API plus Netty; no Paper, Folia or Spigot-only imports.
* Nothing outside `bukkit/` changes; `config.yml`, the wiki and the database do not.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| How the split handlers enter the pipeline | One entry, still named `mclog_capture`, before `packet_handler`: `PacketHandler` combines `IncomingPacketHandler` and `OutgoingPacketHandler` with Netty's `CombinedChannelDuplexHandler`. Two entries would change the pipeline other plugins see. |
| Bukkit's own `ServerCommandEvent` name | The console and command-block listener is `ConsoleCommandEvent`, so the Bukkit type needs no qualified name. |
| The join/quit listener that injects and ejects | Split like the event classes: `InjectOnJoin` (`LOWEST`) and `EjectOnQuit` (`MONITOR`) in the network package. |
| How the injector builds handlers | `NetworkInjector` takes a `Function<LogPlayer, ChannelHandler>` and a logger, so it owns injection and nothing about capture. |
| Version | `0.2.0`: `mclog-bukkit` is published and its public `EventCapture` and `PacketCapture` types are removed, which breaks a 0.x consumer; behaviour does not change. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `plan/capture-srp` | #10 |
| 2 | Event listeners and `CaptureUtils` | `refactor/event-capture` | #11 |
| 3 | Network handlers and injector | `refactor/packet-capture` | #12 |
| 4 | Release | `release/0.2.0` | #13 |

### Task 1 — plan/capture-srp

* This record, indexed in `.agents/index/memory-index.md`.
* Next: task 2 adds `CaptureUtils` and the event listeners.

### Task 2 — refactor/event-capture

* `capture/CaptureUtils`: `of(Player)` and `redact(String, Set<String>)`, moved
  unchanged from `EventCapture`.
* `capture/event/`: `JoinEvent`, `QuitEvent`, `KickEvent`, `ChatEvent`,
  `CommandEvent`, `ConsoleCommandEvent`, `DeathEvent`, `GameModeEvent`, `WorldEvent`,
  one `@EventHandler` each with the priority and `ignoreCancelled` of the method it
  replaces; `EventListeners.create(queue, redact)` builds them in the old method order.
* `MCLogRuntime` registers each listener; `PacketCapture` gets its redactor from
  `CaptureUtils.redact`. `EventCapture` deleted; `CaptureTest` calls `CaptureUtils`.
* Next: task 3 splits `PacketCapture`.

### Task 3 — refactor/packet-capture

* `capture/network/`: `IncomingPacketHandler` (`channelRead`, `packet-in`, command
  packets redacted) and `OutgoingPacketHandler` (`write`, `packet-out`, never
  redacted), joined by `PacketHandler` (`CombinedChannelDuplexHandler`) so the
  pipeline still has one `mclog_capture` entry before `packet_handler`.
* `ChannelFinder` holds the reflection walk for the channel, `PacketDescriber` the
  field description, `NetworkInjector` inject, eject and close; `InjectOnJoin`
  (`LOWEST`) and `EjectOnQuit` (`MONITOR`) replace the runtime's `PacketLifecycle`.
* `MCLogRuntime` builds a `PacketHandler` per player through the injector's factory.
  `PacketCapture` deleted.
* Tests: `NetworkCaptureTest` (3) takes the describe and channel tests from
  `CaptureTest` and adds one that runs both directions through an `EmbeddedChannel`.
* Next: task 4 releases 0.2.0.

### Task 4 — release/0.2.0

* `project-version=0.2.0` and `wiki/logs/0/2/0/CHANGELOG.md`.
* Pull requests: #10 plan, #11 event capture, #12 packet capture, #13 release, merged
  in that order with rebase.
* Status: complete; released by merging #13.
