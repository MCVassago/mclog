---
name: maintain-agent-docs
description: How AGENTS.md and the .agents/ docs of this repository are organized, and the steps to keep them current. Use at the start and end of every task that changes the repository.
metadata:
  tags: agents/skill area/agent-docs
  updated: "2026-12-26"
---

# Maintain Agent Docs

Outcome: `AGENTS.md` and `.agents/**` stay accurate after every change to this repository.

## Scope

- `AGENTS.md` and all of `.agents/**` are written for AI agents. Human-facing docs are `README.md` and `wiki/`; do not copy them into `.agents/`.
- These docs cover only this repository. Describe MCAgents, MCMultiverse, MCRealm and the central server only at the contract level, as plain text, and never link into them.

## Folder Map

| Folder | Holds |
|--------|-------|
| `architecture/` | Module layout and boundaries |
| `capture/` | Event and packet capture pipeline |
| `storage/` | Log stores, log entry rules |
| `tools/` | MCAgents AI tools |
| `commands/` | `/mclog` permission nodes |
| `config/` | `DefaultSettings` rules |
| `gradle/`, `ci/` | Build and release workflows |
| `skills/{skill-name}/SKILL.md` | Procedures for changing this repository, one folder per skill. |
| `state/` | `project-status.md`, `open-work.md`, `known-issues.md` |
| `history/` | `history-index.md` and `{YYYY}/{MM}/{YYYY-MM-DD}-{slug}.md`, append-only |
| `decisions/` | `decisions-index.md` and `{NNNN}-{slug}.md` |
| `plans/` | Local working plans, git-ignored, not agent docs |

The root `skills/{skill-id}/SKILL.md` folder is not under `.agents/`: it is for developers of other plugins and the docs website publishes it, so it holds the public contract only.

## Naming, Links and Frontmatter

- File names are lowercase kebab-case `.md` and unique across all of `.agents/`.
- Inside `.agents/`, link with wikilinks by file name, such as `[[capture-pipeline]]` or `[[capture-pipeline|Capture Pipeline]]`. Escape the pipe as `\|` in tables. Quote wikilinks in YAML.
- `AGENTS.md` uses relative Markdown links only.
- Name source files by repository-relative path in inline code, never by wikilink.
- Every file starts on line 1 with frontmatter: `name` (Title Case), `description`, then optional `tags`, `aliases`, `related`, `updated`, `date`, `status`, `source-paths`.
- Exactly one type tag: `agents/entry`, `agents/overview`, `agents/domain`, `agents/skill`, `agents/state`, `agents/history` or `agents/decision`.

## Steps

1. Before the task, read `AGENTS.md`, then the three state files, then the docs whose `source-paths` cover the paths you will touch.
2. While working, update the owning doc as soon as a change makes it wrong. Every skill does one job and works with only its `SKILL.md`; links are extras. When an `MCLogProvider` function or a model in it changes, change the root `skills/` file that shows it in the same commit. Update `wiki/` only for operator-facing facts.
3. When you add, move or remove an agent file, fix `AGENTS.md` and every wikilink to it.
4. At the end, write `history/{YYYY}/{MM}/{YYYY-MM-DD}-{slug}.md` and add it to the top of `history-index.md`.
5. Update `project-status.md` (snapshot, health, Last Change), remove finished items from `open-work.md` and fixed items from `known-issues.md`, and set `updated` with `date +%F`.
6. From the repository root, both commands must print nothing:
   ```bash
   find .agents -name '*.md' -exec basename {} \; | sort | uniq -d
   for f in AGENTS.md $(find .agents -name '*.md' -not -path '.agents/plans/*'); do head -n1 "$f" | grep -qx -- '---' || echo "$f"; done
   ```
   Then confirm every wikilink target matches a file name and every link in `AGENTS.md` resolves.
