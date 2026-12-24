package io.github.mcvassago.mclog.tools;

import io.github.mcvassago.mclog.api.model.LogPlayer;

import io.github.mcvassago.mclog.common.MCLogProvider;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * What the tools need from the running server, in plain data.
 *
 * <p>The Bukkit side implements this; the tools never see a platform or an
 * MCAgents type. An implementation must not touch a player entity off its
 * owning thread.</p>
 */
public interface LogToolPort {

    /**
     * Finds a player by exact name, online or known to the server.
     *
     * @param name The name, in any case.
     * @return The player, or empty when the server has never seen that name.
     */
    Optional<LogPlayer> playerByName(String name);

    /**
     * Finds a player by UUID, online or known to the server.
     *
     * @param uuid The UUID.
     * @return The player, or empty when the server has never seen that UUID.
     */
    Optional<LogPlayer> playerByUuid(UUID uuid);

    /**
     * Reports whether a player is online.
     *
     * @param uuid The player.
     * @return True when the player is online now.
     */
    boolean isOnline(UUID uuid);

    /**
     * Reports whether an online player is an operator.
     *
     * @param uuid The player.
     * @return A future completing with true when the player is an operator.
     */
    CompletableFuture<Boolean> isOperator(UUID uuid);

    /**
     * Reports whether an online player holds a permission node.
     *
     * @param uuid       The player.
     * @param permission The node.
     * @return A future completing with true when the player holds it.
     */
    CompletableFuture<Boolean> hasPermission(UUID uuid, String permission);

    /**
     * Gets the API of MCLog, through which the tools read and write the log.
     *
     * @return The provider.
     * @throws io.github.mcvassago.mclog.api.LogException When MCLog is not running.
     */
    MCLogProvider log();
}
