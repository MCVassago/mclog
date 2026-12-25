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

## What is kept out

* The arguments of commands that take a password or a key: see `redact_commands` in
  [Configuration](configuration.md). The commands of MCAgents and MCBackpack always count.
* API keys (`sk-...`) and keys of the central server (`mcc_...`) anywhere in a captured
  text. They are replaced by `[key hidden]`.
* Chat and commands that a plugin cancelled, such as a password typed in chat. They are
  captured as events, not as packets, for this reason.

## Limits

* At most 5 packets a second are captured per player and direction, 20 at once. Events are
  not limited this way, so a flood of packets cannot hide a command.
* The agent writes at most `max_agent_batches_per_hour` batches. The rest is written as
  plain entries, so a flood cannot spend your API key without limit.
* When the workers are busy, captures wait in the queue. A full queue drops new ones.
  `/mclog status` shows how many were dropped.

## How it is written

1. A capture goes into a bounded queue. The call never blocks and never touches a
   player, so it is safe on the main thread, a Folia region thread or a Netty thread.
2. A flusher thread cuts the queue into batches, by size or after `flush_seconds`, and
   hands each to a pool of `workers` threads.
3. A worker opens the batch and prompts MCLog's agent through MCAgents, as the
   `server` caller, with the numbered captures and one tool, `write_log_contents`.
4. The agent writes one or more entries, each covering capture numbers from the batch.
   MCLog stores the agent's text as the first line, `AI summary: ...`, and every raw
   capture it covers on a line below, then embeds the entry with the `embeddings` model.
5. The batch closes. In mode `all`, captures no entry covers are written plainly. In mode
   `filter` they are left out, except commands, kicks and game mode changes. A batch the
   agent did not judge (no key, an error, a time limit) is written plainly in both modes.

The lines under the summary are the evidence. A player can try to talk the agent into a
false text, but cannot change or remove what was captured. In mode `filter` a player may
talk the agent out of a chat line: use mode `all` when every line counts.

## Players in every entry

Every capture carries the exact name and UUID of each player involved. The prompt gives
them as `Name (uuid)` and asks the agent to name everyone that way, and the raw captures
in the entry name them too. A search for a player's name or UUID therefore finds every
entry about them.

## Threads and Folia

No capture, prompt, database call or embedding runs on a server thread. Permission
checks for the tools and every reply of `/mclog` run where the player may be touched:
the main thread on Spigot and Paper, the player's region on Folia.
