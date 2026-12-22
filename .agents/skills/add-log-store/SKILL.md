---
name: add-log-store
description: Adds a database.type backend behind the ILogStore contract. Use when a new storage backend is required.
metadata:
  tags: agents/skill area/storage
  related: "log-stores module-boundaries log-entry-rules"
  updated: "2026-12-22"
---

# Add a Log Store

Outcome: A new `database.type` value backed by an `ILogStore` implementation.

## When to Use

- A new storage backend must be selectable with `database.type`.

## Steps

1. **Implement the contract.** Add the store under
   `common/src/main/java/io/github/mcvassago/mclog/common/store/`, or under `common/central`
   for a remote service, implementing every method of `api/.../storage/ILogStore`. Reuse
   `LogRows` for row mapping, and `Vectors` from `common/vector` for
   embeddings.
2. **Read its settings.** Parse any new `database.<type>.*` keys in `LogConfig.read` into a
   settings record, as `PostgresSettings` is, and update the `databaseType` comment on
   `LogConfig`.
3. **Register it.** Add a case for the new `database.type` value to the `switch` in
   `bukkit/.../bukkit/LogStores.open`.
4. **Add the driver.** If the store needs a JDBC driver the server does not ship, add it to
   the `libraries` section of `platforms/engine/src/main/resources/plugin.yml`, and as
   `compileOnly` in `common/build.gradle`.
5. **Add the config.** Add the type and its block under `database` in all four
   `platforms/engine/src/main/resources/config.yml`.
6. **Test.** Add a test under `common/src/test/java/io/github/mcvassago/mclog/common/`,
   mirroring `SqliteLogStoreTest` or `central/CentralLogStoreTest`.
7. **Docs.** Update the `database` section of `wiki/configuration.md`, and the
   `database.type` list in [[log-stores]].

## Verification

- `./gradlew build` passes ([Build the Plugin](../build-the-plugin/SKILL.md)) with the new store test.

## Related

- [[log-stores]]
- [[module-boundaries]]
- [[log-entry-rules]]
