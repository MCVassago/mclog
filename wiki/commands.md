# Commands

`/log` is a short name of `/mclog`.

`/mclog <help|status|search|recent|reload|ask|chat|version check>`. The nodes that show the log default to op: the log records
what every player did, so nothing in it is for players by default.

The command itself is declared with `permission: mcvassago.mclog.use`. Every subcommand
node grants `mcvassago.mclog.use` as a child, so granting one subcommand node is enough to
run that subcommand. Each subcommand then checks its own node before it runs, and the help
menu and tab completion list only the subcommands the sender holds the node for.

| Command | Node | Default | What it does |
|---|---|---|---|
| `/mclog` | `mcvassago.mclog.use` | op | The command itself; with no subcommand it shows the help menu. |
| `/mclog help` | `mcvassago.mclog.help` | op | Lists the subcommands the sender may use. |
| `/mclog status` | `mcvassago.mclog.status` | op | Mode, backend, entry count, the embedding model, the queue (waiting, writing, dropped) and the writer's counts (agent batches, plain entries, skipped captures). |
| `/mclog search <query>` | `mcvassago.mclog.search` | op | The ten entries closest in meaning to the query, with their similarity. |
| `/mclog recent [count]` | `mcvassago.mclog.search` | op | The newest entries, ten by default, at most twenty. |
| `/mclog reload` | `mcvassago.mclog.reload` | op | Rereads the settings and changes to them without a gap. When the new settings do not work, the old ones stay in use. |
| `/mclog version check` | `mcvassago.mclog.version` | op | Checks for a newer version, see [Version check](#version-check). |

`mcvassago.mclog.*` grants all of them. `mcvassago.mclog.search` also lets a player use the
log-reading [AI tools](ai-tools.md) `get_log_contents` and `get_recent_logs`.

## Ask the AI

| Command | Permission | What it does |
| --- | --- | --- |
| `/mclog ask <text>` | `mcvassago.mclog.ask` | Asks the AI one question or gives it one task. |
| `/mclog chat [text]` | `mcvassago.mclog.chat` | Starts a conversation. Write in the chat, and type `exit` to end it. |

These need MCAgents and MCAgentsChat. The AI gets only the tools of this plugin that you may use yourself, so an answer
costs few tokens. It asks before it changes something, as your `/agents mode` says. Wait for an answer before you send
the next message. Everyone has both permissions, but the AI reads the log only for a player who may read it.
Changing settings also needs `mcvassago.mclog.settings`, which operators have.

## Event and audit log

MCLog writes what happens to the log of MCLibs. `/mclog log events` shows it, and `/mclog log audit` shows who changed what.
Both need `mcvassago.mclog.log`, which operators have. Whoever has it can also ask the AI, with `/mclog ask`.

| Entry | Log | What it says |
| --- | --- | --- |
| `capture.started` | event | MCLog started to capture: the database, the mode and how long entries are kept. |
| `entries.deleted` | event | Old captured entries were deleted, and how many. |

Every use of a command, every menu a player opens, every use of an AI tool, each changed setting, failed and slow
database calls, warnings, the start and the stop are written too. The log never holds chat, passwords, tokens, keys,
addresses, coordinates or items. [The log of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/logs.md)
explains the filters and how long entries are kept.

## Version check

`/mclog version check` compares the running version with the newest `v{version}` tag of
[MCVassago/mclog](https://github.com/MCVassago/mclog) and tells you the result. The plugin does the same
once after every server start, and writes the result to the server log. A `/reload` does not
repeat it. The command needs `mcvassago.mclog.version`, which operators have by default.
