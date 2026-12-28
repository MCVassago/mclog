---
name: add-subcommand
description: Adds a /mclog subcommand with its own permission node. Use when the command needs a new action.
metadata:
  tags: agents/skill area/commands
  related: "permission-nodes plugin-config"
  updated: "2026-12-24"
---

# Add a Subcommand

Outcome: A registered `/mclog` subcommand with a declared node.

## Rules

- Every subcommand has its own node under `mcvassago.mclog` that grants `mcvassago.mclog.use`. Declare it in `Permissions.java` and `plugin.yml` in the same change. Command nodes default to op.

## When to Use

- A new `/mclog {name}` action is needed.

## Steps

1. **Add the node constant.** Declare it in `bukkit/.../bukkit/Permissions.java` under
   `mcvassago.mclog`.
2. **Write the handler.** Add a package-private `final` class in
   `bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/command/` that implements
   `SubCommand`, modelled on `StatusCommand`: `name()`, `permission()`, `help(label)` and
   `execute`.
3. **Stay off the server thread.** In `execute`, get the runtime with
   `CommandContext.running(sender, node)`, which also checks the node, read and write only through
   `runtime.provider()`, whose futures run off the server thread, and answer through
   `CommandContext.reply`, which returns to the sender's own thread on Folia.
4. **List it.** Add the handler to the `listed` list in the `MCLogCommand` constructor.
   Help, tab completion and node filtering follow from that list.
5. **Declare it.** In `bukkit/src/main/resources/plugin.yml`, add
   the node of the subcommand with `mcvassago.mclog.use` as a child, and
   add the node to the `mcvassago.mclog.*` children. Update the `MCLogCommand` class
   comment that lists the subcommands. Leave the `usage` line alone: the server prints it to everyone.
6. **Docs.** Add a row to the table in `wiki/commands.md` and update the usage line there.

## Verification

- `./gradlew build` passes, with `GITHUB_ACTOR` and `GITHUB_TOKEN` set, and the node is in `plugin.yml`.

## Related

- [[permission-nodes]]
- [[plugin-config]]
