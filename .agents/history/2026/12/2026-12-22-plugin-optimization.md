---
name: 2026-12-22 Plugin Optimization
description: Task record for building MCLog with build-logic 0.3.0 from one platform module and moving its shared code to MCLibs; closes with release 0.6.0.
tags:
  - agents/history
  - area/build
date: 2026-12-22
---

# Plugin Optimization

**Status:** in progress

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
