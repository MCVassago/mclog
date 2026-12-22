---
name: Gradle Build
description: How the MCLog multi-project Gradle build is configured, where versions are pinned, and what it needs to resolve.
tags:
  - agents/domain
  - area/build
related:
  - "[Build the Plugin](../skills/build-the-plugin/SKILL.md)"
  - "[[release-workflows]]"
source-paths:
  - settings.gradle
  - build.gradle
  - gradle.properties
updated: 2026-12-22
---

# Gradle Build

## Structure

| Path | Role |
|------|------|
| `settings.gradle` | Includes `api`, `common`, `tools`, `bukkit` and `platforms:engine`; applies foojay-resolver 1.0.0. The convention plugin comes from the Gradle Plugin Portal, with no login |
| `build.gradle` | Applies `io.github.mcengine.build-logic` 0.3.0 and sets `mcengineBuild.pluginName` and, for the MCLibs libraries, `packageRepositories`. The plugin supplies group and version, Maven Central, the Java 25 toolchain, UTF-8, the server API and test dependencies, `plugin.yml` expansion, GitHub Packages publishing and the shaded engine jar |
| `common`, `tools`, `bukkit` `build.gradle` | Only the dependencies that module adds. `api` and `platforms/engine` need no build file |
| `gradle.properties` | `project-group`, `git-org-name`, `git-repository`, `project-version` |

## Rules and Invariants

- `project-version` is the single version of every module and of every `plugin.yml`. Leave it unchanged until a release: [Release a Version](../skills/release-a-version/SKILL.md).
- `api`, `common` and `bukkit` are published; `tools` and `platforms:*` are bundled into the engine jar: [[module-layout]].
- Database drivers are not shaded: [[module-boundaries]].
- Release notes live in `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`.
