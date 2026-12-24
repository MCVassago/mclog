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
  - platforms/
updated: 2026-12-24
---

# Module Layout

MCLog is a Bukkit-family plugin (SpigotMC, PaperMC, FoliaMC) published as `MCVassago/mclog`, group `io.github.mcvassago`, root package `io.github.mcvassago.mclog`. It is shipped as one universal jar.

## Structure

| Module | Holds | Server API |
|--------|-------|------------|
| `api` | Model records (`Capture`, `LogEntry`, `LogPlayer`, `LogMatch`, `WriteResult`), `ILogStore`, `IEmbeddingClient`, `ModelNames`. Published as `mclog-api`. | none |
| `common` | `MCLogProvider` (the whole API), `LogService`, the SQLite, PostgreSQL and central stores, the OpenRouter embedding client, vectors, contents formatting. Published as `mclog-common`. | none |
| `tools` | The MCAgents AI tools: [[mcagents-tools]]. | none |
| `bukkit` | `MCLogLifecycle` (started by the plugin class on every server), event and packet capture, `/mclog` commands, config. | `spigot-api` |
| `platforms:engine` | `plugin.yml` and `config.yml`; shades every module into the universal `MCLog` jar. Not published. | none |

Package roots under `io.github.mcvassago.mclog`:

- `api`: `model`, `embedding`, `storage`
- `common`: `concurrent`, `central`, `format`, `embedding`, `vector`, `service`, `store`
- `bukkit`: `config`, `command`, `capture` (`event`, `network`), `tools`

## Resources

- `platforms/engine/src/main/resources/` holds the only `plugin.yml` and `config.yml`.
- `plugin.yml` takes its version from `project-version` in `gradle.properties`: [[gradle-build]].
- Human docs for configuration keys, capture, commands and AI tools are in `wiki/`.

## Related

- [[module-boundaries|Module Boundaries]]: what each module may depend on
- [[plugin-config|Plugin Config]]: the `config.yml` keys
