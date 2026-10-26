# Installation

## Requirements

* A SpigotMC, PaperMC or FoliaMC server on Minecraft 26.3, running Java 25.
* [MCAgents](https://github.com/MCPaimon/mcagents), installed and enabled. MCLog
  declares it as a hard dependency: its agent writes the log entries and its tool
  registry serves MCLog's [AI tools](ai-tools.md).
* An OpenRouter API key, set in MCAgents (`agents.token`) or in MCLog's own
  `config.yml`. It pays for the agent and for the embeddings.
* For PostgreSQL storage: PostgreSQL with the
  [pgvector](https://github.com/pgvector/pgvector) extension. SQLite needs nothing.

## Install

1. Download `MCLog-{version}.jar` from the repository's GitHub release.
2. Put it in `plugins/` next to MCAgents and start the server once.
   `plugins/MCLog/config.yml` is written and logging starts in mode `all` on SQLite.
3. Adjust `config.yml` if needed (see [Configuration](configuration.md)) and run
   `/mclog reload`.
4. Grant `mcvassago.mclog.search` to whoever may read the log. Operators hold every
   node by default (see [Commands](commands.md)).

The same jar runs on every supported server: it detects Folia, then Paper, and falls back
to Spigot. The server downloads HikariCP and the PostgreSQL driver from Maven Central
on first start (`libraries` in `plugin.yml`); nothing else is bundled.

## Build from source

```
./gradlew build
```

The universal jar is `platforms/engine/build/libs/MCLog-{version}.jar`; it is also
copied to `build/`. Set `ENGINE_PLUGIN_JAR_PATH` to a test server's `plugins` folder and
the build copies it there too.

## Modules

| Module | Contents | Published |
|---|---|---|
| `api` | Models (`LogEntry`, `LogMatch`, `LogPlayer`, `Capture`), `ILogStore`, `IEmbeddingClient`, `ModelNames`. | `io.github.mcvassago:mclog-api` |
| `common` | SQLite and PostgreSQL stores, the OpenRouter embedding client, `LogService`, `Contents`. | `io.github.mcvassago:mclog-common` |
| `bukkit` | The plugin core: config, MCAgents bridge, capture, queue, agent writer, command. | `io.github.mcvassago:mclog-bukkit` |
| `tools` | The AI tools, written against a local mirror of MCAgents' `AITool`. | Bundled only |
| `platforms/*` | The Spigot, Paper and Folia entry points, and the `engine` that shades the universal jar. | Bundled only |

MCLog is never compiled against MCAgents: every call into it is made by reflection, so
one MCLog build works across MCAgents releases.
