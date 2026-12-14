---
name: Permission Nodes
description: The rule that every MCLog command and non-public AI tool is guarded by a node under mcvassago.mclog.
tags:
  - agents/domain
  - area/commands
related:
  - "[Add a Subcommand](../skills/add-subcommand/SKILL.md)"
  - "[Add an AI Tool](../skills/add-ai-tool/SKILL.md)"
source-paths:
  - bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/Permissions.java
  - platforms/engine/src/main/resources/plugin.yml
updated: 2026-12-05
---

# Permission Nodes

## Rules and Invariants

- Every `/mclog` subcommand requires its own node under `mcvassago.mclog`, and each one grants `mcvassago.mclog.use`. Nodes are declared in `bukkit/.../Permissions.java` and in all four `plugin.yml` files. ^subcommand-node-rule
- Every AI tool has a node. `PluginTool#getPermission()` defaults to `mcvassago.mclog.tool.<tool_name>`. A tool that reads the log uses `mcvassago.mclog.search` instead. ^tool-node-rule
- A new node is added to all four `plugin.yml` files in the same change.
- Command and search nodes default to op. Only `get_player_name` and `get_player_uuid` default to `true`.

The node table for operators is in `wiki/commands.md` and `wiki/ai-tools.md`. Procedures: [Add a Subcommand](../skills/add-subcommand/SKILL.md), [Add an AI Tool](../skills/add-ai-tool/SKILL.md).
