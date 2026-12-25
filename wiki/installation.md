# Installation

## Requirements

* A SpigotMC, PaperMC or FoliaMC server on Minecraft 26.3 or 26.4, running Java 25.
* [MCLibs](https://github.com/MCEngine/plugin-libs) 0.7.0 or newer, which holds the code
  MCEngine family plugins share.
* [MCAgents](https://github.com/MCPaimon/mcagents) 7.0.0 or newer, installed and enabled. MCLog
  declares it as a hard dependency: its agent writes the log entries and its tool
  registry serves MCLog's [AI tools](ai-tools.md).
* An API key of OpenRouter, or of the service `openrouter.url` of MCAgents names, set in MCAgents (`agents.token`) or in MCLog's own
  `config.yml`. It pays for the agent and for the embeddings.
* For PostgreSQL storage: PostgreSQL with the
  [pgvector](https://github.com/pgvector/pgvector) extension. SQLite needs nothing.

## Install

1. Download `MCLog-{version}.jar` from the repository's GitHub release.
2. Put it in `plugins/` next to MCLibs and MCAgents, and start the server once.
   `plugins/MCLog/config.yml` is written and logging starts in mode `all` on SQLite.
3. Adjust `config.yml` if needed (see [Configuration](configuration.md)) and run
   `/mclog reload`.
4. Grant `mcvassago.mclog.search` to whoever may read the log. Operators hold every
   node by default (see [Commands](commands.md)).

The same jar runs on every supported server: MCLibs detects Folia and schedules
work the way the server needs. HikariCP and the PostgreSQL driver come with
MCLibs: the server downloads them from Maven Central on the first start.

## Build from source

```
./gradlew build
```

Set `GITHUB_ACTOR` and `GITHUB_TOKEN` first: the MCLibs libraries come from GitHub
Packages, which asks for a login even for public packages.

The universal jar is `build/libs/MCLog-{version}.jar`.

## Modules

| Module | Contents | Published |
|---|---|---|
| `api` | Models (`LogEntry`, `LogMatch`, `LogPlayer`, `Capture`), `ILogStore`, `IEmbeddingClient`, `ModelNames`. | `io.github.mcvassago:mclog-api` |
| `common` | `MCLogProvider` (the whole API), SQLite and PostgreSQL stores, the OpenRouter embedding client, `LogService`, `Contents`. | `io.github.mcvassago:mclog-common` |
| `bukkit` | The plugin core: config, capture, queue, agent writer, command. Holds `plugin.yml` and `config.yml`, and builds the server jar. | `io.github.mcvassago:mclog-bukkit` |
| `tools` | The AI tools. | Bundled only |

MCLog uses MCAgents through the interface MCLibs defines, and MCAgents registers itself
as that service when it starts.
