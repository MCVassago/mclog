---
name: MCAgents AI Tools
description: The AI tools MCLog registers with MCAgents, how they are guarded, and how the tools module reaches the server only through a port.
tags:
  - agents/domain
  - area/tools
related:
  - "[[permission-nodes]]"
  - "[Add an AI Tool](../skills/add-ai-tool/SKILL.md)"
  - "[[module-boundaries]]"
source-paths:
  - tools/src/main/java/io/github/mcvassago/mclog/tools/
  - bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/tools/
  - bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/MCLogLifecycle.java
updated: 2026-12-25
---

# MCAgents AI Tools

The `tools` module holds the tools offered to MCAgents under the category `mclog`. Operator-facing tables are in `wiki/ai-tools.md`.

## Structure

| Class | Tool name | Audience |
|-------|-----------|----------|
| `GetPlayerUuidTool` | `get_player_uuid` | The server or any online player |
| `GetPlayerNameTool` | `get_player_name` | The server or any online player |
| `GetLogContentsTool` | `get_log_contents` | The server, an operator, or a holder of `mcvassago.mclog.search` |
| `GetRecentLogsTool` | `get_recent_logs` | The server, an operator, or a holder of `mcvassago.mclog.search` |
| `WriteLogContentsTool` | `write_log_contents` | MCLog's own agent only; never registered |

Support classes: `LogTools` (registration), `ToolAccess` (`anyone`, `operatorOr`, `serverOnly`), `LogArguments` (required text and id lists), `OpenBatches`, `LogToolPort`. `AgentTool`, `ToolCaller` and `ToolArguments` come from MCLibs. `MCLogLifecycle` registers the tools. `bukkit/.../tools/BukkitLogToolPort` implements the port. The tools read and write the log through `port.log()`, the `MCLogProvider`.

## Rules and Invariants

- Tools reach the server only through `LogToolPort`; `tools` imports no server type: [[module-boundaries]].
- `write_log_contents` accepts only the server caller and an open batch id, so nobody else can forge entries: [[0002-agent-writes-log-through-one-tool]].
- Text read from the log goes out after `LogTools.UNTRUSTED`, because players wrote parts of it.
- Permission check order for a player: operator first, then the node, else denied. Nodes: [[permission-nodes]].
- Add a tool with [Add an AI Tool](../skills/add-ai-tool/SKILL.md).
