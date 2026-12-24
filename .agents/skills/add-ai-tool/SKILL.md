---
name: add-ai-tool
description: Adds an MCLog tool that MCAgents offers to agents under the mclog category. Use when agents need a new log or player capability.
metadata:
  tags: agents/skill area/tools
  related: "mcagents-tools permission-nodes module-boundaries"
  updated: "2026-12-24"
---

# Add an AI Tool

Outcome: A registered, permission-guarded `AgentTool`.

## Rules

- `tools/` is pure Java: no server type and no MCAgents type. MCLibs is `compileOnly` and never shaded.
- Every tool has a node: `mcvassago.mclog.tool.<tool_name>`, or `mcvassago.mclog.search` for a tool that reads the log. Declare it in `plugin.yml` in the same change.
- A log entry names every player as `Name (uuid)`.

## When to Use

- A new AI tool must be offered to MCAgents.

## Steps

1. **Write the tool.** Add a package-private `final` class in
   `tools/src/main/java/io/github/mcvassago/mclog/tools/` that implements the
   MCLibs `AgentTool`, modelled on `GetPlayerNameTool`. Return `List.of(LogTools.CATEGORY_ID)` from
   `getCategories()` and a JSON schema string from `getParametersJsonSchema()`.
2. **Reach the server only through `LogToolPort`, and the log only through `port.log()`**
   (`MCLogProvider`). If the tool needs something from the server that the port
   does not offer, add the method to `LogToolPort` and implement it in
   `bukkit/.../tools/BukkitLogToolPort`, plus the test double `tools/src/test/.../FakePort`.
3. **Guard the call.** Wrap the body of `execute` in the matching `ToolAccess` check:
   `anyone`, `operatorOr(port, caller, node, ...)` or `serverOnly`. Read arguments with
   `LogArguments` or the MCLibs `ToolArguments`.
4. **Pick the node.** Return `LogTools.TOOL_PERMISSION_PREFIX + getName()` from
   `getPermission()`, or `LogTools.SEARCH_PERMISSION` when the tool reads the log.
5. **Register it.** Add the tool to `LogTools.registered(port)`, which
   `MCLogLifecycle` hands to MCAgents. A tool only MCLog's own agent uses
   gets a factory like `LogTools.writer` instead and is never registered.
6. **Declare the node.** Add a new node, with its default, to the `permissions` section of
   `platforms/engine/src/main/resources/plugin.yml`, and to the
   `mcvassago.mclog.tool.*` children when it defaults to `true`.
7. **Test.** Extend `LogToolsTest` (the expected list in
   `registersTheFourReadToolsInTheCategory` and the tool's own behaviour, using
   `FakePort`). Add its node to `ToolPermissionTest`.
8. **Docs.** Add the tool to the tables in `wiki/ai-tools.md` (class, arguments, node and
   default).

## Verification

- `./gradlew build` passes, with `GITHUB_ACTOR` and `GITHUB_TOKEN` set, including `LogToolsTest` and `ToolPermissionTest`.

## Related

- [[mcagents-tools]]
- [[permission-nodes]]
- [[module-boundaries]]
