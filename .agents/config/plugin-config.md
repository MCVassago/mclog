---
name: Plugin Config
description: How MCLog reads its settings, the capture mode, and where the defaults live.
tags:
  - agents/domain
  - area/config
related:
  - "[Add a Subcommand](../skills/add-subcommand/SKILL.md)"
  - "[[0005-disabled-by-default]]"
source-paths:
  - bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/config/
  - bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/DefaultSettings.java
updated: 2026-12-26
---

# Plugin Config

Operator-facing keys, defaults and meaning are in `wiki/configuration.md`. This file records the rules code must keep.

## Structure

| Path | Role |
|------|------|
| `bukkit/.../config/LogConfig.java` | Reads `DefaultSettings` into settings records |
| MCLibs `AgentsConfig`, `AgentsSettings` | The `agents` settings that every plugin shares, and the `global` value resolved from the running agent service |
| `bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/DefaultSettings.java` | The shipped copy |

## Rules and Invariants

- There is no `enable` key: MCLog captures as soon as it is installed, into SQLite. See [[0010-runs-by-default]].
- `mode` is `all` or `filter`: see [[capture-pipeline]].
- A new key goes into `LogConfig.read` and into the shipped `DefaultSettings` in the same change.
- `/mclog reload` opens a second `MCLogRuntime` off the server threads, takes over with `stopCapture` and `startCapture` on a server thread, then closes the old one. When the new one cannot open, the old one keeps running.
- `MCLogRuntime` opens only the database; it captures nothing until `startCapture`.
- The shared `agents.token` and `central_server.token` are never logged.
