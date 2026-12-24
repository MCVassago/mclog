package io.github.mcvassago.mclog.bukkit.command;

import io.github.mcvassago.mclog.bukkit.MCLogRuntime;
import io.github.mcvassago.mclog.bukkit.Permissions;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Locale;

/**
 * {@code /mclog status}: the mode, backend, entry count, queue and writer
 * counts. The count is read on MCLog's database threads.
 */
@SuppressWarnings("deprecation")
final class StatusCommand implements SubCommand {

    /**
     * What every subcommand shares.
     */
    private final CommandContext context;

    /**
     * Builds the subcommand.
     *
     * @param context What every subcommand shares.
     */
    StatusCommand(CommandContext context) {
        this.context = context;
    }

    @Override
    public String name() {
        return "status";
    }

    @Override
    public String permission() {
        return Permissions.STATUS;
    }

    @Override
    public List<String> help(String label) {
        return List.of(ChatColor.YELLOW + "/" + label + " status" + ChatColor.GRAY + " - queue, mode and counts");
    }

    @Override
    public void execute(CommandSender sender, String label, String[] args) {
        MCLogRuntime current = this.context.running(sender, Permissions.STATUS);
        if (current == null) {
            return;
        }
        current.provider().count()
                .whenComplete((count, error) -> this.context.reply(sender, (error != null)
                        ? List.of(ChatColor.RED + "Could not read the log: " + CommandContext.message(error))
                        : List.of(
                        ChatColor.GOLD + "MCLog " + this.context.plugin().getDescription().getVersion()
                                + ChatColor.GRAY + " - mode " + current.config().mode().name().toLowerCase(Locale.ROOT)
                                + ", " + current.provider().backend(),
                        ChatColor.GRAY + "Entries: " + count + ", embedded with "
                                + current.provider().embeddingModel(),
                        ChatColor.GRAY + "Waiting: " + current.queue().waiting() + ", batches writing: "
                                + current.queue().writing() + ", dropped: " + current.queue().dropped(),
                        ChatColor.GRAY + "Agent batches: " + current.writer().agentBatches() + ", plain entries: "
                                + current.writer().plainEntries() + ", skipped: " + current.writer().skipped())));
    }
}
