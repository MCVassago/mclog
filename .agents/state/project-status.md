---
name: Project Status
description: Current state of the MCLog repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2026-12-25
---

# Project Status

> [!abstract] Snapshot
> MCLog 0.11.0 is released on master. All capabilities below are implemented. The repository has no git tags in this clone.

## Implemented Capabilities

- One API file, `MCLogProvider`: complete, see [[0008-one-api-file]]
- Skills for users of the plugin in `skills/`: complete
- Event and packet capture into a bounded queue: complete, see [[capture-pipeline]]
- Agent-written, embedded log entries on `sqlite`, `postgresql` and `central`: complete, see [[log-stores]]
- Four MCAgents AI tools with permission nodes: complete, see [[mcagents-tools]]
- `/mclog` commands `help`, `status`, `search`, `recent`, `reload`: complete, see [[permission-nodes]]
- Runs by default: complete, see [[0010-runs-by-default]]
- Deletes entries older than `database.retention_days`: complete, see [[log-stores]]
- `/mclog version check` and one check after every server start, through `PluginVersions` of MCLibs.

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed | 2026-12-25 |
| Universal jar | `./gradlew :bukkit:shadowJar` | passed | 2026-12-25 |

## Versions and Environment

- `project-version=0.11.0` in `gradle.properties`.
- Convention plugin `io.github.mcengine.build-logic` 0.5.0, Java 25 toolchain, `api-version: '1.20'` in `plugin.yml`: see [[gradle-build]].
- Shared code from MCLibs 0.7.0 (`compileOnly`, `depend`): see [[module-boundaries]].
- HikariCP and the database drivers come from MCLibs 0.7.0.

## Last Change

- [[2026-12-25-security-audit|Security Audit]]
