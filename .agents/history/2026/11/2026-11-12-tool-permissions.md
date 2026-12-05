---
name: 2026-11-12 Tool Permissions
description: Task record for giving every MCLog AI tool a permission node that MCAgents 6.9.0 filters a player's tool list by, released as 0.5.0.
tags:
  - agents/history
  - area/tools
date: 2026-11-12
---

# Tool permissions

**Status:** done

*Opened on project version 0.4.1; closed on 0.5.0.*

## Goal

A player never spends tokens on MCLog tool definitions they cannot use. MCAgents 6.9.0
offers a player only the tools they are OP for or hold the node of, and checks the node
again when a tool runs; this plugin names the node of each of its tools.

## Objective

* `PluginTool#getPermission()` exists, defaulting to `mcvassago.mclog.tool.<tool_name>`, and the
  MCAgents adapter answers `getPermission` with it.
* Tools that already guard their action with a node return that node instead.
* Every node is declared in the engine, spigotmc, papermc and foliamc `plugin.yml`.
* Older MCAgents versions keep working: they never ask for the node.
* `./gradlew build` passes; Publish and Release are green on 0.5.0.

## Nodes

| Tool | Node | Default |
|---|---|---|
| `get_player_name` | `mcvassago.mclog.tool.get_player_name` | `true` |
| `get_player_uuid` | `mcvassago.mclog.tool.get_player_uuid` | `true` |
| `get_log_contents` | `mcvassago.mclog.search` | `op` |
| `get_recent_logs` | `mcvassago.mclog.search` | `op` |
| `write_log_contents` | `mcvassago.mclog.tool.write_log_contents` | `false` |

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Node names | `mcvassago.mclog.tool.<tool_name>` for tools every player may use; an existing node for a tool that already had one. |
| Version | `0.5.0`: new nodes and a new default method, nothing breaks. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Record the plan | `plan/tool-permissions` | #22 |
| 2 | Name a permission node for every tool | `feat/tool-permissions` | #23 |
| 3 | Release 0.5.0 | `release/0.5.0` | #24 |

## Progress

### Task 1 — plan/tool-permissions

Record opened. Nothing built yet.

### Task 2 — feat/tool-permissions

* `PluginTool#getPermission()` defaults to `mcvassago.mclog.tool.<tool_name>`; the MCAgents adapter
  answers `getPermission` with it.
* `get_log_contents` and `get_recent_logs` return `mcvassago.mclog.search`, which they already required; `write_log_contents` keeps the default node, declared `default: false` because only the server may run it.
* All four `plugin.yml` declare the nodes in the table above.
* `wiki/ai-tools.md` documents the nodes.

### Task 3 — release/0.5.0

`project-version` 0.5.0, `wiki/logs/0/5/0/CHANGELOG.md`, record closed.
