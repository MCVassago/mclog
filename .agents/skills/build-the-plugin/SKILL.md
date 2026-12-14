---
name: build-the-plugin
description: Builds and tests every MCLog module and produces the universal jar. Use before every commit that changes code or resources.
metadata:
  tags: agents/skill area/build
  related: "gradle-build"
  updated: "2026-12-14"
---

# Build the Plugin

Outcome: every module compiles, its tests pass and the universal jar exists.

## When to Use

- Before committing a code or resource change.

## Prerequisites

- `GITHUB_ACTOR` and `GITHUB_TOKEN` set, because `settings.gradle` resolves the convention plugin from GitHub Packages.

## Steps

1. Compile and test every module.
   ```bash
   ./gradlew build
   ```
2. Build the universal jar.
   ```bash
   ./gradlew :platforms:engine:shadowJar
   ```
3. Copy the jar to the root `build/`, and to `ENGINE_PLUGIN_JAR_PATH` when it is set.
   ```bash
   ./gradlew :platforms:engine:exportJar
   ```

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`. Tests live in `api`, `common`, `tools` and `bukkit`.

## Related

- [[gradle-build|Gradle Build]]
