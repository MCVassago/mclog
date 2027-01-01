---
name: Agent Entry File
description: Entry point for AI agents working in the MCLog repository. Summarizes the repository and links to detailed docs, skills, current state, and history.
tags:
  - agents/entry
updated: 2026-12-24
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

MCLog is a plugin for SpigotMC, PaperMC and FoliaMC, shipped as one universal jar. It captures server events, commands and packets in the background, has an MCAgents agent format (and in `filter` mode, judge) each capture, writes it to a log database with a vector embedding, and exposes the log to MCAgents as AI tools for semantic search.

## Tech Stack

- Java 25 toolchain, Gradle multi-project build with the `io.github.mcengine.build-logic` plugin ([Gradle Build](.agents/gradle/gradle-build.md))
- Bukkit API (`api-version: '1.20'`) on Spigot, Paper and Folia, Netty for packet capture
- SQLite, PostgreSQL with pgvector, or a central server as the log store; OpenRouter embeddings

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Model records and the `ILogStore` and `IEmbeddingClient` contracts |
| `common/` | `MCLogProvider` (the whole API), `LogService`, stores, central client, embedding client, vectors |
| `tools/` | MCAgents AI tools |
| `bukkit/` | Plugin base, capture, `/mclog` commands, config, `plugin.yml`, `DefaultSettings` and the server jar |
| `skills/` | One skill per job another plugin has with MCLog |
| `wiki/` | Human docs and changelogs (`wiki/logs/`) |
| `.github/workflows/` | `publish.yml` and `release.yml` |

## Key Boundaries

- `common/.../MCLogProvider` is the whole API and only an API file; commands and AI tools go through it: [Module Boundaries](.agents/architecture/module-boundaries.md).
- `MCLogPlugin` holds only what the server calls and hands it to `MCLogLifecycle`. Put API in `MCLogProvider`, never in the plugin class.
- No server type in `api`, `common` or `tools`; shared code comes from MCLibs, never shaded: [Module Boundaries](.agents/architecture/module-boundaries.md).
- Log entries name every player and model names follow one format: [Log Entry Rules](.agents/storage/log-entry-rules.md).
- Every command and non-public tool has a permission node: [Permission Nodes](.agents/commands/permission-nodes.md).
- The plugin runs as soon as it is installed, with SQLite: [Plugin Config](.agents/config/plugin-config.md).
- Every change is written to the log of MCLibs: `StoreLogEntries` says what a call of `ILogStore` changed. Give a new storage function that changes something a case there, with a test, and never log a secret, chat text, a place or an item.

## External Integrations

- MCLibs (hard dependency) supplies the agent contract, the scheduler and the central client: [Module Boundaries](.agents/architecture/module-boundaries.md).
- MCAgents (hard dependency) hosts the agent and the tools: [MCAgents AI Tools](.agents/tools/mcagents-tools.md).
- MCMultiverse and MCRealm are `softdepend` for load order: [Module Boundaries](.agents/architecture/module-boundaries.md).
- The `central` store calls the central server routes under `/api/mclog`: [Log Stores](.agents/storage/log-stores.md).
- Builds and releases call `MCEngine/actions` workflows: [Release Workflows](.agents/ci/release-workflows.md).

## Documentation

- [Module Layout](.agents/architecture/module-layout.md): modules, packages, resources
- [Module Boundaries](.agents/architecture/module-boundaries.md): allowed dependencies
- [Capture Pipeline](.agents/capture/capture-pipeline.md): events, packets, queue, batches
- [Log Stores](.agents/storage/log-stores.md): backends and embeddings
- [Log Entry Rules](.agents/storage/log-entry-rules.md): entry and model name rules
- [MCAgents AI Tools](.agents/tools/mcagents-tools.md): tools and guards
- [Permission Nodes](.agents/commands/permission-nodes.md): command and tool nodes
- [Plugin Config](.agents/config/plugin-config.md): `DefaultSettings` rules
- [Gradle Build](.agents/gradle/gradle-build.md): build and versioning
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release

## Skills

For people who change this repository:

- [Add a Provider Function](.agents/skills/add-provider-function/SKILL.md): new `MCLogProvider` function
- [Build the Plugin](.agents/skills/build-the-plugin/SKILL.md): build and test
- [Add an Event Capture](.agents/skills/add-event-capture/SKILL.md): capture a new event
- [Add a Subcommand](.agents/skills/add-subcommand/SKILL.md): new `/mclog` subcommand
- [Add a Log Store](.agents/skills/add-log-store/SKILL.md): new `database.type`
- [Add an AI Tool](.agents/skills/add-ai-tool/SKILL.md): new MCAgents tool
- [Release a Version](.agents/skills/release-a-version/SKILL.md): release branch and workflows
- [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md): keep these docs current

For developers of other plugins (published on the docs website, public contract only):

- [mclog-write-entry](skills/mclog-write-entry/SKILL.md): add an entry
- [mclog-search-entries](skills/mclog-search-entries/SKILL.md): search by meaning
- [mclog-read-recent-entries](skills/mclog-read-recent-entries/SKILL.md): read the newest entries
- [mclog-read-status](skills/mclog-read-status/SKILL.md): count, database and model

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md).
