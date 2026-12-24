---
name: mclog-search-entries
description: Lets another plugin search the activity log of MCLog by meaning, not by exact words. Use it when your plugin answers a question about what happened on the server, such as who traded with a player.
metadata:
  tags: agents/skill plugin/mclog
  updated: "2026-12-24"
---

# Search the Log of MCLog

This skill finds the entries closest in meaning to a question.

## When to Use

- A moderation menu shows what a player did around a subject.

Not for the newest entries: use `recent(limit)`.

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
    compileOnly 'io.github.mcvassago:mclog-api:0.10.0'
    compileOnly 'io.github.mcvassago:mclog-common:0.10.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.common.MCLogProvider;
import org.bukkit.Bukkit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Searches the server log. */
public final class Evidence {

    /** @return a future with matching lines; empty without MCLog */
    public CompletableFuture<List<String>> about(String playerName, UUID playerId, String subject) {
        MCLogProvider mclog = mclog();
        if (mclog == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        return mclog.search(playerName + " (" + playerId + "): " + subject, 10)
                .thenApply(matches -> matches.stream()
                        .filter(match -> match.similarity() > 0.2)
                        .map(match -> match.entry().createdAt() + " " + match.entry().contents())
                        .toList());
    }

    /** The API of MCLog, or null on a server without it. Looked up at every call: a reload replaces it. */
    private static MCLogProvider mclog() {
        return Bukkit.getPluginManager().isPluginEnabled("MCLog")
                ? Bukkit.getServicesManager().load(MCLogProvider.class) : null;
    }
}
```

2. The signature: `CompletableFuture<List<LogMatch>> search(String query, int limit)`: closest first. `limit` is
   kept between 1 and 100. There is no filter by player or time: put the player's name and UUID in the query and
   check the results.

- `io.github.mcvassago.mclog.api.model.LogMatch(LogEntry entry, double similarity)`: cosine similarity from -1 to 1,
  higher is closer. Pick your own cut-off.
- `io.github.mcvassago.mclog.api.model.LogEntry(long id, String contents, Instant createdAt)`.

3. Know the cost and the limits. Each search asks the embedding service once, on the server's key. Only entries
   embedded with the current model are found. Show results to staff only: entries hold what players did and said.

4. Handle failures. The future fails when the query is null or blank, or the embedding service or database failed.

The work runs on MCLog's database threads, so you may call this on any thread. The future completes on such a
thread: do not touch a player or a world there. Go back to the thread of the player first, on Folia with the
scheduler of the entity. Never call `join()` or `get()` on a game thread.

`/mclog reload` replaces the provider. Look it up at every call and never keep it: a replaced one throws a
`RejectedExecutionException`.

A failed future carries the error as the cause of a `CompletionException`. MCLog's own errors are
`io.github.mcvassago.mclog.api.LogException`.

## Without MCLog

`about` gives an empty list, which does not mean nothing happened. The provider is also missing while `enable` is `false` in `plugins/MCLog/config.yml`, which is the default, and
when MCLog could not open its database.

## Verification

1. Write or cause a known event, such as saying a word in chat.
2. After MCLog stored it, `about` with that subject lists it.
