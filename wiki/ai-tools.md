# AI tools

MCLog registers four tools with MCAgents under the category `mclog`, so any agent on
the server can look players up and read the log. A fifth tool is used only by MCLog's
own agent. The binding is made at runtime by reflection.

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
| `write_log_contents` | `batch_id`, `capture_ids`, `contents` (all required). Stores one entry covering those captures of the open batch. |

`get_log_contents` embeds the query with the configured `embeddings` model and searches
the entries embedded with the same model. Players are looked up in the server's own
player cache; MCLog never calls Mojang's API.
