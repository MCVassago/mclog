package io.github.mcvassago.mclog.bukkit.command;

import io.github.mcvassago.mclog.bukkit.Permissions;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * {@code /mclog help}: lists the subcommands the sender may use.
 */
@SuppressWarnings("deprecation")
final class HelpCommand implements SubCommand {

    /**
     * The subcommands the menu lists, in help order.
     */
    private final List<SubCommand> subcommands;

    /**
     * Builds the subcommand.
     *
     * @param subcommands The subcommands the menu lists, in help order.
     */
    HelpCommand(List<SubCommand> subcommands) {
        this.subcommands = subcommands;
    }

    @Override
    public String name() {
        return "help";
    }

    @Override
    public String permission() {
        return Permissions.HELP;
    }

    @Override
    public List<String> help(String label) {
        return List.of();
    }

    @Override
    public void execute(CommandSender sender, String label, String[] args) {
        if (!CommandContext.allowed(sender, Permissions.HELP)) {
            return;
        }
        sender.sendMessage(ChatColor.GOLD + "MCLog commands:");
        for (SubCommand sub : this.subcommands) {
            if (sender.hasPermission(sub.permission())) {
                sub.help(label).forEach(sender::sendMessage);
            }
        }
        if (sender.hasPermission(Permissions.VERSION)) {
            sender.sendMessage(ChatColor.YELLOW + "/" + label + " version check" + ChatColor.GRAY + " - check for a newer version");
        }
    }
}
