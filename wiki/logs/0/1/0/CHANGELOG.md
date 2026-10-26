# Changelog — 0.1.0

**Released:** 2026-10-26

The first release of MCLog, an asynchronous background logger for Minecraft servers. It
captures server events, commands and packets in both directions, has MCAgents' agent
write them into a log database as readable entries that name every player by name and
UUID, embeds each entry, and lets agents and operators search the log by meaning. One
universal `MCLog` jar runs on SpigotMC, PaperMC and FoliaMC; MCAgents is required.

## Added

- The task record and agent indexes for the bootstrap (#1).
- The multi-project build: the published library modules `api` (`mclog-api`),
  `common` (`mclog-common`) and `bukkit` (`mclog-bukkit`), the unpublished `tools`
  module, the `platforms/spigotmc`, `platforms/papermc` and `platforms/foliamc`
  bootstraps, and `platforms/engine`, which shades the universal jar; Publish and
  Release callers of the shared `MCEngine/actions` workflows (#2).
- The `logs` and `log_embeddings` tables on SQLite and on PostgreSQL with pgvector,
  the OpenRouter embedding client, and `LogService`, which keeps an entry even when
  its embedding fails (#3).
- The MCAgents tools `get_player_uuid`, `get_player_name`, `get_log_contents` (vector
  search) and `get_recent_logs` under the category `mclog`, and the server-only
  `write_log_contents` MCLog's own agent writes with (#4).
- Capture of Bukkit events and of packets in both directions, a bounded background
  queue with a pool of writer threads, the agent batch writer with modes `all` and
  `filter`, `config.yml` with the nine-modality `agents` block, and `/mclog` with
  `help`, `status`, `search`, `recent` and `reload` (#5).
- The wiki: [installation](../../../../installation.md),
  [configuration](../../../../configuration.md), [capture](../../../../capture.md),
  [commands](../../../../commands.md) and [AI tools](../../../../ai-tools.md) (#6).

## Notes

- MCAgents 6.2.0 does not yet expose per-modality settings. Until it does, MCLog reads
  `agents.{modality}` from MCAgents' own `config.yml`, and falls back to
  `openai/text-embedding-3-small` when the embeddings model resolves to nothing or to
  `openrouter/free`.
- Mode `filter` skips a batch when the agent cannot be reached; mode `all` writes it
  as plain entries instead.
