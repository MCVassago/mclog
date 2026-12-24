---
name: mclog-write-entry
description: Lets another plugin add an entry to the server's activity log of MCLog, so staff and AI agents can find it later by meaning. Use it when your plugin does something worth recording, such as a trade or a punishment.
metadata:
  tags: agents/skill plugin/mclog
  updated: "2026-12-24"
---

# Write an Entry into MCLog

MCLog keeps a searchable log of the server. This skill adds one entry to it.

## When to Use

- Your plugin records a trade, a ban or a claim change.

Not for chat, commands or common server events: MCLog captures those itself.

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

import io.github.mcvassago.mclog.api.model.WriteResult;
import io.github.mcvassago.mclog.common.MCLogProvider;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.concurrent.CompletableFuture;

/** Records trades. */
public final class TradeLog {

    /** @return a future with the id of the entry, or -1 without MCLog. Call it on the thread of the player. */
    public CompletableFuture<Long> traded(Player player, String what) {
        MCLogProvider mclog = mclog();
        if (mclog == null) {
            return CompletableFuture.completedFuture(-1L);
        }
        String who = player.getName() + " (" + player.getUniqueId() + ")";
        return mclog.write(who + " traded " + what + ".").thenApply((WriteResult result) -> {
            result.embeddingError().ifPresent(error ->
                    Bukkit.getLogger().warning("Logged, but not searchable: " + error));
            return result.entry().id();
        });
    }

    /** The API of MCLog, or null on a server without it. Looked up at every call: a reload replaces it. */
    private static MCLogProvider mclog() {
        return Bukkit.getPluginManager().isPluginEnabled("MCLog")
                ? Bukkit.getServicesManager().load(MCLogProvider.class) : null;
    }
}
```

2. The signature: `CompletableFuture<WriteResult> write(String contents)`. The text is stored as written, without
   surrounding space.

- `io.github.mcvassago.mclog.api.model.WriteResult(LogEntry entry, Optional<String> embeddingError)`. A filled
  `embeddingError` means the entry is stored, but a search does not find it.
- `io.github.mcvassago.mclog.api.model.LogEntry(long id, String contents, Instant createdAt)`.

3. Write for the reader. One clear sentence that stands alone. Name every player as `Name (uuid)`, so a search for
   either finds the entry. Do not put passwords or keys in it.

4. Know the cost. Each write asks the embedding service once, on the server's key. Do not write in a tight loop or
   on every movement.

5. Handle failures. The future fails when the text is null or blank or the database cannot store it.

The work runs on MCLog's database threads, so you may call this on any thread. The future completes on such a
thread: do not touch a player or a world there. Go back to the thread of the player first, on Folia with the
scheduler of the entity. Never call `join()` or `get()` on a game thread.

`/mclog reload` replaces the provider. Look it up at every call and never keep it: a replaced one throws a
`RejectedExecutionException`.

A failed future carries the error as the cause of a `CompletionException`. MCLog's own errors are
`io.github.mcvassago.mclog.api.LogException`.

## Without MCLog

`traded` gives -1. The provider is also missing while `enable` is `false` in `plugins/MCLog/config.yml`, which is the default, and
when MCLog could not open its database.

## Verification

1. Call `traded` for yourself.
2. `/mclog recent` shows the sentence with your name and UUID.
