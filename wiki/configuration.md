# Configuration

`plugins/MCLog/config.yml`. Run `/mclog reload` after a change: the running capture
writes what it holds, closes, and a new one starts with the new settings.

## `enable` and `mode`

| Key | Default | Meaning |
|---|---|---|
| `enable` | `false` | Off until you set it to `true`: set up `database` (and `central_server` for the central store) first. While `false` the plugin stays installed but captures nothing. |
| `mode` | `all` | `all`: the agent writes every capture into the log. `filter`: the agent judges each batch and writes only what is important. |

In mode `all`, anything the agent leaves out, and every capture while the agent cannot
be reached (no MCAgents, no key), is still written as a plain entry, so nothing captured
is lost. In mode `filter`, a batch the agent cannot judge is skipped and counted in
`/mclog status`.

## `agents`

The OpenRouter key (`token`) and one model per modality: `text`, `image`, `video`,
`speech`, `decisions`, `embeddings`, `rerank`, `transcription`, `audio`. Every key ships
as `global`, which reads the same key under `agents` in `plugins/MCAgents/config.yml` at
the moment it is used. Any other value is used as written.

MCLog uses three of them:

| Key | Used for |
|---|---|
| `text` | The agent that writes entries in mode `all`. |
| `decisions` | The agent that judges and writes entries in mode `filter`; `text` when it resolves to nothing. |
| `embeddings` | The embedding of every entry and of every search query. |

`embeddings` must name an OpenRouter embedding model. When it resolves to nothing, or to
`openrouter/free` (a chat router that embeds nothing), MCLog uses
`openai/text-embedding-3-small`. A search only finds entries embedded with the model in
use now. On PostgreSQL the model must produce 1536 dimensions.

MCAgents' placeholder key `openrouter_api_key` counts as no key.

## `database`

| Key | Default | Meaning |
|---|---|---|
| `type` | `sqlite` | `sqlite`, `postgresql`, or `central` (below). |
| `sqlite.file` | `mclog.db` | The file, in `plugins/MCLog/`. |
| `postgresql.host`, `port`, `database` | `localhost`, `5432`, `mclog` | The server. |
| `postgresql.username`, `password` | `mclog`, empty | The login. The password is never logged. |
| `postgresql.ssl` | `false` | `true` adds `sslmode=require`. |
| `postgresql.pool_size` | `4` | The most connections kept open (1 to 32). |

Both backends create the tables on start:

```sql
CREATE TABLE logs (
    id BIGSERIAL PRIMARY KEY,
    contents TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE log_embeddings (
    log_id BIGINT NOT NULL,
    model_name VARCHAR(255) NOT NULL,
    embedding VECTOR(1536) NOT NULL,
    PRIMARY KEY (log_id, model_name),
    FOREIGN KEY (log_id) REFERENCES logs (id) ON DELETE CASCADE
);

CREATE INDEX idx_log_embeddings_model ON log_embeddings (model_name);
```

PostgreSQL runs `CREATE EXTENSION IF NOT EXISTS vector` first and searches with
pgvector's cosine distance. SQLite keeps the same tables with an `INTEGER` key and the
vector stored as text, and ranks matches in Java. An entry whose embedding fails is kept
without one: `/mclog recent` shows it, a search does not.

## `central_server`

Used when `database.type` is `central`. The same block, with the same shape, in every
plugin on the network.

| Key | Default | Meaning |
|---|---|---|
| `url` | `https://api.server.com` | The central server ([`MCEngine/server-expressjs`](https://github.com/MCEngine/server-expressjs), 0.1.0 or later), no trailing slash. |
| `token` | empty | Its `SERVER_API_TOKEN`. Never logged. |
| `timeout_seconds` | `120` | How long one request may take. |

With `central`, entries and embeddings go to the server under `/api/mclog`, and the
vector search runs there, so every game server's log is in one place. It creates its own
tables and takes vectors of any length. This is also the store the central server's own
agent searches when MCAgents' `ask_global` asks it something. The client is
`io.github.mcvassago.mclog.common.central.CentralLogStore`; if the server cannot be
reached at start, MCLog reports it and does not start, as with an unreachable PostgreSQL.

## `queue`

| Key | Default | Meaning |
|---|---|---|
| `capacity` | `10000` | The most captures waiting. When full, new captures are dropped and counted, so a flood never slows the server. |
| `batch_size` | `25` | Captures per agent prompt (1 to 100). |
| `flush_seconds` | `10` | The longest a capture waits before its batch is written. |
| `workers` | `2` | Batches written at the same time (1 to 16). |
| `timeout_seconds` | `120` | The longest one batch may take, agent included. |

On shutdown MCLog waits at most 15 seconds for batches in flight.

## `capture`

| Key | Default | Meaning |
|---|---|---|
| `events` | `true` | Capture Bukkit events (see [Capture](capture.md)). |
| `redact_commands` | `[login, l, register, reg, changepassword, changepass, cp]` | Commands whose arguments are replaced by `[redacted]`, typed or sent as a packet. |
| `packets.enabled` | `true` | Capture packets in both directions. |
| `packets.incoming.include` / `exclude` | chat, commands, signs, books, renames | Client-to-server packets, matched by any part of the class name, ignoring case. |
| `packets.outgoing.include` / `exclude` | system and player chat, titles, disconnects, opened screens | Server-to-client packets, the same way. |

An empty `include` matches every packet; `exclude` always wins. Capturing every packet
(movement, chunks, entity updates) costs tokens and storage quickly, so widen the lists
with care.
