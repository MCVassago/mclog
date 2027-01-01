---
name: Module Layout
description: The Gradle modules of MCLog, what each holds, and which resources live where.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[module-boundaries]]"
  - "[[gradle-build]]"
source-paths:
  - settings.gradle
  - api/
  - common/
  - tools/
  - bukkit/
updated: 2026-12-26
---

# Module Layout

MCLog is a Bukkit-family plugin (SpigotMC, PaperMC, FoliaMC) published as `MCVassago/mclog`, group `io.github.mcvassago`, root package `io.github.mcvassago.mclog`. It is shipped as one universal jar.

## Structure

| Module | Holds | Server API |
|--------|-------|------------|
| `api` | Model records (`Capture`, `LogEntry`, `LogPlayer`, `LogMatch`, `WriteResult`), `ILogStore`, `IEmbeddingClient`, `ModelNames`. Published as `mclog-api`. | none |
| `common` | `MCLogProvider` (the whole API), `LogService`, the SQLite, PostgreSQL and central stores, the OpenRouter embedding client, vectors, contents formatting. Published as `mclog-common`. | none |
| `tools` | The MCAgents AI tools: [[mcagents-tools]]. | none |
| `bukkit` | `MCLogLifecycle` (started by the plugin class on every server), event and packet capture, `/mclog` commands, config. Holds `plugin.yml` and `DefaultSettings`, and builds the server jar. | `spigot-api` |

Package roots under `io.github.mcvassago.mclog`:

- `api`: `model`, `embedding`, `storage`
- `common`: `concurrent`, `central`, `format`, `embedding`, `vector`, `service`, `store`
- `bukkit`: `config`, `command`, `capture` (`event`, `network`), `tools`

## Resources

- `bukkit/src/main/resources/` holds the only `plugin.yml` and `DefaultSettings`.
- `plugin.yml` takes its version from `project-version` in `gradle.properties`: [[gradle-build]].
- Human docs for configuration keys, capture, commands and AI tools are in `wiki/`.

## Related

- [[module-boundaries|Module Boundaries]]: what each module may depend on
- [[plugin-config|Plugin Config]]: the `DefaultSettings` keys
