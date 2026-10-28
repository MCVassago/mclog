package io.github.mcvassago.mclog.bukkit.command;

import io.github.mcvassago.mclog.api.model.LogMatch;
import io.github.mcvassago.mclog.bukkit.MCLogRuntime;
import io.github.mcvassago.mclog.bukkit.Permissions;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * {@code /mclog search <query>}: the ten entries closest in meaning to the
 * query, searched on MCLog's database threads.
 */
@SuppressWarnings("deprecation")
final class SearchCommand implements SubCommand {

    /**
     * What every subcommand shares.
     */
    private final CommandContext context;

    /**
     * Builds the subcommand.
     *
     * @param context What every subcommand shares.
     */
    SearchCommand(CommandContext context) {
        this.context = context;
    }

    @Override
    public String name() {
        return "search";
    }

    @Override
    public String permission() {
        return Permissions.SEARCH;
    }

    @Override
    public List<String> help(String label) {
        return List.of(ChatColor.YELLOW + "/" + label + " search <query>" + ChatColor.GRAY
                + " - search the log by meaning");
    }

    @Override
    public void execute(CommandSender sender, String label, String[] args) {
        MCLogRuntime current = this.context.running(sender, Permissions.SEARCH);
        if (current == null) {
            return;
        }
        String query = String.join(" ", args).strip();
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
                        lines.add(ChatColor.RED + "Search failed: " + CommandContext.message(error));
                    } else if (matches.isEmpty()) {
                        lines.add(ChatColor.GRAY + "No log entries match.");
                    } else {
                        for (LogMatch match : matches) {
                            lines.add(CommandContext.line(match.entry()) + ChatColor.DARK_GRAY
                                    + String.format(Locale.ROOT, " (%.2f)", match.similarity()));
                        }
                    }
                    this.context.reply(sender, lines);
                });
    }
}
