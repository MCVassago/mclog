package io.github.mcvassago.mclog.bukkit.tools;

import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.common.service.EmbeddingTarget;
import io.github.mcvassago.mclog.common.service.LogService;
import io.github.mcvassago.mclog.tools.LogToolPort;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * The port the registered tools hold: it forwards to whichever runtime is
 * running now, so a {@code /mclog reload} never leaves MCAgents holding tools
 * bound to a closed database.
 */
public final class CurrentPort implements LogToolPort {

    /**
     * The running runtime's port; null while MCLog is disabled.
     */
    private final Supplier<LogToolPort> current;

    /**
     * Builds the port.
     *
     * @param current The running runtime's port; may answer null.
     */
    public CurrentPort(Supplier<LogToolPort> current) {
        this.current = current;
    }

    /**
     * Gets the running port.
     *
     * @return The port.
     * @throws LogException When MCLog is not running.
     */
    private LogToolPort port() {
        LogToolPort port = this.current.get();
        if (port == null) {
            throw new LogException("MCLog is not running.");
        }
        return port;
    }

    @Override
    public Optional<LogPlayer> playerByName(String name) {
        return port().playerByName(name);
    }

    @Override
    public Optional<LogPlayer> playerByUuid(UUID uuid) {
        return port().playerByUuid(uuid);
    }

    @Override
    public boolean isOnline(UUID uuid) {
        return port().isOnline(uuid);
    }

    @Override
    public CompletableFuture<Boolean> isOperator(UUID uuid) {
        return port().isOperator(uuid);
    }

    @Override
    public CompletableFuture<Boolean> hasPermission(UUID uuid, String permission) {
        return port().hasPermission(uuid, permission);
    }

    @Override
    public LogService logs() {
        return port().logs();
    }

    @Override
    public EmbeddingTarget embeddingTarget() {
        return port().embeddingTarget();
    }

    @Override
    public Executor background() {
        return port().background();
    }
}
