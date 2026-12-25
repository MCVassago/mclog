# Changelog: 0.12.0

**Released:** 2026-12-25

Fixes from a security check of the plugin. Passwords and keys stay out of the log, and a flood of packets can no longer spend your AI key.

## Added

- `database.retention_days`: entries older than 30 days are deleted once a day. `0` keeps everything. On a shared database the lowest value of all servers counts.
- `queue.max_agent_batches_per_hour`: the AI writes at most 120 groups an hour. Above that, captures are stored as plain entries. `0` never uses the AI.

## Fixed

- Chat and command packets are no longer captured, because they can hold a password or an API key. Chat and commands are still logged, as events.
- The arguments of the commands of MCAgents and MCBackpack are always hidden, and API keys are masked in every entry.
- At most 5 packets a second are kept for each player and direction, so a flood cannot fill the memory or hide a command.
- A player can no longer make the AI write a false entry without a trace. Every entry of the AI also holds the raw captures.
- In mode `filter`, commands, kicks and game mode changes are always written.
- A failed embedding no longer loses or doubles an entry, and a stop writes everything that is left.
- `/mclog reload` no longer freezes the server. When the new settings do not work, the old ones stay.

## Changed

- Embeddings go to the AI service MCAgents is set to, not always to openrouter.ai.
- Messages that plugins send to players are no longer logged by default. Add `SystemChat` to the packet list to get them back.
- PostgreSQL connections are encrypted when the database can do it. `ssl: true` also checks its certificate.
- The central server must have an `https` address, unless it runs on the same machine. An issued key (`mcc_...`) signs each request and is never sent.

## Upgrading

Needs MCLibs 0.7.0 or newer. Update MCLibs first. Delete the old log database, because its format
changed, then replace the jar and restart. With the central server, update it to 1.1.0 too: an older one cannot delete old entries.
