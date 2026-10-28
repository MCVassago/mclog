# Changelog — 0.4.0

**Released:** 2026-10-28

Every way into the log is guarded by a declared node, and the largest classes are split so
each file does one job. Behaviour, `config.yml` keys, the database schema and the `api`
module are unchanged.

## Added

- `mcvassago.mclog.use` (op) — the `/mclog` command's own `permission` in all four
  `plugin.yml` files. Every subcommand node grants it as a child, so a server that grants
  only `mcvassago.mclog.search` (for example) keeps `/mclog search` working;
  `mcvassago.mclog.*` lists it (#16).

## Changed

- `/mclog` tab completion and help list only the subcommands the sender holds the node
  for (#16).
- `MCLogCommand` routes to one handler per subcommand (#17).
- `MCLogRuntime`, `BatchWriter`, `CaptureQueue`, `PostgresLogStore` and `CentralLogStore`
  are split into single-responsibility classes; `SqliteLogStore` and `PostgresLogStore`
  share their row reads, and one `DaemonThreads` factory replaces two copies (#17).
- `mclog-bukkit`: `BatchWriter.AgentTarget` is now the top-level
  `io.github.mcvassago.mclog.bukkit.capture.AgentTarget` (#17).
