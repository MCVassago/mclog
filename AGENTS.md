# AGENTS.md

This repository is the **MCLog plugin**: a Gradle multi-project build (`api`, `common`,
`tools`, `bukkit`, `platforms:*`) that ships one universal jar for SpigotMC, PaperMC and
FoliaMC. It captures server events, commands and packets in both directions in the
background, has an MCAgents agent format (and, in `filter` mode, judge) each capture and
write it to a log database with a vector embedding, and exposes the log to MCAgents as
AI tools for semantic search.

## Before any work

1. Read this file.
2. Read the project instructions the owner keeps for every thread (plan, branch, commit,
   pull request, versioning). They are not copied into this repository.
3. Read [`.agents/index/root-index.md`](.agents/index/root-index.md) and route from it.
4. Read [`.agents/index/memory-index.md`](.agents/index/memory-index.md) and load the
   records whose scope matches the request, so work continues instead of restarting.

## Standing rules

* MCLog depends on MCAgents and nothing else (`depend: [MCAgents]`). It is bound by
  reflection, never compiled against: MCAgents' packages live in another
  organization's registry.
* `api` and `common` are pure Java: no Bukkit, Paper, Folia or MCAgents type.
* `tools` is pure Java and binds to MCAgents by reflection only.
* Log `contents` name every player involved by exact name and UUID, so embedding
  search for a player finds their entries.
* Stored `model_name` values are `{platform}/{model}`, lower-cased before the write.
* Every `/mclog` subcommand and every non-public tool requires a node under
  `mcvassago.mclog`.
* Never change `project-version` without the owner's approval. A release ships from a
  `release/{version}` branch.
* Working plans live in `.agents/plans/`, which git ignores. Never commit them.
* Never record an assistant or tool session link in a file, commit, branch or PR.
* No `INDEX.md` anywhere.
