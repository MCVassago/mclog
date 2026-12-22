---
name: 2026-12-22 Plugin Optimization
description: Task record for building MCLog with build-logic 0.3.0 from one platform module and moving its shared code to MCLibs; closes with release 0.6.0.
tags:
  - agents/history
  - area/build
date: 2026-12-22
---

# Plugin Optimization

**Status:** done, merged through release 0.6.0

## Goal

Less code to maintain: the build comes from the convention plugin, one platform module is left, and code other MCEngine family plugins also carry comes from the MCLibs plugin.

## Tasks

| # | Title | Branch |
|---|---|---|
| 1 | Build with the convention plugin only | `build/convention-plugin` |
| 2 | Use MCLibs for shared code | `refactor/single-responsibility` |
| 3 | Release 0.6.0 | `release/0.6.0` |

## Progress

### Task 1: build/convention-plugin

- `io.github.mcengine.build-logic` 0.3.0 comes from the Gradle Plugin Portal and supplies the dependencies, `plugin.yml` expansion and the shaded jar that each module configured before.
- `platforms/spigotmc`, `platforms/papermc` and `platforms/foliamc` are gone. Only the engine jar was ever shipped. Their schedulers moved to `bukkit` (`BukkitPlatformSupport`) and `platforms/engine` (`FoliaPlatformSupport`).
- `exportJar` and `ENGINE_PLUGIN_JAR_PATH` are gone; the GitHub release ships the jar.
- `./gradlew build` passes, and the engine jar holds the same resources and classes as before apart from the removed entry points.

### Task 2: refactor/single-responsibility

- MCLibs replaces the tool mirror and its reflective adapter, `MCAgentsBridge`, `AgentsSettings`, `MCAgentsGlobal`, the platform schedulers and the HTTP half of `CentralHttp`: [[0007-shared-code-from-mclibs]].
- One entry point is left, `MCLogPlugin` in `bukkit`; `platforms/engine` holds only resources.
- The old `agents.model` key is no longer read. Tool names, permission nodes and every other setting are unchanged.
- `BatchWriterTest` proves the agent is prompted as the server with only the write tool, and that captures are written plainly without an agent; `ToolPermissionTest` locks every tool node.

### Task 3: release/0.6.0

- `project-version` is 0.6.0, with `wiki/logs/0/6/0/CHANGELOG.md`. A minor version while the major is 0: the plugin needs MCLibs, and library classes are gone.
- `./gradlew build` passes. Not run on a live server.
