---
name: 2026-10-26 MCLog Bootstrap
description: Task record for the initial MCLog build, the agreed plan and one entry per task, through the first release.
tags:
  - agents/history
  - area/project
date: 2026-10-26
---

# MCLog bootstrap

**Status:** complete

## Goal

An asynchronous background logging plugin for SpigotMC, PaperMC and FoliaMC that
captures server events, commands and packets in both directions, has an MCAgents agent
write each worthwhile capture to a log database with a vector embedding, and lets
agents search that log semantically.

## Objective

* `./gradlew build` passes on the multi-project build, laid out like MCPackage and
  MCIdentity, with `platforms:engine` shading the universal jar.
* MCLog depends on MCAgents only (`depend: [MCAgents]`).
* `mode: all` writes every capture through the agent; `mode: filter` has the agent judge
  each capture and write only the important ones.
* Incoming and outgoing packets are captured per player, including output other plugins
  send that no Bukkit event reports.
* Every entry names each involved player by exact name and UUID.
* Each entry gets an embedding from the configured embedding model, stored in
  `log_embeddings`; `get_log_contents` searches by vector similarity.
* `config.yml` carries `mode` and the nine-modality `agents` block, all `global`.
* Thin Publish/Release callers of the shared MCEngine/actions workflows; the first
  release published.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| First version | `0.1.0`; `0.0.0` until the release task. |
| How MCLog reaches MCAgents | Reflection, like every other plugin: MCPaimon's GitHub Packages registry is not readable from MCVassago's CI. `depend: [MCAgents]` makes it a hard dependency at load time. |
| Published modules | `api`, `common`, `bukkit` (as in MCPackage); `tools` and `platforms:*` are bundled into the engine jar only. |
| How "the agent writes the log" | The agent is sent each batch of captures with exactly one tool, `write_log_contents`, through `MCAgentsProvider#sendPromptWithTools`; the tool inserts the row and its embedding. The tool only accepts the server caller and an open batch id, so nobody else can forge entries. |
| Guaranteeing player names and UUIDs | The prompt requires them, and `write_log_contents` appends `Name (uuid)` for any involved player the agent left out. |
| A capture the agent did not write | `all` mode writes it with a plain formatter as a fallback (`agent.fallback_write`, default true); `filter` mode drops it as unimportant. |
| Packet capture | A Netty duplex handler inserted before `packet_handler` in each player's channel, found by reflection by field type (mapping independent); `compileOnly` netty, provided by the server. Noisy packets are excluded by a configurable name filter. |
| Database | `sqlite` (default, embeddings as JSON text, cosine similarity in Java) and `postgresql` (the reference schema with pgvector `VECTOR(1536)`, `<=>` search). Drivers via plugin.yml `libraries`. |
| Embeddings | OpenRouter's `/api/v1/embeddings`, model from `agents.embeddings`. `global` resolves from MCAgents; when that is blank or `openrouter/free` (a chat router, not an embedding model) MCLog uses `openai/text-embedding-3-small`, which returns 1536 dimensions. |
| Which modality does what | `text` formats entries, `decisions` judges importance in `filter` mode, `embeddings` embeds. |
| Tool audience | `get_player_uuid` / `get_player_name`: any player or the server. `get_log_contents` / `get_recent_logs`: the server, an operator, or a player with `mcvassago.mclog.search` (OP first, then the node, else denied). `write_log_contents`: the server caller only. |
| Permission nodes | `mcvassago.mclog.{help,search,status,reload}` default op, wildcard `mcvassago.mclog.*`. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `chore/mclog-plan` | #1 |
| 2 | Gradle multi-project build and CI callers | `build/gradle` | #2 |
| 3 | Log storage and embeddings | `feat/storage` | #3 |
| 4 | AI tools | `feat/tools` | #4 |
| 5 | Capture, agent pipeline and `/mclog` | `feat/capture` | #5 |
| 6 | Wiki and README | `docs/wiki` | #6 |
| 7 | Release | `release/0.1.0` | #7 |

## Progress

### Task 1 — chore/mclog-plan

* Added `.gitignore` (with `.agents/plans/` excluded), `.gitattributes`, `AGENTS.md`, the
  root and memory indexes, and this record.
* Next: task 2 adds the Gradle build at `project-version=0.0.0` and the workflows.

### Task 2 — build/gradle

* `settings.gradle`, root `build.gradle`, `gradle.properties` (`project-version=0.0.0`)
  and the wrapper, mirroring MCPackage. Modules `api`, `common`, `tools`, `bukkit`,
  `platforms:{spigotmc,papermc,foliamc,engine}`; the engine shades every module into
  `MCLog-{version}.jar` and keeps only its own `plugin.yml`/`config.yml`.
