---
name: Log Entry Rules
description: The rules every MCLog log entry and stored model identifier must follow so embedding search keeps working.
tags:
  - agents/domain
  - area/storage
related:
  - "[[log-stores]]"
  - "[[capture-pipeline]]"
source-paths:
  - common/src/main/java/io/github/mcvassago/mclog/common/format/Contents.java
  - api/src/main/java/io/github/mcvassago/mclog/api/ModelNames.java
updated: 2026-12-05
---

# Log Entry Rules

## Rules and Invariants

- A log entry's `contents` names every player involved by exact name and by UUID, so an embedding search for a player finds their entries. `common/.../format/Contents.java` checks this. ^player-naming-rule
- A stored `model_name` is `{platform}/{model}`, lower-cased before the write. `api/.../ModelNames.java` validates and normalizes it. ^model-name-rule

The tables and `database.type` values are described in [[log-stores]]. Operator-facing detail is in `wiki/configuration.md`.
