# Changelog — 0.3.0

**Released:** 2026-10-27

The log can live on the central server, where every game server's entries sit in one place and
the central server's own agent searches them for MCAgents' `ask_global`.

## Added

- `database.type: central` (#14) — `io.github.mcvassago.mclog.common.central.CentralLogStore`
  keeps entries and embeddings on [`MCEngine/server-expressjs`](https://github.com/MCEngine/server-expressjs)
  0.1.0 or later under `/api/mclog`, and the vector search runs there.
- The top-level `central_server` block (`url`, `token`, `timeout_seconds`), the shape every
  plugin on the network shares (#14).

## Changed

- `LogConfig` carries the `central_server` settings (#14). SQLite stays the default, and
  PostgreSQL is unchanged.
