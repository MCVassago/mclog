package io.github.mcvassago.mclog.bukkit.command;

import io.github.mcvassago.mclog.bukkit.Permissions;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * {@code /mclog reload}: rereads {@code config.yml} and rebuilds the runtime.
 */
@SuppressWarnings("deprecation")
final class ReloadCommand implements SubCommand {

    private final CommandContext context;

    /**
     * Rereads {@code config.yml}; true when the new settings are in use.
     */
    private final Supplier<CompletableFuture<Boolean>> reload;

    /**
     * Builds the subcommand.
     *
     * @param context What every subcommand shares.
     * @param reload Rereads {@code config.yml}.
     */
    ReloadCommand(CommandContext context, Supplier<CompletableFuture<Boolean>> reload) {
        this.context = context;
        this.reload = reload;
    }

    @Override
    public String name() {
        return "reload";
    }

    @Override
    public String permission() {
        return Permissions.RELOAD;
    }

    @Override
    public List<String> help(String label) {
        return List.of(ChatColor.YELLOW + "/" + label + " reload" + ChatColor.GRAY + " - reread config.yml");
    }

    @Override
    public void execute(CommandSender sender, String label, String[] args) {
        if (!CommandContext.allowed(sender, Permissions.RELOAD)) {
            return;
        }
        this.reload.get().thenAccept(done -> this.context.reply(sender, List.of(done
                ? ChatColor.GREEN + "MCLog reloaded config.yml."
                : ChatColor.RED + "MCLog could not reload config.yml; see the console.")));
    }
}
