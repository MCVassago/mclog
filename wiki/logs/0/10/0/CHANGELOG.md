# Changelog: 0.10.0

**Released:** 2026-12-24

MCLog can tell you when a newer version exists.

## Added

- `/mclog version check` tells you whether a newer version of MCLog exists. It needs
  `mcvassago.mclog.version`, which operators have by default.
- MCLog makes the same check once after every server start and writes the result to the server
  log.

## Changed

- Needs MCLibs 0.5.0 or newer.

## Upgrading

Update MCLibs to 0.5.0 or newer together with MCLog, then restart. Data and existing commands and
permissions did not change. `config.yml` did not change.
