package io.github.mcvassago.mclog.bukkit.capture.network;

import io.netty.channel.Channel;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Optional;
import java.util.Set;

/**
 * Finds a player's Netty {@link Channel} by reflection.
 *
 * <p>The player's server handle is walked for a field holding a channel, by
 * type rather than by name, so it works with Spigot's and Mojang's mappings
 * alike.</p>
 */
public final class ChannelFinder {

    /**
     * How deep the walk for the channel goes.
     */
    private static final int MAX_DEPTH = 4;

    /**
     * Not instantiable.
     */
    private ChannelFinder() {
    }

    /**
     * Finds a player's Netty channel by walking their server handle.
     *
     * @param player The player.
     * @return The channel, or empty when none was found.
     */
    public static Optional<Channel> channelOf(Player player) {
        Object handle;
        try {
            Method getHandle = player.getClass().getMethod("getHandle");
            handle = getHandle.invoke(player);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return Optional.empty();
        }
        return findChannel(handle);
    }

    /**
     * Walks an object's fields, breadth first, for a Netty channel. Only
     * Minecraft and Netty-holding objects are entered.
     *
     * @param root The object to start at.
     * @return The first channel found.
     */
    static Optional<Channel> findChannel(Object root) {
        Deque<Object[]> todo = new ArrayDeque<>();
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        todo.add(new Object[]{root, 0});
        while (!todo.isEmpty()) {
            Object[] next = todo.poll();
            Object current = next[0];
            int depth = (int) next[1];
            if (current == null || !seen.add(current)) {
                continue;
            }
            for (Class<?> type = current.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) {
                        continue;
                    }
                    Object value;
                    try {
                        field.setAccessible(true);
                        value = field.get(current);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        continue;
                    }
                    if (value instanceof Channel channel) {
                        return Optional.of(channel);
                    }
                    if (value != null && depth + 1 < MAX_DEPTH && enterable(value.getClass())) {
                        todo.add(new Object[]{value, depth + 1});
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Reports whether the walk should enter an object: a Minecraft or
     * CraftBukkit class that could lead to the connection.
     *
     * @param type The object's class.
     * @return True for Minecraft and CraftBukkit classes.
     */
    private static boolean enterable(Class<?> type) {
        String name = type.getName();
        return name.startsWith("net.minecraft.") || name.startsWith("org.bukkit.craftbukkit.");
    }
}
