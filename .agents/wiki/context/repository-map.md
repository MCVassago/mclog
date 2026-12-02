---
name: Repository Map
description: Orientation for agents, covering the MCLog layout, the Gradle modules, the build commands, the version carrier and the release workflow.
---

# Repository Map

MCLog is a Bukkit-family plugin (SpigotMC, PaperMC, FoliaMC) published as
`MCVassago/mclog`, group `io.github.mcvassago`, root package `io.github.mcvassago.mclog`.

## Modules

| Module | Holds | Server API |
|---|---|---|
| `api` | Model records (`Capture`, `LogEntry`, `LogPlayer`, `LogMatch`), `ILogStore`, `IEmbeddingClient`, `ModelNames`. Published as `mclog-api`. | none |
| `common` | `LogService`, the SQLite, PostgreSQL and central stores, the OpenRouter embedding client, vectors, contents formatting. Published as `mclog-common`. | none |
| `tools` | The MCAgents AI tools and `MCAgentsToolAdapter`. | none |
| `bukkit` | `AbstractMCLogPlugin`, event and packet capture, `/mclog` commands, config, the MCAgents bridge. | `spigot-api` |
| `platforms:spigotmc`, `papermc`, `foliamc` | One `MCLogPlugin` and `PlatformSupport` per server. | that server's API |
| `platforms:engine` | `MCLogEnginePlugin`, shading every module into the universal `MCLog` jar. Not published. | `spigot-api` |

The root `build.gradle` applies the `io.github.mcengine.build-logic` convention plugin.
`settings.gradle` resolves it from GitHub Packages with `GITHUB_ACTOR` and `GITHUB_TOKEN`.

Resources: each `platforms/*/src/main/resources/` holds its own `plugin.yml` and
`config.yml`. The engine jar keeps only its own copy of each.

## Commands

| Command | Purpose |
|---|---|
| `./gradlew build` | Compile every module and run the tests (in `api`, `common`, `tools`, `bukkit`). |
| `./gradlew :platforms:engine:shadowJar` | Build the universal jar. |
| `./gradlew :platforms:engine:exportJar` | Copy the jar to the root `build/`, and to `ENGINE_PLUGIN_JAR_PATH` when set. |

## Version and release

* The version carrier is `project-version` in `gradle.properties`. Every `plugin.yml`
  takes its version from it.
* Release notes live in `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`.
* `.github/workflows/publish.yml` publishes and tags only when a `release/{version}`
  pull request merges into `master`; `release.yml` then drafts the release.

## Local paths

* `.agents/plans/` is git-ignored working space.
* `build/`, `.gradle/` and `**/out/` are generated.

## Human docs

Configuration keys, capture, commands and AI tools are documented in `wiki/`, listed by
[`project-wiki-index.md`](../../index/project-wiki-index.md).
