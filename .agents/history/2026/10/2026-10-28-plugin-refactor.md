---
name: 2026-10-28 Plugin Refactor
description: Task record for tightening the /mclog permissions and splitting the largest classes into single-responsibility files, with identical behaviour, through release 0.4.0.
tags:
  - agents/history
  - area/commands
date: 2026-10-28
---

# Plugin refactor and command permissions

**Status:** complete

## Goal

MCLog is easier to read and change, and every way into the log is guarded. Each source
file has one responsibility, the oversized runtime, writer, queue, command and store
classes are split, in-repo duplication is removed, and `/mclog` and every subcommand and
log-reading AI tool check a `mcvassago.mclog` node declared in all four `plugin.yml`
files.

## Objective

* Every subcommand and AI tool is audited; the command declares `mcvassago.mclog.use`,
  each subcommand checks its node, tab completion and help hide what the sender lacks.
* `MCLogRuntime`, `BatchWriter`, `CaptureQueue`, `MCLogCommand`, `PostgresLogStore` and
  `CentralLogStore` are split into single-responsibility classes. Config keys, database
  schemas, messages and the `api` module do not change. `./gradlew build` passes.
* Three stacked pull requests merge in order and Publish/Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| A node for the command itself | `mcvassago.mclog.use` (op), granted as a child by every subcommand node so a server that grants one subcommand node keeps working. |
| `/mclog help` default | `op`, like every node: the plugin has nothing for ordinary players. |
| `get_player_uuid` and `get_player_name` | Stay open to any online player: they return a name and UUID the server already shows, never log contents. |
| Version | `0.4.0`, chosen in the owner's plan: a new node is a new surface. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Command permissions | `refactor/command-permissions` | #16 |
| 2 | Single-responsibility split | `refactor/single-responsibility` | #17 |
| 3 | Release | `release/0.4.0` | #18 |

### Task 1 — refactor/command-permissions

* Audit: `/mclog` → `mcvassago.mclog.use`; `help` → `.help`; `status` → `.status`;
  `search` and `recent` → `.search`; `reload` → `.reload`; AI tools `get_log_contents` and
  `get_recent_logs` → `.search` (operator, else node, else deny); `write_log_contents` is
  server-only and never registered. All default `op`. Every handler already checked its
  node; nothing needed a legacy node.
* `plugin.yml` (engine, spigotmc, papermc, foliamc): `permission: mcvassago.mclog.use` on
  the command, the `use` node declared, every subcommand node lists it as a child, and
  `mcvassago.mclog.*` lists all five.
* `MCLogCommand`: tab completion and the help menu show only subcommands the sender holds.
* `Permissions.USE` added; `wiki/commands.md` lists the command node and defaults.
* Next: task 2 splits the hot-spot classes.

### Task 2 — refactor/single-responsibility

* `command/`: `MCLogCommand` only routes and tab-completes; `HelpCommand`,
  `StatusCommand`, `SearchCommand`, `RecentCommand`, `ReloadCommand` implement
  `SubCommand`, and `CommandContext` holds the shared check, runtime lookup and reply.
* `capture/`: `BatchWriter` → `BatchPrompt` (prompt), `PlainEntryWriter` (plain
  fallback), `WarningThrottle` (rate-limited warnings), `AgentTarget` (own file);
  `CaptureQueue` → `BatchWorkers` (writer pool and writing count);
  `CaptureRegistration` takes the listeners and packet handlers out of the runtime.
* `MCLogRuntime` → `LogStores` (store selection and initialize), `AgentTargets`
  (models and key); `common.concurrent.DaemonThreads` replaces two copied thread factories.
* `common/store`: `PostgresLogStore` → `PostgresPool`, `PostgresSchema`; `LogRows` holds
  the `recent`/`count` queries and row mapping both JDBC stores had copied.
* `common/central`: `CentralLogStore` → `CentralHttp` (requests), `CentralJson` (mapping).
* Tests follow the moved statics (`BatchPrompt.build`, `AgentTargets.embedding/agent`).
  No config key, schema, message, node or `api` type changed. `./gradlew build` passes.
* Next: task 3 releases 0.4.0.

### Task 3 — release/0.4.0

* `project-version=0.4.0` and `wiki/logs/0/4/0/CHANGELOG.md`.
* Pull requests: #16 permissions, #17 split, #18 release, merged in that order with rebase.
* Status: complete; released by merging #18.
