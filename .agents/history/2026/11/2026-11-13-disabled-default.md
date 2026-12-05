---
name: 2026-11-13 Disabled Default
description: Task record for shipping MCLog switched off (enable false) by default, so a server owner configures the log database before it first runs, through release 0.5.1.
tags:
  - agents/history
  - area/config
date: 2026-11-13
---

# Disabled by default

**Status:** done

*Opened on project version 0.5.0; closed on 0.5.1.*

## Goal

A fresh install captures nothing and opens no database until the server owner has set up
`config.yml`, including `database.type`, so MCLog never starts writing into a store nobody
chose. Every MCPlugins plugin follows the same rule.

## Objective

* Every platform `config.yml` (engine, spigotmc, papermc, foliamc) ships `enable: false`.
* A config with no `enable` key is read as `false` too, in the plugin and in `LogConfig`.
* While `enable` is `false` the plugin logs one warning and disables itself, with no error,
  no capture, no database and no command.
* Existing servers keep their own `config.yml`, so an installed `enable: true` is untouched.
* `wiki/configuration.md` shows the new default.
* `./gradlew build` passes; Publish and Release are green on 0.5.1.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Missing `enable` key | Read as `false`, matching the shipped default. |
| Version | `0.5.1`: a default changes, nothing breaks for an installed server. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Record the plan | `plan/disabled-default` | #25 |
| 2 | Ship the plugin disabled | `fix/disabled-default` | #26 |
| 3 | Release 0.5.1 | `release/0.5.1` | #27 |

## Progress

### Task 1 — plan/disabled-default

Record opened. Nothing built yet.

### Task 2 — fix/disabled-default

* All four platform `config.yml` ship `enable: false`, with a comment to set up `database`
  first.
* `AbstractMCLogPlugin#onEnable` and `LogConfig#read` read a missing `enable` key as
  `false`.
* `wiki/configuration.md` shows `false` as the default.

### Task 3 — release/0.5.1

`project-version` 0.5.1, `wiki/logs/0/5/1/CHANGELOG.md`, record closed.
