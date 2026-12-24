---
name: add-provider-function
description: Steps for adding one function to MCLogProvider, the whole API of MCLog, with its worker class, test, docs and user skill.
metadata:
  tags: agents/skill area/api
  updated: "2026-12-24"
---

# Add a Provider Function

`common/src/main/java/io/github/mcvassago/mclog/common/MCLogProvider.java` is the only API of MCLog. Other plugins load it from the Bukkit services manager, and the `/mclog` commands, AI tools and plain entry writer call it.

## When to Use

- Another plugin, a command or a tool needs something MCLog does not offer yet.

## Steps

1. **Put the work in its own class.** Storage goes into `api/.../storage/ILogStore` and all three stores (`SqliteLogStore`, `PostgresLogStore`, `central/CentralLogStore`). Logic with embeddings goes into `common/.../service/LogService`. Other rules get a class next to the provider, as `ReadLimit` does.
2. **Add the function.** One call, no loop, stream, lock, logging, SQL or HTTP, and no getter for a collaborator. Database work returns a future on the given threads:
   ```java
   public CompletableFuture<List<LogEntry>> recent(int limit) {
       return CompletableFuture.supplyAsync(() -> store.recent(ReadLimit.clamp(limit)), runner);
   }
   ```
3. **Write its Javadoc.** It is the only documentation of the function: what it does, parameters, what the future holds, when it fails, whether a game thread may call it.
4. **Test** the class that does the work under `common/src/test/java/io/github/mcvassago/mclog/common/`. `MCLogProviderTest` already fails on logic in the provider.
5. **Docs.** Add it to the matching `skills/mclog-*/SKILL.md` with its signature, or add a new `skills/mclog-{verb}-{noun}/SKILL.md` for a new job. Update the function list in `README.md` and add a history entry in `.agents/history/`.
6. **Verify.** `./gradlew build` with `GITHUB_ACTOR` and `GITHUB_TOKEN` set.

## Related

- [[module-boundaries|Module Boundaries]]
