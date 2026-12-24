---
name: One API File
description: Added MCLogProvider as the whole API of MCLog.
tags:
  - agents/history
date: 2026-12-24
---

# One API File

- Added `common/.../MCLogProvider`, registered with the services manager.
- `/mclog` commands, AI tools and the plain entry writer use it.
- Moved `LogService.WriteResult` to `api/model/WriteResult`; removed `LogService.store()`.
- Why: [[0008-one-api-file]].
