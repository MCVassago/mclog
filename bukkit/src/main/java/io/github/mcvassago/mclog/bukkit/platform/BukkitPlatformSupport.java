package io.github.mcvassago.mclog.bukkit.platform;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.Executor;

/**
 * SpigotMC and PaperMC platform support: the Bukkit scheduler, with one main thread.
 */
public class BukkitPlatformSupport implements PlatformSupport {

    /**
     * {@inheritDoc}
     *
     * <p>Runs work on the asynchronous Bukkit scheduler.</p>
     */
    @Override
    public Executor createAsyncExecutor(JavaPlugin plugin) {
        return command -> Bukkit.getScheduler().runTaskAsynchronously(plugin, command);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Runs work on the main thread, where every sender may be touched.</p>
     */
    @Override
    public Executor createSenderExecutor(JavaPlugin plugin, CommandSender sender) {
        return command -> {
            if (Bukkit.isPrimaryThread()) {
                command.run();
            } else {
                Bukkit.getScheduler().runTask(plugin, command);
            }
        };
    }
}
