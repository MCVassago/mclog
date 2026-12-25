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
updated: 2026-12-25
---

# Log Entry Rules

## Rules and Invariants

- A log entry's `contents` names every player involved by exact name and by UUID, so an embedding search for a player finds their entries. `Contents.plain` writes them for every capture. ^player-naming-rule
- An entry of the agent is `Contents.withEvidence`: line one is `AI summary: ...`, every later line is one raw capture. A text of the AI never replaces a capture. ^evidence-rule
- A stored `model_name` is `{platform}/{model}`, lower-cased before the write. `LogService` normalizes it with `api/.../ModelNames.java`, after the entry is stored, so a wrong name costs only the embedding. ^model-name-rule

The tables and `database.type` values are described in [[log-stores]]. Operator-facing detail is in `wiki/configuration.md`.
