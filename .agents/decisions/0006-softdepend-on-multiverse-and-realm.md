---
name: 0006 Softdepend on MCMultiverse and MCRealm
description: MCMultiverse and MCRealm are listed under softdepend in every plugin.yml.
tags:
  - agents/decision
date: 2026-11-14
status: accepted
related:
  - "[[module-boundaries]]"
---

# 0006 Softdepend on MCMultiverse and MCRealm

## Context

Other MCEngine-family plugins must enable before MCLog when installed, but MCLog must run without them.

## Decision

List `MCMultiverse` and `MCRealm` under `softdepend` in the four `plugin.yml` files. MCAgents stays the only `depend`.

## Consequences

Load order is fixed without a hard dependency. Released as 0.5.2.

## Evidence

- [[2026-11-14-softdepend-universe]]; `platforms/engine/src/main/resources/plugin.yml`
