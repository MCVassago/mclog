package io.github.mcvassago.mclog.bukkit.tools;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.common.service.EmbeddingTarget;
import io.github.mcvassago.mclog.common.service.LogService;
import io.github.mcvassago.mclog.tools.LogToolPort;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The server side of the tools, on Bukkit.
 *
 * <p>Name and UUID lookups read only the server's player cache, never Mojang's
 * API, so they are safe off the main thread. Operator and permission checks
 * run where the player may be touched — the main thread, or the player's
 * region on Folia — through {@link PlatformScheduler#executeForEntity}.</p>
 */
public final class BukkitLogToolPort implements LogToolPort {

    /**
     * The server's scheduling.
     */
    private final PlatformScheduler scheduler;

    /**
     * The log.
     */
    private final LogService logs;

    /**
     * Resolves the embedding model and key per call.
     */
    private final Supplier<EmbeddingTarget> embedding;

    /**
     * Runs database and embedding work.
     */
    private final Executor background;

    /**
     * Builds the port.
     *
     * @param scheduler  The server's scheduling.
     * @param logs       The log.
     * @param embedding  Resolves the embedding model and key per call.
     * @param background Runs database and embedding work; never a server thread.
     */
    public BukkitLogToolPort(PlatformScheduler scheduler, LogService logs,
                             Supplier<EmbeddingTarget> embedding, Executor background) {
        this.scheduler = scheduler;
        this.logs = logs;
        this.embedding = embedding;
        this.background = background;
    }

    @Override
    public Optional<LogPlayer> playerByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        Player online = Bukkit.getPlayerExact(name.strip());
        if (online != null) {
            return Optional.of(new LogPlayer(online.getUniqueId(), online.getName()));
        }
        for (OfflinePlayer known : Bukkit.getOfflinePlayers()) {
            if (known.getName() != null && known.getName().equalsIgnoreCase(name.strip())) {
                return Optional.of(new LogPlayer(known.getUniqueId(), known.getName()));
            }
        }
        return Optional.empty();
    }

    @Override
    public Optional<LogPlayer> playerByUuid(UUID uuid) {
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            return Optional.of(new LogPlayer(online.getUniqueId(), online.getName()));
        }
        OfflinePlayer known = Bukkit.getOfflinePlayer(uuid);
        return (known.getName() == null || !known.hasPlayedBefore())
                ? Optional.empty()
                : Optional.of(new LogPlayer(uuid, known.getName()));
    }

    @Override
    public boolean isOnline(UUID uuid) {
        return Bukkit.getPlayer(uuid) != null;
    }

    @Override
    public CompletableFuture<Boolean> isOperator(UUID uuid) {
        return onPlayer(uuid, Player::isOp);
    }

    @Override
    public CompletableFuture<Boolean> hasPermission(UUID uuid, String permission) {
        return onPlayer(uuid, player -> player.hasPermission(permission));
    }

    /**
     * Runs a check where the player may be touched.
     *
     * @param uuid  The player.
     * @param check The check.
     * @return A future completing with the answer; false when the player left.
     */
    private CompletableFuture<Boolean> onPlayer(UUID uuid, Predicate<Player> check) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null) {
            return CompletableFuture.completedFuture(false);
        }
        CompletableFuture<Boolean> answer = new CompletableFuture<>();
        this.scheduler.executeForEntity(player, () ->
                answer.complete(player.isOnline() && check.test(player)));
        // Folia skips the task when the player leaves first; never leave the tool hanging.
        return answer.completeOnTimeout(false, 10, TimeUnit.SECONDS);
    }

    @Override
    public LogService logs() {
        return this.logs;
    }

    @Override
    public EmbeddingTarget embeddingTarget() {
        return this.embedding.get();
    }

    @Override
    public Executor background() {
        return this.background;
    }
}
