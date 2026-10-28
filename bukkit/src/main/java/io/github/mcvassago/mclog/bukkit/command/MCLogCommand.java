package io.github.mcvassago.mclog.bukkit.command;

import io.github.mcvassago.mclog.api.model.LogEntry;
import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.bukkit.MCLogRuntime;
import io.github.mcvassago.mclog.bukkit.Permissions;
import io.github.mcvassago.mclog.bukkit.platform.PlatformSupport;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * {@code /mclog <help|status|search|recent|reload>}.
 *
 * <p>Every subcommand checks its own node before it runs, and the help menu
 * and tab completion show only the subcommands the sender holds the node
 * for.</p>
 *
 * <p>Searches and reads run on MCLog's database threads; every reply goes
 * back through the sender's executor, so nothing blocks a server thread and
 * nothing touches a player off their own thread on Folia.</p>
 */
@SuppressWarnings("deprecation")
public final class MCLogCommand implements TabExecutor {

    /**
     * The subcommands, in help order, with the node each one checks.
     */
    private static final Map<String, String> SUBCOMMANDS = subcommands();

    /**
     * The most results a search or read shows.
     */
    private static final int MAX_RESULTS = 20;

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
     * Rereads {@code config.yml}; true when the new settings are in use.
     */
    private final BooleanSupplier reload;

    /**
     * Pairs each subcommand with its node, in help order.
     *
     * @return The subcommands.
     */
    private static Map<String, String> subcommands() {
        Map<String, String> subcommands = new LinkedHashMap<>();
        subcommands.put("help", Permissions.HELP);
        subcommands.put("status", Permissions.STATUS);
        subcommands.put("search", Permissions.SEARCH);
        subcommands.put("recent", Permissions.SEARCH);
        subcommands.put("reload", Permissions.RELOAD);
        return subcommands;
    }

