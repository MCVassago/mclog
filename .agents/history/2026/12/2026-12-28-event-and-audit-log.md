---
name: Event and Audit Log
description: MCLog writes its changes to the event and audit log of MCLibs.
tags:
  - agents/history
date: 2026-12-28
---

# Event and Audit Log

The owner asked for a detailed log in every plugin, as MCMultiverse and MCRealm have one.

- `PluginLogs.enable` of MCLibs 0.14.0 records commands, menus, warnings, the start and the stop, and adds `/mclog log`, behind `mcvassago.mclog.log`.
- `StoreLogEntries` says for each call of `ILogStore` what it changed. The lifecycle opens the storage through `PluginLogs.of(plugin).observe(...)`, so no caller has to write an entry.
- Captured entries are not written a second time: only starts and deletions are.
- MCLibs 0.14.0 is needed now.

## Tests

- `StoreLogEntriesTest` calls the storage and compares every entry, and fails when a secret reaches one.
- The descriptor tests know the new node.

## Verification

- `./gradlew build` passed on 2026-12-28. Not run on a live server.
