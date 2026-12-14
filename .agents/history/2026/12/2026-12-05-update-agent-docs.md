---
name: 2026-12-05 Update Agent Docs
description: Rebuilt AGENTS.md and .agents/ to follow the agent docs rules.
tags:
  - agents/history
  - area/agent-docs
date: 2026-12-05
related:
  - "[Maintain Agent Docs](../../../skills/maintain-agent-docs/SKILL.md)"
---

# 2026-12-05 Update Agent Docs

## Summary

Reorganized the agent docs into domain folders, moved task records into history, and added state, decisions and the maintenance skill. Docs only, no code or version change.

## Changes

- Created: `capture/capture-pipeline.md`, `storage/log-stores.md`, `tools/mcagents-tools.md`, `config/plugin-config.md`, `gradle/gradle-build.md`, `ci/release-workflows.md`, `skills/gradle/build-the-plugin.md`, `skills/release/release-a-version.md`, `skills/agent-docs/maintain-agent-docs.md`, `state/*`, `decisions/*`, `history/history-index.md` and this entry.
- Updated: `AGENTS.md` and the four existing skills (new template, wikilinks).
- Moved: `wiki/context/repository-map.md` to `architecture/module-layout.md`; `rules/module-boundaries.md` to `architecture/`; `rules/log-entries.md` to `storage/log-entry-rules.md`; `rules/permissions.md` to `commands/permission-nodes.md`; the eight `memory/tasks/*.md` records to `history/2026/{10,11}/` with their content kept.
- Removed: `index/*` (replaced by `AGENTS.md`).

## Verification

- `./gradlew build`: not run.

## Agent Docs Updated

- [[project-status]]: Last Change link
