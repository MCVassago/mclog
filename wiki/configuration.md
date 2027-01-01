# Configuration

MCLog has no `config.yml`. MCLibs keeps the settings of every plugin in one database, and all servers that
share this database have the same settings. Without any setup, MCLog runs on the defaults below.

There are two ways to change a setting:

* **Ask the AI:** `/mclog chat` or `/mclog ask <text>`, such as "keep log entries for 60 days". This needs MCAgents and
  MCAgentsChat, and the node `mcvassago.mclog.settings`, which operators have. The AI never gets a password, token or key:
  you type it in the chat when you are asked, and it goes straight into the database, encrypted.
* **By command:** `/mclibs settings set MCLog <setting> <value>`, in the game or in the console, for operators. `/mclibs settings get
  MCLog` shows every setting. A password, token or key is set with `/mclibs settings secret MCLog <setting>`: you type it
  after the command, when you are asked. This needs MCLibs 0.15.0 or newer, which ignores a `config.yml` in the folder of a plugin.

A change counts after `/mclog reload` or a restart. [Settings of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/settings.md)
explains how servers share settings, the key file, and settings of one server only.

When MCLibs uses a shared database that MCLog supports, MCLog keeps its data there too. Set `database.type` only when MCLog should use
another one.

After `/mclog reload` MCLog opens the new
settings in the background, changes over in one step, and then writes what the old capture
still held. When the new settings do not work, the old ones stay in use and the console
says why.

## `mode`

| Key | Default | Meaning |
|---|---|---|
| `mode` | `all` | `all`: the agent writes every capture into the log. `filter`: the agent judges each batch and writes only what is important. |

In mode `all`, anything the agent leaves out, and every capture while the agent cannot
be reached (no MCAgents, no key), is still written as a plain entry, so nothing captured
is lost. In mode `filter`, commands, kicks and game mode changes are always written, and so
is a batch the agent did not judge. `/mclog status` counts what was skipped.

An entry of the agent holds its text and, below it, the raw captures it is about. See
[Capture](capture.md).

## The AI key and models

MCLog has no AI settings of its own. The AI key and the models are settings of MCLibs, set once for every plugin: `agents.token` and `agents.{modality}`, such as `/mclibs settings set MCLibs agents.text openrouter/free`. A change counts after a restart. `global`, the default, means what MCAgents uses.

MCLog uses three of them:

| Key | Used for |
|---|---|
| `text` | The agent that writes entries in mode `all`. |
| `decisions` | The agent that judges and writes entries in mode `filter`; `text` when it resolves to nothing. |
| `embeddings` | The embedding of every entry and of every search query. |

Embeddings go to the service MCAgents is set to (`openrouter.url` there), so the key and the
log never reach another one.

`embeddings` must name an embedding model. When it resolves to nothing, or to
`openrouter/free` (a chat router that embeds nothing), MCLog uses
`openai/text-embedding-3-small`. A search only finds entries embedded with the model in
use now. On PostgreSQL the model must produce 1536 dimensions.

MCAgents' placeholder key `openrouter_api_key` counts as no key.

## `database`

| Key | Default | Meaning |
|---|---|---|
| `type` | `sqlite` | `sqlite`, `postgresql`, or `central` (below). |
| `retention_days` | `30` | Days an entry is kept. Older ones are deleted once a day. `0` keeps everything. Servers that share a database delete for each other: the lowest value counts. |
| `sqlite.file` | `mclog.db` | The file, in `plugins/MCLog/`. |
| `postgresql.host`, `port`, `database` | `localhost`, `5432`, `mclog` | The server. |
| `postgresql.username`, `password` | `mclog`, empty | The login. The password is never logged. |
| `postgresql.ssl` | `false` | `false`: encrypted when the server can. `true`: a server without a valid certificate for its name is refused (`sslmode=verify-full`). Use `true` when the database is on another machine. |
| `postgresql.pool_size` | `4` | The most connections kept open (1 to 32). |

Both backends create the tables on start:

```sql
CREATE TABLE logs (
    id BIGSERIAL PRIMARY KEY,
    contents TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_logs_created_at ON logs (created_at);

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
vector stored as a blob of floats, and ranks matches in Java. An entry whose embedding fails is kept
without one: `/mclog recent` shows it, a search does not.

## `central_server`

Used when `database.type` is `central`. The same block, with the same shape, in every
plugin on the network.

| Key | Default | Meaning |
|---|---|---|
| `url` | `https://api.server.com` | The central server ([`MCEngine/server-axum`](https://github.com/MCEngine/server-axum), with the route `/api/mclog/logs/prune`), no trailing slash. It must be `https`, except to this machine. |
| `token` | empty | Recommended: a key the central server issued (`mcc_...`), one per game server, with the scope `mclog`. It signs each request and is never sent. The master key (`MCCENTRAL_SERVER_API_KEY`) works too. Never logged. |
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
| `max_agent_batches_per_hour` | `120` | The most batches the agent writes in one hour. Above it, captures are written as plain entries. `0` never uses the agent. |

On shutdown MCLog does not wait for the agent. It writes everything left as plain entries
without an embedding, within 15 seconds: `/mclog recent` shows them, a search does not.

## `capture`

| Key | Default | Meaning |
|---|---|---|
| `events` | `true` | Capture Bukkit events (see [Capture](capture.md)). |
| `redact_commands` | login, register, password, 2FA, PIN and email commands | Commands whose arguments are replaced by `[redacted]`, typed or sent as a packet. `agents`, `mcagents`, `bp` and `backpack` always count. |
| `packets.enabled` | `true` | Capture packets in both directions. |
| `packets.incoming.include` / `exclude` | signs, books, renames | Client-to-server packets, matched by any part of the class name, ignoring case. Do not add `Chat` or `Command`: a packet also holds what a plugin cancelled to keep it private, such as a password. |
| `packets.outgoing.include` / `exclude` | titles, disconnects, opened screens | Server-to-client packets, the same way. Adding `SystemChat` or `PlayerChat` logs a broadcast once per online player, and private answers of the AI. |

An empty `include` matches every packet; `exclude` always wins. Capturing every packet
(movement, chunks, entity updates) costs tokens and storage quickly, so widen the lists
with care.
