package io.github.mcvassago.mclog.bukkit.command;

import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * One {@code /mclog} subcommand: its name, the node it checks, its help lines
 * and what it does.
 */
interface SubCommand {

    /**
     * Gets the name typed after {@code /mclog}.
     *
     * @return The lower-case name.
     */
    String name();

    /**
     * Gets the node the subcommand checks before it runs.
     *
     * @return The node.
     */
    String permission();

    /**
     * Gets the lines the help menu shows for this subcommand.
     *
     * @param label The label typed.
     * @return The lines; empty when the subcommand is not listed.
     */
    List<String> help(String label);

    /**
     * Runs the subcommand. It checks {@link #permission()} itself.
     *
     * @param sender The sender.
     * @param label  The label typed.
     * @param args   The arguments after the subcommand's name.
     */
    void execute(CommandSender sender, String label, String[] args);
}
