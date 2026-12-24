# Changelog — 0.8.0

**Released:** 2026-12-24

MCLog has an API for other plugins, `MCLogProvider`, with self-contained skills.

## Added

- `MCLogProvider`, registered with the services manager: write an entry, search by meaning,
  read the newest entries, count them, and name the database and embedding model.
- Four skills under `skills/` for developers of other plugins.

## Changed

- For plugin developers: the result of a write is `io.github.mcvassago.mclog.api.model.WriteResult`.
- The database work runs on 2 plus `queue.workers` threads.

## Removed

- `LogService.WriteResult` and `LogService.store()` from `mclog-common`. Use `WriteResult` and
  `MCLogProvider`.

## Upgrading

1. Replace the MCLog jar and restart. The stored log, commands, permission nodes and settings
   are unchanged.
2. Plugins built against `mclog-common`: use the replacements above.
