---
name: Security Audit
description: No secrets in the log, raw evidence in every entry, limits on floods and cost, and deletion of old entries.
tags:
  - agents/history
date: 2026-12-25
---

# Security Audit

## Secrets

- Keys, backpack passwords and cancelled chat were stored. Chat and command packets left the default filters, `agents`, `mcagents`, `bp` and `backpack` are always redacted, and `SecretMask` hides `sk-` and `mcc_` keys in every capture.
- The key and the log went to openrouter.ai whatever MCAgents was set to. `EmbeddingTarget` now carries `AgentService.url()`. A broken key is no longer quoted in an error.

## Evidence

- The agent's text replaced the captures, so a player could have an entry forged. `Contents.withEvidence` stores the raw captures below it. Mode `filter` always keeps commands, kicks and game mode changes, and every batch the agent did not judge.
- `LogService` stores first and catches every embedding error, so a wrong model name or a failing central server no longer loses or doubles entries. One refused entry no longer ends the batch.
- `PacketDescriber` reads arrays and nested records: signs and signed chat have their text.
- A stop writes plain entries at once (`BatchWriter.hurry`). `/mclog reload` runs off the server threads and has no gap.

## Floods and Cost

- The thread pool behind the queue had no limit. `BatchWorkers.full` keeps the backlog in the bounded queue.
- New: `PacketRate` (5 packets a second per player and direction) and `queue.max_agent_batches_per_hour` (120). `SystemChat`, `PlayerChat` and `DisguisedChat` left the outgoing default.

## Storage

- New `database.retention_days` (30): `LogRetention` calls `ILogStore.prune` once a day, central through `POST /api/mclog/logs/prune`.
- SQLite searches use a connection of their own and vectors are blobs. PostgreSQL uses `MCLibsProvider.postgresqlUrl` (`ssl: true` checks the certificate) and `TIMESTAMPTZ`.
- MCLibs 0.7.0: the central client signs with ML-DSA-65 and refuses plain http.
