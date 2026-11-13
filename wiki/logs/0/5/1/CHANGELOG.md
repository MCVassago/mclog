# Changelog — 0.5.1

**Released:** 2026-11-13

A patch release. A fresh MCLog install starts switched off, so the server owner sets up
the log database before anything is captured.

## Changed

- Every platform `config.yml` ships `enable: false`, with a comment to set up `database`
  first (#26).
- A `config.yml` with no `enable` key is read as `false` (#26).

## Upgrading

Drop in the new jar. An installed server keeps its own `config.yml` and its
`enable: true`, so nothing changes. On a new server, set up `database`, set
`enable: true`, and restart.
