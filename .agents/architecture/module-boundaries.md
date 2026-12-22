---
name: Module Boundaries
description: What each MCLog module may depend on, and how MCLog binds to MCAgents without compiling against it.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[module-layout]]"
  - "[[0001-bind-mcagents-by-reflection]]"
source-paths:
  - tools/src/main/java/io/github/mcvassago/mclog/tools/MCAgentsToolAdapter.java
  - bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/bridge/MCAgentsBridge.java
updated: 2026-12-22
---

# Module Boundaries

Module contents are in [[module-layout]].

## Rules and Invariants

- `api`, `common` and `tools` are pure Java. They never import a Bukkit, Paper, Folia or MCAgents type. ^pure-java-rule
- Only `bukkit` (Spigot API) and `platforms:engine` (Folia API) compile against a server API.
- MCAgents is the only hard dependency (`depend: [MCAgents]` in `plugin.yml`). MCMultiverse and MCRealm are `softdepend` only, for load order: [[0006-softdepend-on-multiverse-and-realm]].
- MCLog binds to MCAgents by reflection in `tools/.../MCAgentsToolAdapter` and `bukkit/.../bridge/MCAgentsBridge` and never compiles against it: [[0001-bind-mcagents-by-reflection]].
- Database drivers (HikariCP, PostgreSQL) come from the `plugin.yml` `libraries` section, not from shading.
