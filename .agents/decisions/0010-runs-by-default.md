---
name: 0010 Runs by Default
description: config.yml has no enable key; the plugin starts when it is installed.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[0005-disabled-by-default]]"
  - "[[2026-12-24-run-by-default]]"
---

# 0010 Runs by Default

## Context

[[0005-disabled-by-default]] shipped the plugin switched off until the owner of the server set `enable: true`. The owner of the project wants every plugin to run right after it is installed.

## Decision

- There is no `enable` key and no check for one. A key left in an old `config.yml` is ignored.
- The default storage is SQLite, a file in the plugin folder, so the first start needs no setup.

## Consequences

- A server that kept the jar with `enable: false` runs the plugin after the update. Remove the jar to keep it off.
