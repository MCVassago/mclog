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
updated: 2026-12-05
---

# Module Layout

MCLog is a Bukkit-family plugin (SpigotMC, PaperMC, FoliaMC) published as `MCVassago/mclog`, group `io.github.mcvassago`, root package `io.github.mcvassago.mclog`. It is shipped as one universal jar.

## Structure

| Module | Holds | Server API |
|--------|-------|------------|
| `api` | Model records (`Capture`, `LogEntry`, `LogPlayer`, `LogMatch`), `ILogStore`, `IEmbeddingClient`, `ModelNames`. Published as `mclog-api`. | none |
| `common` | `LogService`, the SQLite, PostgreSQL and central stores, the OpenRouter embedding client, vectors, contents formatting. Published as `mclog-common`. | none |
| `tools` | The MCAgents AI tools and `MCAgentsToolAdapter`: [[mcagents-tools]]. | none |
| `bukkit` | `AbstractMCLogPlugin`, event and packet capture, `/mclog` commands, config, the MCAgents bridge. | `spigot-api` |
| `platforms:spigotmc`, `platforms:papermc`, `platforms:foliamc` | One `MCLogPlugin` and `PlatformSupport` per server. | that server's API |
| `platforms:engine` | `MCLogEnginePlugin`, shading every module into the universal `MCLog` jar. Not published. | `spigot-api` |

Package roots under `io.github.mcvassago.mclog`:

- `api`: `model`, `embedding`, `storage`
- `common`: `concurrent`, `central`, `format`, `embedding`, `vector`, `service`, `store`
- `bukkit`: `config`, `platform`, `command`, `capture` (`event`, `network`), `tools`, `bridge`

## Resources

- Each `platforms/*/src/main/resources/` holds its own `plugin.yml` and `config.yml`. The engine jar keeps only its own copy of each.
- Every `plugin.yml` takes its version from `project-version` in `gradle.properties`: [[gradle-build]].
- Human docs for configuration keys, capture, commands and AI tools are in `wiki/`.

## Related

- [[module-boundaries|Module Boundaries]]: what each module may depend on
- [[plugin-config|Plugin Config]]: the `config.yml` keys
