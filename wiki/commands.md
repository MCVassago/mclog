# Commands

`/mclog <help|status|search|recent|reload|version check>`. Every node defaults to op: the log records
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
| `/mclog reload` | `mcvassago.mclog.reload` | op | Rereads `config.yml` and changes to it without a gap. When the new settings do not work, the old ones stay in use. |
| `/mclog version check` | `mcvassago.mclog.version` | op | Checks for a newer version, see [Version check](#version-check). |

`mcvassago.mclog.*` grants all of them. `mcvassago.mclog.search` also lets a player use the
log-reading [AI tools](ai-tools.md) `get_log_contents` and `get_recent_logs`.

## Version check

`/mclog version check` compares the running version with the newest `v{version}` tag of
[MCVassago/mclog](https://github.com/MCVassago/mclog) and tells you the result. The plugin does the same
once after every server start, and writes the result to the server log. A `/reload` does not
repeat it. The command needs `mcvassago.mclog.version`, which operators have by default.
