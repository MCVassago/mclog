---
name: build-the-plugin
description: Builds and tests every MCLog module and produces the universal jar. Use before every commit that changes code or resources.
metadata:
  tags: agents/skill area/build
  related: "gradle-build"
  updated: "2026-12-22"
---

# Build the Plugin

Outcome: every module compiles, its tests pass and the universal jar exists.

## When to Use

- Before committing a code or resource change.

## Prerequisites

- `GITHUB_ACTOR` and `GITHUB_TOKEN` set: the MCLibs libraries come from the GitHub Packages of `MCEngine/plugin-libs`.

## Steps

1. Compile and test every module, and build the universal jar.
   ```bash
   ./gradlew build
   ```

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`, and `platforms/engine/build/libs/MCLog-{version}.jar` exists. Tests live in `api`, `common`, `tools` and `bukkit`.

## Related

- [[gradle-build|Gradle Build]]
