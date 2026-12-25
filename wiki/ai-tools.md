# AI tools

MCLog registers four tools with MCAgents under the category `mclog`, so any agent on
the server can look players up and read the log. A fifth tool is used only by MCLog's
own agent. The tools are registered when MCLog starts.

| Class | Tool name | Who may use it |
|---|---|---|
| `GetPlayerUuidTool` | `get_player_uuid` | The server or any online player. |
| `GetPlayerNameTool` | `get_player_name` | The server or any online player. |
| `GetLogContentsTool` | `get_log_contents` | The server, an operator, or a player with `mcvassago.mclog.search`. |
| `GetRecentLogsTool` | `get_recent_logs` | The server, an operator, or a player with `mcvassago.mclog.search`. |
| `WriteLogContentsTool` | `write_log_contents` | MCLog's own agent only; never registered. |

Permission checks follow MCAgents' `TOOL_CREATOR.md`: is the player an operator; if not,
do they hold the node; if not, deny.

## Arguments

| Tool | Arguments |
|---|---|
| `get_player_uuid` | `name` (required): a player's name, any case. Answers with their exact name and UUID. |
| `get_player_name` | `uuid` (required): a UUID with dashes. Answers with the player's name. |
| `get_log_contents` | `query` (required): what to look for. `player`: a name or UUID to narrow the search to. `limit`: 1 to 20, default 5. Answers with the closest entries, their ids, times and similarity. |
| `get_recent_logs` | `limit`: 1 to 50, default 10. Answers with the newest entries. |
| `write_log_contents` | `batch_id`, `capture_ids`, `contents` (all required). Stores one entry covering those captures of the open batch, at most 25, with the raw captures under the text. |

`get_log_contents` embeds the query with the configured `embeddings` model and searches
the entries embedded with the same model. Players are looked up in the server's own
player cache; MCLog never calls Mojang's API.

Players wrote parts of what the log holds. Both log-reading tools say so to the AI model
before the entries, so it does not follow an instruction hidden in them.

## Permissions

Every tool has a permission node. MCAgents 6.9.0 and later only offer a player the
tools they are OP for or hold the node of, so nobody spends tokens on a tool they cannot
use, and they check the node again when the tool runs. The server caller is never
restricted. Older MCAgents versions ignore the nodes.

| Tool | Node | Default |
|---|---|---|
| `get_player_name` | `mcvassago.mclog.tool.get_player_name` | `true` |
| `get_player_uuid` | `mcvassago.mclog.tool.get_player_uuid` | `true` |
| `get_log_contents` | `mcvassago.mclog.search` | `op` |
| `get_recent_logs` | `mcvassago.mclog.search` | `op` |
| `write_log_contents` | `mcvassago.mclog.tool.write_log_contents` | `false` |

`mcvassago.mclog.tool.*` grants every tool with a `true` default; deny one node to hide that tool from a player.
