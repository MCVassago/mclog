---
name: Module Boundaries
description: What each MCLog module may depend on, and how it uses MCLibs and MCAgents.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[module-layout]]"
  - "[[0007-shared-code-from-mclibs]]"
source-paths:
  - build.gradle
  - platforms/engine/src/main/resources/plugin.yml
updated: 2026-12-24
---

# Module Boundaries

Module contents are in [[module-layout]].

## Rules and Invariants

- `common/.../common/MCLogProvider` is the whole API. Each function makes one call, holds no logic and has the only Javadoc of the function. Logic goes to a class next to it, such as `LogService` or `ReadLimit`. It has no getter for the store or threads. `MCLogProviderTest` enforces it: [[0008-one-api-file]]. ^api-file-rule
- `MCLogLifecycle` registers the provider with the services manager after the database opens, and unregisters it before closing, also on `/mclog reload`.
- `api`, `common` and `tools` are pure Java. They never import a server type. ^pure-java-rule
- Only `bukkit` compiles against a server API, the Spigot API. Threading differences between servers are behind the MCLibs `PlatformScheduler`.
- `plugin.yml` has `depend: [MCLibs, MCAgents]`. MCMultiverse and MCRealm are `softdepend` only, for load order: [[0006-softdepend-on-multiverse-and-realm]].
- MCLibs (`io.github.mcengine:plugin-libs-*`) is `compileOnly` and never shaded: the server loads it once for every plugin. `common` uses its central client, `tools` its agent contract, `bukkit` its scheduler and agent lookup: [[0007-shared-code-from-mclibs]].
- No module names an MCAgents type. MCLog talks to the MCLibs `AgentService`, looked up on each use because it is gone while MCAgents is off.
- Database drivers (HikariCP, PostgreSQL) come from MCLibs, which lists them in its `plugin.yml`. They are `compileOnly` here, never shaded.
