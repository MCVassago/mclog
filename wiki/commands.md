# Commands

`/mclog <help|status|search|recent|reload>`. Every node defaults to op.

| Command | Node | What it does |
|---|---|---|
| `/mclog help` | `mcvassago.mclog.help` | Lists the subcommands. |
| `/mclog status` | `mcvassago.mclog.status` | Mode, backend, entry count, the embedding model, the queue (waiting, writing, dropped) and the writer's counts (agent batches, plain entries, skipped captures). |
| `/mclog search <query>` | `mcvassago.mclog.search` | The ten entries closest in meaning to the query, with their similarity. |
| `/mclog recent [count]` | `mcvassago.mclog.search` | The newest entries, ten by default, at most twenty. |
| `/mclog reload` | `mcvassago.mclog.reload` | Rereads `config.yml` and restarts the capture with it. |

`mcvassago.mclog.*` grants all four. `mcvassago.mclog.search` also lets a player use the
log-reading [AI tools](ai-tools.md).
