---
name: Permission Nodes
description: The rule that every MCLog command and non-public AI tool is guarded by a node under mcvassago.mclog.
---

# Permission Nodes

* Every `/mclog` subcommand requires its own node under `mcvassago.mclog`, and each one
  grants `mcvassago.mclog.use`. Nodes are declared in `bukkit/.../Permissions.java` and in
  all four `plugin.yml` files.
* Every AI tool has a node. `PluginTool#getPermission()` defaults to
  `mcvassago.mclog.tool.<tool_name>`. A tool that reads the log uses
  `mcvassago.mclog.search` instead.
* A new node is added to all four `plugin.yml` files in the same change.

The node table for operators is in `wiki/commands.md` and `wiki/ai-tools.md`.
