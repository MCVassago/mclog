package io.github.mcvassago.mclog.tools;

import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.api.storage.ILogStore;
import io.github.mcvassago.mclog.common.MCLogProvider;
import io.github.mcvassago.mclog.common.service.EmbeddingTarget;
import io.github.mcvassago.mclog.common.service.LogService;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * An in-memory server side for the tool tests.
 */
final class FakePort implements LogToolPort {

    final Map<UUID, LogPlayer> players = new HashMap<>();
    final Set<UUID> online = new HashSet<>();
    final Set<UUID> operators = new HashSet<>();
    final Set<UUID> searchers = new HashSet<>();
    private final MCLogProvider log;

    FakePort(LogService logs, ILogStore store) {
        this.log = new MCLogProvider(logs, store,
                () -> new EmbeddingTarget("https://ai.test", "openai/text-embedding-3-small", "key"), Runnable::run);
    }

    LogPlayer add(String name, boolean isOnline) {
        LogPlayer player = new LogPlayer(UUID.nameUUIDFromBytes(name.getBytes()), name);
        this.players.put(player.uuid(), player);
        if (isOnline) {
            this.online.add(player.uuid());
        }
        return player;
    }

    @Override
    public Optional<LogPlayer> playerByName(String name) {
        return this.players.values().stream().filter(p -> p.name().equalsIgnoreCase(name)).findFirst();
    }

    @Override
    public Optional<LogPlayer> playerByUuid(UUID uuid) {
        return Optional.ofNullable(this.players.get(uuid));
    }

    @Override
    public boolean isOnline(UUID uuid) {
        return this.online.contains(uuid);
    }

    @Override
    public CompletableFuture<Boolean> isOperator(UUID uuid) {
        return CompletableFuture.completedFuture(this.operators.contains(uuid));
    }

    @Override
    public CompletableFuture<Boolean> hasPermission(UUID uuid, String permission) {
        return CompletableFuture.completedFuture(this.searchers.contains(uuid));
    }

    @Override
    public MCLogProvider log() {
        return this.log;
    }
}
