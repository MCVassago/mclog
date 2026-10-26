# Changelog — 0.2.0

**Released:** 2026-10-26

The capture code is split into single-responsibility classes. What MCLog captures, how
it is described and redacted, and where its packet handler sits in each player's
channel are unchanged; only the classes of the published `mclog-bukkit` library move.

## Changed

- **Event capture** (#11) — `EventCapture` is replaced by one `Listener` per event in
  `io.github.mcvassago.mclog.bukkit.capture.event`: `JoinEvent`, `QuitEvent`,
  `KickEvent`, `ChatEvent`, `CommandEvent`, `ConsoleCommandEvent`, `DeathEvent`,
  `GameModeEvent` and `WorldEvent`, each with one `MONITOR` handler and the same
  `ignoreCancelled` as before. `EventListeners.create` builds them.
- **Shared helpers** (#11) — `CaptureUtils` holds `of(Player)` and
  `redact(String, Set<String>)`, used by the event and packet capture alike.
- **Packet capture** (#12) — `PacketCapture` is replaced by
  `io.github.mcvassago.mclog.bukkit.capture.network`: `IncomingPacketHandler`
  (`channelRead`) and `OutgoingPacketHandler` (`write`), joined by `PacketHandler` into
  the single `mclog_capture` pipeline entry; `ChannelFinder` (the reflection lookup),
  `PacketDescriber`, `NetworkInjector` (inject and eject), and the `InjectOnJoin` and
  `EjectOnQuit` listeners.

## Breaking

- `mclog-bukkit` no longer has `capture.EventCapture` or `capture.PacketCapture`; code
  compiled against them moves to the classes above. The plugin jar and `config.yml`
  need no change.
