# MCVassago (`mclog`)

**Asynchronous background logging for Minecraft servers, written and searched by AI**

`mclog` captures server events, commands, and packets in both directions, has an
[MCAgents](https://github.com/MCPaimon/mcagents) agent write each worthwhile capture to a
log database with a vector embedding, and lets agents search that log semantically.

## Project Overview

* **Platform:** [github.com](https://github.com)
* **Organization:** [MCVassago](https://github.com/MCVassago)
* **Repository:** [mclog](https://github.com/MCVassago/mclog)

## Modules

| Module | Published | Role |
|---|---|---|
| `api` | `io.github.mcvassago:mclog-api` | Pure Java contracts and models. |
| `common` | `io.github.mcvassago:mclog-common` | Log stores, embeddings, formatting. |
| `bukkit` | `io.github.mcvassago:mclog-bukkit` | The shared Bukkit plugin core. |
| `tools` | bundled | The MCAgents AI tools. |
| `platforms:spigotmc`, `papermc`, `foliamc` | bundled | Platform entry points and schedulers. |
| `platforms:engine` | bundled | Shades everything into the universal `MCLog-{version}.jar`. |

## Build

```bash
./gradlew build
```

The universal jar is `platforms/engine/build/libs/MCLog-{version}.jar`. MCLog requires
MCAgents on the server.

## Documentation

[Installation](wiki/installation.md) · [Configuration](wiki/configuration.md) ·
[Capture](wiki/capture.md) · [Commands](wiki/commands.md) · [AI tools](wiki/ai-tools.md)
