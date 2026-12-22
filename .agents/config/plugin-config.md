---
name: Plugin Config
description: How MCLog reads config.yml, the enable switch and capture mode, and where the shipped copy lives.
tags:
  - agents/domain
  - area/config
related:
  - "[Add a Subcommand](../skills/add-subcommand/SKILL.md)"
  - "[[0005-disabled-by-default]]"
source-paths:
  - bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/config/
  - platforms/engine/src/main/resources/config.yml
updated: 2026-12-22
---

# Plugin Config

Operator-facing keys, defaults and meaning are in `wiki/configuration.md`. This file records the rules code must keep.

## Structure

| Path | Role |
|------|------|
| `bukkit/.../config/LogConfig.java` | Reads `config.yml` into settings records |
| `bukkit/.../config/AgentsSettings.java`, `MCAgentsGlobal.java` | The `agents` block and the `global` value resolved from MCAgents |
| `platforms/engine/src/main/resources/config.yml` | The shipped copy |

## Rules and Invariants

- The shipped `config.yml` has `enable: false`, and a missing `enable` key is read as `false`: [[0005-disabled-by-default]]. ^enable-rule
- While `enable` is `false` the plugin logs one warning and disables itself: no capture, database or command.
- `mode` is `all` or `filter`: see [[capture-pipeline]].
- A new key goes into `LogConfig.read` and into the shipped `config.yml` in the same change.
- `/mclog reload` closes the running capture after it writes what it holds and starts a new one with the new settings.
- `agents.token` and `central_server.token` are never logged.
