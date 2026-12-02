---
name: Module Boundaries
description: What each MCLog module may depend on, and how MCLog binds to MCAgents without compiling against it.
---

# Module Boundaries

* `api`, `common` and `tools` are pure Java. They never import a Bukkit, Paper, Folia or
  MCAgents type.
* Only `bukkit` and the `platforms:*` modules compile against a server API.
* MCAgents is the only hard dependency (`depend: [MCAgents]` in every `plugin.yml`).
  MCMultiverse and MCRealm are `softdepend` only, for load order.
* MCLog binds to MCAgents by reflection (`tools/.../MCAgentsToolAdapter`,
  `bukkit/.../bridge/MCAgentsBridge`) and never compiles against it, because MCAgents'
  packages live in another organization's registry.
* Database drivers (HikariCP, PostgreSQL) come from the `plugin.yml` `libraries`
  section, not from shading.

Module contents: [`repository-map.md`](../wiki/context/repository-map.md).
