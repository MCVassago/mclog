---
name: Log Entry Rules
description: The rules every MCLog log entry and stored model identifier must follow so embedding search keeps working.
---

# Log Entry Rules

* A log entry's `contents` names every player involved by exact name and by UUID, so an
  embedding search for a player finds their entries. `common/.../format/Contents.java`
  checks this.
* A stored `model_name` is `{platform}/{model}`, lower-cased before the write.
  `api/.../ModelNames.java` validates and normalizes it.

The tables and `database.type` values (`sqlite`, `postgresql`, `central`) are documented
in `wiki/configuration.md`.
