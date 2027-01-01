# MCVassago (`mclog`)

**Asynchronous background logging for Minecraft servers, written and searched by AI**

`mclog` captures server events, commands, and packets in both directions, has an
[MCAgents](https://github.com/MCPaimon/mcagents) agent write each worthwhile capture to a
log database with a vector embedding, and lets agents search that log semantically.

## Project Overview

* **Platform:** [github.com](https://github.com)
* **Organization:** [MCVassago](https://github.com/MCVassago)
* **Repository:** [mclog](https://github.com/MCVassago/mclog)

## Modules

| Module | Published | Role |
|---|---|---|
| `api` | `io.github.mcvassago:mclog-api` | Pure Java contracts and models. |
| `common` | `io.github.mcvassago:mclog-common` | Log stores, embeddings, formatting. |
| `bukkit` | `io.github.mcvassago:mclog-bukkit` | The shared Bukkit plugin core. Holds `plugin.yml` and `DefaultSettings`, and builds the server jar. |
| `tools` | bundled | The MCAgents AI tools. |

## For plugin developers

`MCLogProvider` in `mclog-common` is the whole API of MCLog. Soft-depend on `MCLog` and load it from
the Bukkit services manager. It can `write` an entry, `store` one without an embedding, `search` by meaning, read the `recent` entries,
`count` them, and name the `backend` and `embeddingModel`. `/mclog reload` replaces it, so look it up
at every use.

## Ask the AI

`/mclog ask <text>` asks the AI one question, and `/mclog chat` starts a conversation. The AI gets only the tools of MCLog that you
may use, so an answer costs few tokens. Operators can change settings this way too. It needs MCAgents and MCAgentsChat. See
[Ask the AI](wiki/commands.md#ask-the-ai) and [the settings](wiki/configuration.md).

## Build

```bash
./gradlew build
```

The universal jar is `build/libs/MCLog-{version}.jar`. MCLog requires
MCLibs and MCAgents on the server.

## Documentation

[Installation](wiki/installation.md) · [Configuration](wiki/configuration.md) ·
[Capture](wiki/capture.md) · [Commands](wiki/commands.md) · [AI tools](wiki/ai-tools.md)

## Skills

One self-contained guide for each job another plugin has with MCLog:

- [mclog-write-entry](skills/mclog-write-entry/SKILL.md): add an entry
- [mclog-search-entries](skills/mclog-search-entries/SKILL.md): search by meaning
- [mclog-read-recent-entries](skills/mclog-read-recent-entries/SKILL.md): read the newest entries
- [mclog-read-status](skills/mclog-read-status/SKILL.md): count, database and model

## License

MCLog is open core. You may use, change and sell it under the
[MCVassago Open Core License](LICENSE), which is the MIT License with one added condition: if
you build on it, fork it, distribute it or sell it, say where the original comes from and
link to <https://github.com/MCVassago/mclog>.
[Read what this means](https://mcengine.github.io/license/).
