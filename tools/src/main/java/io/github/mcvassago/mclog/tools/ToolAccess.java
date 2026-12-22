package io.github.mcvassago.mclog.tools;

import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;

/**
 * The checks every tool runs first, and the guard that turns any failure into
 * an answer the AI can read.
 *
 * <p>The permission workflow is the one MCAgents' TOOL_CREATOR.md prescribes:
 * check whether the player is an operator; if not, check whether the player
 * has the permission; if not, deny. The server caller — the console and
 * MCLog's own background agent — is always allowed.</p>
 */
final class ToolAccess {

    /**
     * Prevents instantiation: this class is a holder of static checks.
     */
    private ToolAccess() {
    }

    /**
     * Runs a tool body for the server or any online player.
     *
     * @param port   The server side.
     * @param caller Who the call runs for.
     * @param body   The tool body.
     * @return A future completing with the body's answer, the refusal, or the error.
     */
    static CompletableFuture<String> anyone(LogToolPort port, ToolCaller caller, Supplier<CompletableFuture<String>> body) {
        if (caller == null || !(caller.isServer() || caller.playerUuid().filter(port::isOnline).isPresent())) {
            return CompletableFuture.completedFuture("Error: This tool is for the server console or an online player.");
        }
        return guard(body);
    }

    /**
     * Runs a tool body for the server, an operator, or a player with a node.
     *
     * @param port       The server side.
     * @param caller     Who the call runs for.
     * @param permission The node a non-operator player needs.
     * @param body       The tool body.
     * @return A future completing with the body's answer, the refusal, or the error.
     */
    static CompletableFuture<String> operatorOr(LogToolPort port, ToolCaller caller, String permission,
                                                Supplier<CompletableFuture<String>> body) {
        if (caller != null && caller.isServer()) {
            return guard(body);
        }
        UUID uuid = (caller == null) ? null : caller.playerUuid().orElse(null);
        if (uuid == null || !port.isOnline(uuid)) {
            return CompletableFuture.completedFuture(denied(permission));
        }
        CompletableFuture<Boolean> allowed;
        try {
            // Check if player is op; if not, check if player has the
            // permission; if not, deny.
            allowed = port.isOperator(uuid).thenCompose(op -> Boolean.TRUE.equals(op)
                    ? CompletableFuture.completedFuture(true)
                    : port.hasPermission(uuid, permission));
        } catch (RuntimeException e) {
            allowed = CompletableFuture.failedFuture(e);
        }
        return allowed.thenCompose(ok -> Boolean.TRUE.equals(ok)
                ? guard(body)
                : CompletableFuture.completedFuture(denied(permission)))
                .exceptionally(e -> "Error: " + message(e));
    }

    /**
     * Runs a tool body for the server caller only.
     *
     * @param caller Who the call runs for.
     * @param body   The tool body.
     * @return A future completing with the body's answer, the refusal, or the error.
     */
    static CompletableFuture<String> serverOnly(ToolCaller caller, Supplier<CompletableFuture<String>> body) {
        if (caller == null || !caller.isServer()) {
            return CompletableFuture.completedFuture("Error: Only MCLog's own background agent may write log entries.");
        }
        return guard(body);
    }

    /**
     * Runs a body, turning a throw or a failed future into {@code Error: ...}.
     *
     * @param body The body.
     * @return A future that never fails.
     */
    static CompletableFuture<String> guard(Supplier<CompletableFuture<String>> body) {
        try {
            CompletableFuture<String> answer = body.get();
            return (answer == null)
                    ? CompletableFuture.completedFuture("Error: The tool returned no result.")
                    : answer.exceptionally(e -> "Error: " + message(e));
        } catch (RuntimeException e) {
            return CompletableFuture.completedFuture("Error: " + message(e));
        }
    }

    /**
     * Builds the refusal for a node.
     *
     * @param permission The node.
     * @return The refusal text.
     */
    static String denied(String permission) {
        return "Error: This tool needs an operator or the " + permission + " permission, held by the server console "
                + "or an online player.";
    }

    /**
     * Reads the most useful message out of a failure.
     *
     * @param error The failure, possibly wrapped by a future.
     * @return The message, or the failure's type when it has none.
     */
    static String message(Throwable error) {
        Throwable cause = error;
        while (cause instanceof CompletionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        String text = cause.getMessage();
        return (text == null || text.isBlank()) ? cause.getClass().getSimpleName() : text;
    }
}
