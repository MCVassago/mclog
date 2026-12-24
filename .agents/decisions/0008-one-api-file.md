---
name: 0008 One API File
description: The whole public API of MCLog is the class MCLogProvider in common, and it returns futures.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[module-boundaries]]"
---

# 0008 One API File

## Context

MCLog offered nothing to other plugins, and its commands and tools used the store and `LogService` directly, each handling threads itself.

## Decision

`io.github.mcvassago.mclog.common.MCLogProvider` is the only API. It holds no logic, returns futures that run on the `MCLog-db` threads, and takes the embedding target from the server settings, so callers never pass a key.

## Consequences

- Other plugins can write, search, read and count log entries.
- `LogService.store()` is gone and `LogService.WriteResult` is `api/model/WriteResult`.
- `LogToolPort` has `log()` in place of `logs()`, `embeddingTarget()` and `background()`.
- The database pool is 2 plus `queue.workers`, so waiting batch workers do not starve reads.
- `/mclog reload` registers a new provider; callers look it up at every use.

## Evidence

- `common/src/main/java/io/github/mcvassago/mclog/common/MCLogProvider.java`, [[2026-12-24-one-api-file]]
