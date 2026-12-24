---
name: mclog-read-status
description: Lets another plugin read how many entries MCLog holds, which database it uses and which embedding model. Use it when your plugin shows a health or status page.
metadata:
  tags: agents/skill plugin/mclog
  updated: "2026-12-24"
---

# Read the Status of MCLog

This skill reads numbers and names about the log, not its entries.

## When to Use

- A status command or web page reports on the server plugins.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- `plugin.yml` of your plugin:

```yaml
softdepend: [MCLog]
```

  MCLog itself needs the MCLibs and MCAgents plugins on the server.

- `build.gradle` of your plugin. The environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` hold a
  GitHub account and a token that can read packages. MCLog is private, so the account needs access to it.

```groovy
repositories {
    maven {
        url = 'https://maven.pkg.github.com/MCVassago/mclog'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'io.github.mcvassago:mclog-api:0.10.1'
    compileOnly 'io.github.mcvassago:mclog-common:0.10.1'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcvassago.mclog.common.MCLogProvider;
import org.bukkit.Bukkit;
import java.util.concurrent.CompletableFuture;

/** Describes MCLog. */
public final class LogHealth {

    /** @return a future with one line about the log */
    public CompletableFuture<String> line() {
        MCLogProvider mclog = mclog();
        if (mclog == null) {
            return CompletableFuture.completedFuture("MCLog: not running");
        }
        String backend = mclog.backend();
        String model = mclog.embeddingModel();
        return mclog.count().thenApply(count -> "MCLog: " + count + " entries in " + backend + ", " + model);
    }

    /** The API of MCLog, or null on a server without it. Looked up at every call: a reload replaces it. */
    private static MCLogProvider mclog() {
        return Bukkit.getPluginManager().isPluginEnabled("MCLog")
                ? Bukkit.getServicesManager().load(MCLogProvider.class) : null;
    }
}
```

2. The signatures:

   - `CompletableFuture<Long> count()`: the number of stored entries. It fails when the database could not be read.
   - `String backend()`: `sqlite`, `postgresql` or `central`. Never blocks.
   - `String embeddingModel()`: the model new entries are embedded with, as `{platform}/{model}`. Never blocks.

The work runs on MCLog's database threads, so you may call this on any thread. The future completes on such a
thread: do not touch a player or a world there. Go back to the thread of the player first, on Folia with the
scheduler of the entity. Never call `join()` or `get()` on a game thread.

`/mclog reload` replaces the provider. Look it up at every call and never keep it: a replaced one throws a
`RejectedExecutionException`.

A failed future carries the error as the cause of a `CompletionException`. MCLog's own errors are
`io.github.mcvassago.mclog.api.LogException`.

## Without MCLog

`line` says MCLog is not running. The provider is also missing while `enable` is `false` in `plugins/MCLog/config.yml`, which is the default, and
when MCLog could not open its database.

## Verification

1. Run `/mclog status`.
2. `line` shows the same count, database and model.