    /**
     * Builds the command.
     *
     * @param plugin   The plugin.
     * @param platform The platform's scheduling.
     * @param runtime  The running runtime.
     * @param reload   Rereads {@code config.yml}.
     */
    public MCLogCommand(JavaPlugin plugin, PlatformSupport platform, Supplier<MCLogRuntime> runtime,
                        BooleanSupplier reload) {
        this.plugin = plugin;
        this.platform = platform;
        this.runtime = runtime;
        this.reload = reload;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                             @NotNull String[] args) {
        String sub = (args.length == 0) ? "help" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "status" -> status(sender);
            case "search" -> search(sender, Arrays.copyOfRange(args, 1, args.length));
            case "recent" -> recent(sender, (args.length > 1) ? args[1] : "");
            case "reload" -> reload(sender);
            default -> help(sender, label);
        }
        return true;
    }

    /**
     * Shows the subcommands the sender may use.
     *
     * @param sender The sender.
     * @param label  The label typed.
     */
    private void help(CommandSender sender, String label) {
        if (!allowed(sender, Permissions.HELP)) {
            return;
        }
        sender.sendMessage(ChatColor.GOLD + "MCLog commands:");
        if (sender.hasPermission(Permissions.STATUS)) {
            sender.sendMessage(ChatColor.YELLOW + "/" + label + " status" + ChatColor.GRAY
                    + " - queue, mode and counts");
        }
        if (sender.hasPermission(Permissions.SEARCH)) {
            sender.sendMessage(ChatColor.YELLOW + "/" + label + " search <query>" + ChatColor.GRAY
                    + " - search the log by meaning");
            sender.sendMessage(ChatColor.YELLOW + "/" + label + " recent [count]" + ChatColor.GRAY
                    + " - the newest entries");
        }
        if (sender.hasPermission(Permissions.RELOAD)) {
            sender.sendMessage(ChatColor.YELLOW + "/" + label + " reload" + ChatColor.GRAY + " - reread config.yml");
        }
    }

    /**
     * Shows the runtime's state.
     *
     * @param sender The sender.
     */
    private void status(CommandSender sender) {
        MCLogRuntime current = running(sender, Permissions.STATUS);
        if (current == null) {
            return;
        }
        CompletableFuture.supplyAsync(() -> current.store().count(), current.port().background())
                .whenComplete((count, error) -> reply(sender, (error != null)
                        ? List.of(ChatColor.RED + "Could not read the log: " + message(error))
                        : List.of(
                        ChatColor.GOLD + "MCLog " + this.plugin.getDescription().getVersion() + ChatColor.GRAY
                                + " - mode " + current.config().mode().name().toLowerCase(Locale.ROOT)
                                + ", " + current.store().backend(),
                        ChatColor.GRAY + "Entries: " + count + ", embedded with "
                                + current.port().embeddingTarget().model(),
                        ChatColor.GRAY + "Waiting: " + current.queue().waiting() + ", batches writing: "
                                + current.queue().writing() + ", dropped: " + current.queue().dropped(),
                        ChatColor.GRAY + "Agent batches: " + current.writer().agentBatches() + ", plain entries: "
                                + current.writer().plainEntries() + ", skipped: " + current.writer().skipped())));
    }

    /**
     * Searches the log by meaning.
     *
     * @param sender The sender.
     * @param words  The query words.
     */
    private void search(CommandSender sender, String[] words) {
        MCLogRuntime current = running(sender, Permissions.SEARCH);
        if (current == null) {
            return;
        }
        String query = String.join(" ", words).strip();
        if (query.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "Usage: /mclog search <query>");
            return;
        }
        sender.sendMessage(ChatColor.GRAY + "Searching the log...");
        CompletableFuture.supplyAsync(() -> current.port().logs().search(query, current.port().embeddingTarget(),
                        10), current.port().background())
                .whenComplete((matches, error) -> {
                    List<String> lines = new ArrayList<>();
                    if (error != null) {
                        lines.add(ChatColor.RED + "Search failed: " + message(error));
                    } else if (matches.isEmpty()) {
                        lines.add(ChatColor.GRAY + "No log entries match.");
                    } else {
                        for (LogMatch match : matches) {
                            lines.add(line(match.entry()) + ChatColor.DARK_GRAY
                                    + String.format(Locale.ROOT, " (%.2f)", match.similarity()));
                        }
                    }
                    reply(sender, lines);
                });
    }

    /**
     * Shows the newest entries.
     *
     * @param sender The sender.
     * @param count  The number asked for; blank for ten.
     */
    private void recent(CommandSender sender, String count) {
        MCLogRuntime current = running(sender, Permissions.SEARCH);
        if (current == null) {
            return;
        }
        int limit;
        try {
            limit = count.isBlank() ? 10 : Math.max(1, Math.min(Integer.parseInt(count.strip()), MAX_RESULTS));
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Usage: /mclog recent [count]");
            return;
        }
        CompletableFuture.supplyAsync(() -> current.store().recent(limit), current.port().background())
                .whenComplete((entries, error) -> {
                    List<String> lines = new ArrayList<>();
                    if (error != null) {
                        lines.add(ChatColor.RED + "Could not read the log: " + message(error));
                    } else if (entries.isEmpty()) {
                        lines.add(ChatColor.GRAY + "The log is empty.");
                    } else {
                        entries.forEach(entry -> lines.add(line(entry)));
                    }
                    reply(sender, lines);
                });
    }

    /**
     * Rereads {@code config.yml}.
     *
     * @param sender The sender.
     */
    private void reload(CommandSender sender) {
        if (!allowed(sender, Permissions.RELOAD)) {
            return;
        }
        sender.sendMessage(this.reload.getAsBoolean()
                ? ChatColor.GREEN + "MCLog reloaded config.yml."
                : ChatColor.RED + "MCLog could not reload config.yml; see the console.");
    }

    /**
     * Checks a node and finds the runtime.
     *
     * @param sender     The sender.
     * @param permission The node.
     * @return The runtime, or null after telling the sender why not.
     */
    private MCLogRuntime running(CommandSender sender, String permission) {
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
     * Checks a node, telling the sender when it is missing.
     *
     * @param sender     The sender.
     * @param permission The node.
     * @return True when the sender holds it.
     */
    private static boolean allowed(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) {
            return true;
        }
        sender.sendMessage(ChatColor.RED + "You need the " + permission + " permission.");
        return false;
    }

    /**
     * Sends lines where the sender may be touched.
     *
     * @param sender The sender.
     * @param lines  The lines.
     */
    private void reply(CommandSender sender, List<String> lines) {
        this.platform.createSenderExecutor(this.plugin, sender).execute(() -> lines.forEach(sender::sendMessage));
    }

    /**
     * Formats one entry for chat.
     *
     * @param entry The entry.
     * @return The line.
     */
    private static String line(LogEntry entry) {
        return ChatColor.YELLOW + "#" + entry.id() + ChatColor.DARK_GRAY + " " + entry.createdAt() + " "
                + ChatColor.WHITE + entry.contents();
    }

    /**
     * Reads a failure's message.
     *
     * @param error The failure.
     * @return The message.
     */
    private static String message(Throwable error) {
        Throwable cause = (error.getCause() != null) ? error.getCause() : error;
        return (cause.getMessage() == null) ? cause.getClass().getSimpleName() : cause.getMessage();
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias,
                                      @NotNull String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        // Only the subcommands the sender holds the node for are offered.
        return SUBCOMMANDS.entrySet().stream()
                .filter(sub -> sub.getKey().startsWith(prefix) && sender.hasPermission(sub.getValue()))
                .map(Map.Entry::getKey)
                .toList();
    }
}
