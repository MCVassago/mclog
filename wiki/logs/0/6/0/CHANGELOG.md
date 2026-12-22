# Changelog — 0.6.0

**Released:** 2026-12-22

A smaller MCLog with the same behaviour. The code it shared with other MCEngine family
plugins now comes from the MCLibs plugin, and MCLog talks to MCAgents through a typed
interface instead of reflection.

## Changed

- MCLog needs the MCLibs plugin and MCAgents 7.0.0 or newer.
- The build uses `io.github.mcengine.build-logic` 0.3.0 from the Gradle Plugin Portal.
- `CentralLogStore` no longer follows redirects.

## Removed

- The `agents.model` key of old `config.yml` files is no longer read. Use `agents.text`.
- The library classes `AbstractMCLogPlugin`, `PlatformSupport`, `MCAgentsBridge` and
  `AgentsSettings` of `mclog-bukkit`. Use the MCLibs `PlatformScheduler`, `AgentService`
  and `AgentsSettings`.
- The `exportJar` task and `ENGINE_PLUGIN_JAR_PATH`. Download the jar from the GitHub
  release, or take it from `platforms/engine/build/libs/` after a build.

## Security

- The central server token is only ever sent to the configured server, never to the target
  of a redirect.

## Upgrading

1. Install MCLibs 0.1.0 or newer and MCAgents 7.0.0 or newer.
2. If `config.yml` still has `agents.model`, move its value to `agents.text`.
3. Replace the MCLog jar and restart. Stored logs, commands and permission nodes are
   unchanged.
