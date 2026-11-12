# Changelog — 0.5.0

**Released:** 2026-11-12

A minor release. Every MCLog AI tool names a permission node, so MCAgents 6.9.0 and
later only offer a player the tools they may use and no tokens go on the rest.

## Added

- `PluginTool#getPermission()`, answered to MCAgents through the tool adapter (#23).
- `mcvassago.mclog.tool.get_player_name` (`default: true`) for `get_player_name` (#23).
- `mcvassago.mclog.tool.get_player_uuid` (`default: true`) for `get_player_uuid` (#23).
- `mcvassago.mclog.tool.write_log_contents` (`default: false`) for `write_log_contents` (#23).

## Changed

- `get_log_contents` is only offered to operators and holders of `mcvassago.mclog.search` (#23).
- `get_recent_logs` is only offered to operators and holders of `mcvassago.mclog.search` (#23).

## Upgrading

Drop in the new jar. Players keep the tools they have today; deny a node to hide one.
Older MCAgents versions ignore the nodes.
