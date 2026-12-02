---
name: Memory Index
description: Index of the MCLog task records an agent reads to continue work instead of restarting it.
---

# Memory Index

**Scope:** `.agents/memory/`
**Parent:** [root-index](root-index.md)

## Tasks

| File | Purpose |
|---|---|
| [`../memory/tasks/mclog-bootstrap.md`](../memory/tasks/mclog-bootstrap.md) | Record of the initial build of MCLog, task by task, through release 0.1.0. |
| [`../memory/tasks/capture-srp.md`](../memory/tasks/capture-srp.md) | Record of splitting the event and packet capture into single-responsibility classes, through release 0.2.0. |
| [`../memory/tasks/central-store.md`](../memory/tasks/central-store.md) | Record of the `database.type: central` log store on the central server, through release 0.3.0. |
| [`../memory/tasks/plugin-refactor.md`](../memory/tasks/plugin-refactor.md) | Record of the `/mclog` permission audit and the single-responsibility split, through release 0.4.0. |
| [`../memory/tasks/gradle-plugin-adoption.md`](../memory/tasks/gradle-plugin-adoption.md) | Record of moving the root build onto the shared `io.github.mcengine.build-logic` convention plugin; closes with release 0.4.1. |
| [`../memory/tasks/tool-permissions.md`](../memory/tasks/tool-permissions.md) | Record of giving every AI tool a permission node for MCAgents to filter by; closes with release 0.5.0. |
| [`../memory/tasks/disabled-default.md`](../memory/tasks/disabled-default.md) | Record of shipping the plugin with `enable: false` by default; closes with release 0.5.1. |
| [`../memory/tasks/softdepend-universe.md`](../memory/tasks/softdepend-universe.md) | Record of listing MCMultiverse and MCRealm under `softdepend` in every `plugin.yml`; closes with release 0.5.2. |
