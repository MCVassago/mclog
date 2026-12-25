package io.github.mcvassago.mclog.bukkit.command;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvassago.mclog.bukkit.MCLogRuntime;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * {@code /mclog <help|status|search|recent|reload>}: routes each subcommand
 * to its handler.
 *
 * <p>Every subcommand checks its own node before it runs, and the help menu
 * and tab completion show only the subcommands the sender holds the node
 * for.</p>
 *
 * <p>Searches and reads run on MCLog's database threads; every reply goes
 * back through the sender's executor, so nothing blocks a server thread and
 * nothing touches a player off their own thread on Folia.</p>
 */
public final class MCLogCommand implements TabExecutor {

    /**
     * The help menu, which also answers an unknown subcommand.
     */
    private final SubCommand help;

    /**
     * Every subcommand, in help order.
     */
    private final List<SubCommand> subcommands;

    /**
     * Builds the command.
     *
     * @param plugin   The plugin.
     * @param scheduler The server's scheduling.
     * @param runtime  The running runtime.
     * @param reload   Rereads {@code config.yml}.
     */
    public MCLogCommand(JavaPlugin plugin, PlatformScheduler scheduler, Supplier<MCLogRuntime> runtime,
                        Supplier<CompletableFuture<Boolean>> reload) {
        CommandContext context = new CommandContext(plugin, scheduler, runtime);
        List<SubCommand> listed = List.of(new StatusCommand(context), new SearchCommand(context),
                new RecentCommand(context), new ReloadCommand(context, reload));
        this.help = new HelpCommand(listed);
        this.subcommands = Stream.concat(Stream.of(this.help), listed.stream()).toList();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                             @NotNull String[] args) {
        String name = (args.length == 0) ? this.help.name() : args[0].toLowerCase(Locale.ROOT);
        String[] rest = (args.length == 0) ? args : Arrays.copyOfRange(args, 1, args.length);
        SubCommand sub = this.subcommands.stream()
                .filter(candidate -> candidate.name().equals(name))
                .findFirst()
                .orElse(this.help);
        sub.execute(sender, label, rest);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias,
                                      @NotNull String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        // Only the subcommands the sender holds the node for are offered.
        return this.subcommands.stream()
                .filter(sub -> sub.name().startsWith(prefix) && sender.hasPermission(sub.permission()))
                .map(SubCommand::name)
                .toList();
    }
}
