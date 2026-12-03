---
name: Add a Subcommand
description: Steps for adding a /mclog subcommand with its own permission node.
---

# Add a Subcommand

Rule this task must keep: [Permission Nodes](../../rules/permissions.md).

## Steps

1. **Add the node constant.** Declare it in `bukkit/.../bukkit/Permissions.java` under
   `mcvassago.mclog`.
2. **Write the handler.** Add a package-private `final` class in
   `bukkit/src/main/java/io/github/mcvassago/mclog/bukkit/command/` that implements
   `SubCommand`, modelled on `StatusCommand`: `name()`, `permission()`, `help(label)` and
   `execute`.
3. **Stay off the server thread.** In `execute`, get the runtime with
   `CommandContext.running(sender, node)`, which also checks the node, run any store or
   embedding work on `runtime.port().background()`, and answer through
   `CommandContext.reply`, which returns to the sender's own thread on Folia.
4. **List it.** Add the handler to the `listed` list in the `MCLogCommand` constructor.
   Help, tab completion and node filtering follow from that list.
5. **Declare it.** In all four `platforms/*/src/main/resources/plugin.yml`, add the
   subcommand to the `usage` line, add its node with `mcvassago.mclog.use` as a child, and
   add the node to the `mcvassago.mclog.*` children. Update the `MCLogCommand` class
   comment that lists the subcommands.
6. **Docs.** Add a row to the table in `wiki/commands.md` and update the usage line there.
