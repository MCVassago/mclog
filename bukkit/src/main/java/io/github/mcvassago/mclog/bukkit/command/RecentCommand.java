package io.github.mcvassago.mclog.bukkit.command;

import io.github.mcvassago.mclog.bukkit.MCLogRuntime;
import io.github.mcvassago.mclog.bukkit.Permissions;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * {@code /mclog recent [count]}: the newest entries, read on MCLog's database
 * threads.
 */
@SuppressWarnings("deprecation")
final class RecentCommand implements SubCommand {

    /**
     * The most entries one read shows.
     */
    private static final int MAX_RESULTS = 20;

    /**
     * What every subcommand shares.
     */
    private final CommandContext context;

    /**
     * Builds the subcommand.
     *
     * @param context What every subcommand shares.
     */
    RecentCommand(CommandContext context) {
        this.context = context;
    }

    @Override
    public String name() {
        return "recent";
    }

    @Override
    public String permission() {
        return Permissions.SEARCH;
    }

    @Override
    public List<String> help(String label) {
        return List.of(ChatColor.YELLOW + "/" + label + " recent [count]" + ChatColor.GRAY
                + " - the newest entries");
    }

    @Override
    public void execute(CommandSender sender, String label, String[] args) {
        MCLogRuntime current = this.context.running(sender, Permissions.SEARCH);
        if (current == null) {
            return;
        }
        String count = (args.length > 0) ? args[0] : "";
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
                        lines.add(ChatColor.RED + "Could not read the log: " + CommandContext.message(error));
                    } else if (entries.isEmpty()) {
                        lines.add(ChatColor.GRAY + "The log is empty.");
                    } else {
                        entries.forEach(entry -> lines.add(CommandContext.line(entry)));
                    }
                    this.context.reply(sender, lines);
                });
    }
}
