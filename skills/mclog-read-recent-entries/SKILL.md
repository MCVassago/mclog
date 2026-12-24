---
name: mclog-read-recent-entries
description: Lets another plugin read the newest entries of MCLog's activity log. Use it when your plugin shows what just happened on the server.
metadata:
  tags: agents/skill plugin/mclog
  updated: "2026-12-24"
---

# Read the Newest Entries of MCLog

This skill reads the latest entries, newest first.

## When to Use

- A staff dashboard shows the last events.

Not to find a subject: use `search(query, limit)`.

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

import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.common.MCLogProvider;
import org.bukkit.Bukkit;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Reads the latest log entries. */
public final class LogFeed {

    /** @return a future with up to 20 lines, newest first; empty without MCLog */
    public CompletableFuture<List<String>> latest() {
        MCLogProvider mclog = mclog();
        if (mclog == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        return mclog.recent(20).thenApply(entries -> entries.stream()
                .map((LogEntry entry) -> "#" + entry.id() + " " + entry.contents())
                .toList());
    }

    /** The API of MCLog, or null on a server without it. Looked up at every call: a reload replaces it. */
    private static MCLogProvider mclog() {
        return Bukkit.getPluginManager().isPluginEnabled("MCLog")
                ? Bukkit.getServicesManager().load(MCLogProvider.class) : null;
    }
}
```

2. The signature: `CompletableFuture<List<LogEntry>> recent(int limit)`: `limit` is kept between 1 and 100.

- `io.github.mcvassago.mclog.api.model.LogEntry(long id, String contents, Instant createdAt)`.

3. Captured events appear after a delay, because MCLog writes them in batches. Show entries to staff only: they hold
   what players did and said.

4. Handle failures. The future fails when the database could not be read.

The work runs on MCLog's database threads, so you may call this on any thread. The future completes on such a
thread: do not touch a player or a world there. Go back to the thread of the player first, on Folia with the
scheduler of the entity. Never call `join()` or `get()` on a game thread.

`/mclog reload` replaces the provider. Look it up at every call and never keep it: a replaced one throws a
`RejectedExecutionException`.

A failed future carries the error as the cause of a `CompletionException`. MCLog's own errors are
`io.github.mcvassago.mclog.api.LogException`.

## Without MCLog

`latest` gives an empty list. The provider is also missing while `enable` is `false` in `plugins/MCLog/config.yml`, which is the default, and
when MCLog could not open its database.

## Verification

1. Run `/mclog recent`.
2. `latest` returns the same newest entries.
