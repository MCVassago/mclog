---
name: Agent Entry File
description: Summary of the MCLog repository and navigation to its detailed agent files.
---

# AGENTS.md

MCLog is a plugin for SpigotMC, PaperMC and FoliaMC, shipped as one universal jar. It
captures server events, commands and packets in the background, has an MCAgents agent
format (and in `filter` mode, judge) each capture, writes it to a log database with a
vector embedding, and exposes the log to MCAgents as AI tools for semantic search.

## Modules

`api` and `common` (pure Java contracts and services), `tools` (MCAgents AI tools),
`bukkit` (shared plugin code), and `platforms:{spigotmc,papermc,foliamc,engine}`, where
`engine` shades everything into the released jar. Details:
[repository map](.agents/wiki/context/repository-map.md).

## Key boundaries

* No server or MCAgents type in `api`, `common` or `tools`; MCAgents is bound by reflection.
  See [module boundaries](.agents/rules/module-boundaries.md).
* Log entries name every player, and model names follow one format.
  See [log entry rules](.agents/rules/log-entries.md).
* Every command and non-public tool has a node. See [permission nodes](.agents/rules/permissions.md).

## Navigation

* [Root index](.agents/index/root-index.md) routes to every index.
* [Skills index](.agents/index/skills-index.md) lists step-by-step tasks, such as adding an AI tool.
* [Memory index](.agents/index/memory-index.md) lists task records; read it each session.

Branching, commits, pull requests and the plan workflow follow the owner's shared
conventions and are not restated in this repository.
