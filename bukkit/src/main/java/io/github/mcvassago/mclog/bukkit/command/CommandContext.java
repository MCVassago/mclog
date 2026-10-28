package io.github.mcvassago.mclog.bukkit.command;

import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.bukkit.MCLogRuntime;
import io.github.mcvassago.mclog.bukkit.platform.PlatformSupport;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.function.Supplier;

/**
 * What every subcommand shares: the permission check, the running runtime,
 * and replying on the sender's own thread.
 */
@SuppressWarnings("deprecation")
final class CommandContext {

    /**
     * The plugin.
     */
    private final JavaPlugin plugin;

    /**
     * The platform's scheduling.
     */
    private final PlatformSupport platform;

    /**
     * The running runtime; null while MCLog is disabled.
     */
    private final Supplier<MCLogRuntime> runtime;

    /**
     * Builds the context.
     *
     * @param plugin   The plugin.
     * @param platform The platform's scheduling.
     * @param runtime  The running runtime.
     */
    CommandContext(JavaPlugin plugin, PlatformSupport platform, Supplier<MCLogRuntime> runtime) {
        this.plugin = plugin;
        this.platform = platform;
        this.runtime = runtime;
    }

    /**
     * Gets the plugin.
     *
     * @return The plugin.
     */
    JavaPlugin plugin() {
        return this.plugin;
    }

    /**
     * Checks a node and finds the runtime.
     *
     * @param sender     The sender.
     * @param permission The node.
     * @return The runtime, or null after telling the sender why not.
     */
    MCLogRuntime running(CommandSender sender, String permission) {
        if (!allowed(sender, permission)) {
            return null;
        }
        MCLogRuntime current = this.runtime.get();
        if (current == null) {
            sender.sendMessage(ChatColor.RED + "MCLog is not running; see the console.");
        }
        return current;
    }

    /**
     * Sends lines where the sender may be touched.
     *
     * @param sender The sender.
     * @param lines  The lines.
     */
    void reply(CommandSender sender, List<String> lines) {
        this.platform.createSenderExecutor(this.plugin, sender).execute(() -> lines.forEach(sender::sendMessage));
    }

    /**
     * Checks a node, telling the sender when it is missing.
     *
     * @param sender     The sender.
     * @param permission The node.
     * @return True when the sender holds it.
     */
    static boolean allowed(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        sender.sendMessage(ChatColor.RED + "You need the " + permission + " permission.");
        return false;
    }

    /**
     * Formats one entry for chat.
     *
     * @param entry The entry.
     * @return The line.
     */
    static String line(LogEntry entry) {
        return ChatColor.YELLOW + "#" + entry.id() + ChatColor.DARK_GRAY + " " + entry.createdAt() + " "
                + ChatColor.WHITE + entry.contents();
    }

    /**
     * Reads a failure's message.
     *
     * @param error The failure.
     * @return The message.
     */
    static String message(Throwable error) {
        Throwable cause = (error.getCause() != null) ? error.getCause() : error;
        return (cause.getMessage() == null) ? cause.getClass().getSimpleName() : cause.getMessage();
    }
}
