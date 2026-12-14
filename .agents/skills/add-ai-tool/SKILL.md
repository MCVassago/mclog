---
name: add-ai-tool
description: Adds an MCLog tool that MCAgents offers to agents under the mclog category. Use when agents need a new log or player capability.
metadata:
  tags: agents/skill area/tools
  related: "mcagents-tools permission-nodes module-boundaries"
  updated: "2026-12-14"
---

# Add an AI Tool

Outcome: A registered, permission-guarded `PluginTool`.

## When to Use

- A new AI tool must be offered to MCAgents.

## Steps

1. **Write the tool.** Add a package-private `final` class in
   `tools/src/main/java/io/github/mcvassago/mclog/tools/` that implements `PluginTool`,
   modelled on `GetPlayerNameTool`. Return `List.of(LogTools.CATEGORY_ID)` from
   `getCategories()` and a JSON schema string from `getParametersJsonSchema()`.
2. **Reach the server only through `LogToolPort`.** If the tool needs something the port
   does not offer, add the method to `LogToolPort` and implement it in
   `bukkit/.../tools/BukkitLogToolPort`, plus the test double `tools/src/test/.../FakePort`.
3. **Guard the call.** Wrap the body of `execute` in the matching `ToolAccess` check:
   `anyone`, `operatorOr(port, caller, node, ...)` or `serverOnly`. Read arguments with
   `ToolArguments`.
4. **Pick the node.** Keep the default `getPermission()` (`mcvassago.mclog.tool.<name>`),
   or override it with `LogTools.SEARCH_PERMISSION` when the tool reads the log.
5. **Register it.** Add the tool to `LogTools.registered(port)`, which
   `AbstractMCLogPlugin` hands to `MCAgentsBridge`. A tool only MCLog's own agent uses
   gets a factory like `LogTools.writer` instead and is never registered.
6. **Declare the node.** Add a new node, with its default, to the `permissions` section of
   all four `platforms/*/src/main/resources/plugin.yml`, and to the
   `mcvassago.mclog.tool.*` children when it defaults to `true`.
7. **Test.** Extend `LogToolsTest` (the expected list in
   `registersTheFourReadToolsInTheCategory` and the tool's own behaviour, using
   `FakePort`). `ToolPermissionTest` already covers the adapter.
8. **Docs.** Add the tool to the tables in `wiki/ai-tools.md` (class, arguments, node and
   default).

## Verification

- `./gradlew build` passes ([Build the Plugin](../build-the-plugin/SKILL.md)) including `LogToolsTest` and `ToolPermissionTest`.

## Related

- [[mcagents-tools]]
- [[permission-nodes]]
- [[module-boundaries]]
