# Capture

MCLog captures what happens on the server, queues it without blocking, and lets
MCAgents' agent write it into the log as readable entries.

## What is captured

**Bukkit events** (`source` `event`), each read at `MONITOR` priority:

| Type | When |
|---|---|
| `join`, `quit`, `kick` | A player joins (noting a first join), leaves, or is kicked, with the reason. |
| `chat` | A chat message that was not cancelled. |
| `command`, `server-command` | A player's command; a console or command-block command. |
| `death` | A player dies, with the killer when a player made it. |
| `gamemode`, `world` | A game mode or world change. |

**Packets** (`source` `packet-in` or `packet-out`): a handler is added to each player's
Netty channel on join, just before Minecraft's own `packet_handler`. Incoming packets
are what the player sent; outgoing packets are what the server and every plugin sent
them — including messages that never pass through a Bukkit event. A packet's fields
are read without changing it, and chat components are flattened to their text. The
packet always passes through, whatever happens in the handler.

The channel is found by walking the player's server handle for a field holding a Netty
channel, by type rather than by name, so it works with Spigot's and Mojang's mappings.
If a server build hides it, MCLog logs one warning and captures events only.

## How it is written

1. A capture goes into a bounded queue. The call never blocks and never touches a
   player, so it is safe on the main thread, a Folia region thread or a Netty thread.
2. A flusher thread cuts the queue into batches, by size or after `flush_seconds`, and
   hands each to a pool of `workers` threads.
3. A worker opens the batch and prompts MCLog's agent through MCAgents, as the
   `server` caller, with the numbered captures and one tool, `write_log_contents`.
4. The agent writes one or more entries, each covering capture numbers from the batch.
   MCLog stores the entry, appends `Name (uuid)` for any involved player the agent did
   not name, and embeds it with the `embeddings` model.
5. The batch closes. In mode `all`, captures no entry covers are written plainly.

## Players in every entry

Every capture carries the exact name and UUID of each player involved. The prompt gives
them as `Name (uuid)` and asks the agent to name everyone that way, and the write tool
appends any it left out. A search for a player's name or UUID therefore finds every
entry about them.

## Threads and Folia

No capture, prompt, database call or embedding runs on a server thread. Permission
checks for the tools and every reply of `/mclog` run where the player may be touched:
the main thread on Spigot and Paper, the player's region on Folia.
