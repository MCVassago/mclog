---
name: Log Stores
description: The ILogStore backends (sqlite, postgresql, central), the embedding client, and how searches and writes reach them.
tags:
  - agents/domain
  - area/storage
related:
  - "[[log-entry-rules]]"
  - "[Add a Log Store](../skills/add-log-store/SKILL.md)"
  - "[[0004-log-store-backends]]"
source-paths:
  - api/src/main/java/io/github/mcvassago/mclog/api/storage/
  - common/src/main/java/io/github/mcvassago/mclog/common/
  - bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/LogStores.java
updated: 2026-12-25
---

# Log Stores

`ILogStore` in `api` is the storage contract. `LogService` in `common/service` holds the write and search logic. Everything outside calls `MCLogProvider`, which runs each call on the `MCLog-db` threads (2 plus `queue.workers`, because `PlainEntryWriter` batch workers wait for their writes). Operator-facing schema and keys are in `wiki/configuration.md`.

## Structure

| Path | Role |
|------|------|
| `common/.../store/SqliteLogStore.java` | Default backend; embeddings kept as a blob of floats, similarity ranked in Java over a connection of its own, so a search never blocks a write |
| `common/.../store/PostgresLogStore.java`, `PostgresPool.java`, `PostgresSchema.java`, `PostgresSettings.java` | PostgreSQL with pgvector |
| `common/.../central/CentralLogStore.java`, `CentralHttp.java`, `CentralJson.java` | Client of the central server under `/api/mclog` |
| `common/.../service/LogRetention.java` | Calls `ILogStore.prune` once a day (`database.retention_days`) |
| `common/.../store/LogRows.java` | Shared row mapping |
| `common/.../embedding/OpenRouterEmbeddingClient.java` | `IEmbeddingClient` over `{url}/embeddings` of the service `AgentService.url()` names, sent through the MCLibs `HttpTransport` |
| `common/.../vector/Vectors.java` | Vector helpers |
| `bukkit/.../LogStores.java` | Picks the backend from `database.type` |

## Rules and Invariants

- `database.type` is `sqlite`, `postgresql` or `central`: [[0004-log-store-backends]].
- Tables are `logs` and `log_embeddings`; PostgreSQL embeddings are `VECTOR(1536)`.
- PostgreSQL has no vector index: an `hnsw` index picks neighbours before the `model_name` filter and returns fewer matches.
- An entry whose embedding fails is kept without one: `/mclog recent` shows it, a search does not.
- Embedding model fallback is `openai/text-embedding-3-small` when the configured one resolves to nothing or to `openrouter/free`.
- The central store is configured by `central_server` (`url`, `token`, `timeout_seconds`) and needs the `/api/mclog` routes, with `POST /logs/prune`, of the `server-axum` central server. MCLog does not start when the store cannot be reached.
- Stored `model_name` format: [[log-entry-rules]]. Add a backend with [Add a Log Store](../skills/add-log-store/SKILL.md).
