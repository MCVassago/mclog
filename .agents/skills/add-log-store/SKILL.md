---
name: add-log-store
description: Adds a database.type backend behind the ILogStore contract. Use when a new storage backend is required.
metadata:
  tags: agents/skill area/storage
  related: "log-stores module-boundaries log-entry-rules"
  updated: "2026-12-26"
---

# Add a Log Store

Outcome: A new `database.type` value backed by an `ILogStore` implementation.

## Rules

- Every `ILogStore` method may block; it is called only from background threads. Stores are thread safe and throw `LogException`.
- `common` is pure Java. Drivers come from MCLibs and are never shaded.
- A stored model name is `{platform}/{model}` in lower case (`ModelNames.normalize`).
- Only `MCLogProvider` and `LogService` are called from outside; do not add a store getter.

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
4. **Add the driver.** A driver that MCLibs does not list yet goes into the `plugin.yml` of MCLibs
   (`MCEngine/mclibs`) first, and MCLibs is released. Then add it as `compileOnly` in
   `common/build.gradle`, at the version MCLibs lists. Never add a `libraries` block here.
5. **Add the config.** Add the type and its block under `database` in
   `bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/DefaultSettings.java`.
6. **Test.** Add a test under `common/src/test/java/io/github/mcvassago/mclog/common/`,
   mirroring `SqliteLogStoreTest` or `central/CentralLogStoreTest`.
7. **Docs.** Update the `database` section of `wiki/configuration.md`, and the
   `database.type` list in `.agents/storage/log-stores.md`.

## Verification

- `./gradlew build` passes, with `GITHUB_ACTOR` and `GITHUB_TOKEN` set, with the new store test.

## Related

- [[log-stores]]
- [[module-boundaries]]
- [[log-entry-rules]]
