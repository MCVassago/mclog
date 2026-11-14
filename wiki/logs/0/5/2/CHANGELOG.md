# Changelog — 0.5.2

**Released:** 2026-11-14

A patch release. Every platform `plugin.yml` lists MCMultiverse and MCRealm under
`softdepend`, so when either is installed it enables before MCLog. Neither is required,
and MCLog does not call either of them.

## Changed

- Every platform `plugin.yml` (engine, spigotmc, papermc, foliamc) lists `MCMultiverse`
  and `MCRealm` under `softdepend`, a new key beside `depend: [MCAgents]` (#29).

## Upgrading

Drop in the new jar. No config, storage, command or permission change.
