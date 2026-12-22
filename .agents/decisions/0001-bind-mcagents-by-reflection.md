---
name: 0001 Bind MCAgents by Reflection
description: MCLog reaches MCAgents by reflection and never compiles against it.
tags:
  - agents/decision
date: 2026-10-26
status: superseded
related:
  - "[[module-boundaries]]"
  - "[[0007-shared-code-from-mclibs]]"
---

# 0001 Bind MCAgents by Reflection

## Context

MCAgents' packages live in another organization's registry that MCLog's CI cannot read.

## Decision

Bind to MCAgents through `MCAgentsToolAdapter` and `MCAgentsBridge` by reflection. `depend: [MCAgents]` makes it a hard dependency at load time.

## Consequences

`api`, `common` and `tools` stay free of MCAgents types. Signature changes in MCAgents surface at runtime, not at compile time.

## Evidence

- [[2026-10-26-mclog-bootstrap]] (decision table); `tools/.../MCAgentsToolAdapter`