* Published: `api`, `common`, `bukkit` (`io.github.mcvassago:mclog-*`). Bundled only:
  `tools` and the platform modules.
* Compile-only, never shaded: Gson (server), HikariCP and PostgreSQL (plugin.yml
  `libraries`), Netty (server). No MCAgents artifact anywhere.
* Skeleton bootstrap: `AbstractMCLogPlugin`, `PlatformSupport` and the four entry
  points; `plugin.yml` has `depend: [MCAgents]`.
* `.github/workflows/publish.yml` and `release.yml` call
  `MCEngine/actions/.github/workflows/{publish,release}.yml@master`.
* Next: task 3 adds the log storage and embeddings.

### Task 3 — feat/storage

* `api`: `LogException`, `ModelNames` (normalize `{platform}/{model}`, default
  `openai/text-embedding-3-small`), models `LogEntry`, `LogMatch`, `LogPlayer`
  (`label()` = `Name (uuid)`), `Capture`, and the `ILogStore` / `IEmbeddingClient`
  contracts.
* `common`: `SqliteLogStore` (reference schema adapted; embeddings as `[a,b]` text,
  cosine in Java), `PostgresLogStore` (reference schema verbatim, pgvector
  `VECTOR(1536)`, `<=>` search, HikariCP), `Vectors`, `OpenRouterEmbeddingClient`
  over `HttpPoster`/`JdkHttpPoster`, `Contents` (plain entries, player-naming rule),
  `LogService` + `EmbeddingTarget` (store, then embed; an embedding failure keeps the
  entry).
* Tests: `ModelNamesTest`, `SqliteLogStoreTest`, `VectorsTest`,
  `OpenRouterEmbeddingClientTest`, `ContentsTest`, `LogServiceTest`.
* Next: task 4 adds the AI tools.

### Task 4 — feat/tools

* `PluginTool`, `ToolCaller` and `MCAgentsToolAdapter` mirror MCAgents' `AITool` and
  bind it by reflection, as MCPackage does. `LogToolPort` is the server side in plain
  data; `ToolAccess` applies TOOL_CREATOR.md's op → permission → deny workflow.
* Registered under category `mclog`: `get_player_uuid`, `get_player_name` (anyone),
  `get_log_contents` (vector search, optional player) and `get_recent_logs` (operator
  or `mcvassago.mclog.search`).
* `write_log_contents` is server only and never registered: MCLog hands it to its own
  agent per batch (`OpenBatches`), accepts only capture numbers in the open batch, and
  appends `Name (uuid)` for any involved player the agent left out.
* Tests: `LogToolsTest` (5).
* Next: task 5 adds the capture pipeline, config and command.

### Task 5 — feat/capture

* `config.yml` (all four platforms): `enable`, the requested `mode` block verbatim, the
  nine-modality `agents` block (all `global`), `database`, `queue`, `capture`.
* `config/`: `AgentsSettings` and `MCAgentsGlobal` copied from MCPackage 0.4.0;
  `LogConfig` with `Mode` and `PacketFilter`.
* `bridge/MCAgentsBridge`: reflection on `registerTool`, `registerCategory` and
  `sendPromptWithTools(AICredential, String, List, BiFunction)`, run as the `server`
  caller.
* `capture/`: `CaptureQueue` (bounded, never blocks; one flusher and N writer
  threads), `EventCapture` (join, quit, kick, chat, player and console commands,
  death, game mode, world; sensitive commands redacted), `PacketCapture` (Netty
  handler before `packet_handler`, channel found by type; reads fields, flattens chat
  components), `BatchWriter` (mode `all`: text model, plain fallback for anything left
  out; mode `filter`: decisions model, unjudged batches skipped and counted).
* Embeddings use `agents.embeddings`, falling back to `openai/text-embedding-3-small`
  when it resolves blank or to `openrouter/free`.
* `/mclog help|status|search|recent|reload`; nodes `mcvassago.mclog.*`, all op.
* Tests: `LogConfigTest`, `TargetsTest`, `CaptureTest` (12).
* Next: task 6 writes the wiki.

### Task 6 — docs/wiki

* `wiki/installation.md`, `configuration.md`, `capture.md`, `commands.md`,
  `ai-tools.md`, indexed by the new `.agents/index/project-wiki-index.md` (routed from
  the root index). README links them.
* Next: task 7 sets `project-version=0.1.0` and records the release.

### Task 7 — release/0.1.0

* `project-version=0.1.0` and `wiki/logs/0/1/0/CHANGELOG.md`.
* Pull requests: #1 plan, #2 build, #3 storage, #4 tools, #5 capture, #6 wiki, #7
  release, merged in that order with rebase.
* Status: complete; released by merging #7.
