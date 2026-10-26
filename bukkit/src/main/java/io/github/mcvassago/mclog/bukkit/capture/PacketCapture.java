package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import java.util.logging.Logger;

/**
 * Captures packets in both directions by adding a handler to each player's
 * Netty channel.
 *
 * <p>Incoming packets are what a player sent; outgoing packets are what the
 * server and every plugin sent them, including messages that never pass
 * through a Bukkit event. The channel is found by walking the player's server
 * handle for a field holding a Netty {@link Channel}, by type rather than by
 * name, so it works with Spigot's and Mojang's mappings alike. When it cannot
 * be found the player is simply not packet-captured.</p>
 *
 * <p>The handler runs on Netty's threads: it only reads the packet, never
 * changes or holds it, and always passes it on.</p>
 */
public final class PacketCapture {

    /**
     * The handler's name in the pipeline.
     */
    public static final String HANDLER = "mclog_capture";

    /**
     * The handler Minecraft reads packets in, which MCLog's sits before.
     */
    private static final String PACKET_HANDLER = "packet_handler";

    /**
     * How deep the walk for the channel goes.
     */
    private static final int MAX_DEPTH = 4;

    /**
     * The readable fields of each packet class.
     */
    private static final Map<Class<?>, List<Field>> FIELDS = new ConcurrentHashMap<>();

    /**
     * Where captures go.
     */
    private final CaptureQueue queue;

    /**
     * Which incoming packets are captured.
     */
    private final LogConfig.PacketFilter incoming;

    /**
     * Which outgoing packets are captured.
     */
    private final LogConfig.PacketFilter outgoing;

    /**
     * Hides sensitive command arguments.
     */
    private final UnaryOperator<String> redactor;

    /**
     * The plugin logger.
     */
    private final Logger logger;

    /**
     * The channel of each injected player.
     */
    private final Map<UUID, Channel> channels = new ConcurrentHashMap<>();

    /**
     * True once a failed lookup was logged.
     */
    private volatile boolean warned;

    /**
     * Builds the capture.
     *
     * @param queue    Where captures go.
     * @param incoming Which incoming packets are captured.
     * @param outgoing Which outgoing packets are captured.
     * @param redactor Hides sensitive command arguments.
     * @param logger   The plugin logger.
     */
    public PacketCapture(CaptureQueue queue, LogConfig.PacketFilter incoming, LogConfig.PacketFilter outgoing,
                         UnaryOperator<String> redactor, Logger logger) {
        this.queue = queue;
        this.incoming = incoming;
        this.outgoing = outgoing;
        this.redactor = redactor;
        this.logger = logger;
    }

    /**
     * Adds the handler to a player's channel. Call it where the player may be
     * touched: the join event, or the player's own thread.
     *
     * @param player The player.
     */
    public void inject(Player player) {
        LogPlayer who = new LogPlayer(player.getUniqueId(), player.getName());
        Optional<Channel> found = channelOf(player);
        if (found.isEmpty()) {
            if (!this.warned) {
                this.warned = true;
                this.logger.warning("MCLog could not find the network channel of " + player.getName()
                        + "; packets are not captured on this server build.");
            }
            return;
        }
        Channel channel = found.get();
        this.channels.put(who.uuid(), channel);
        channel.eventLoop().execute(() -> {
            try {
                if (channel.pipeline().get(HANDLER) == null && channel.isOpen()) {
                    if (channel.pipeline().get(PACKET_HANDLER) != null) {
                        channel.pipeline().addBefore(PACKET_HANDLER, HANDLER, new Handler(who));
                    } else {
                        channel.pipeline().addLast(HANDLER, new Handler(who));
                    }
                }
            } catch (RuntimeException e) {
                this.logger.fine("MCLog could not add its packet handler for " + who.name() + ": " + e);
            }
        });
    }

    /**
     * Removes the handler from a player's channel.
     *
     * @param uuid The player.
     */
    public void eject(UUID uuid) {
        Channel channel = this.channels.remove(uuid);
        if (channel != null) {
            remove(channel);
        }
    }

    /**
     * Removes the handler from every channel.
     */
    public void close() {
        for (UUID uuid : List.copyOf(this.channels.keySet())) {
            eject(uuid);
        }
    }

    /**
     * Removes the handler from one channel, on its event loop.
     *
     * @param channel The channel.
     */
    private static void remove(Channel channel) {
        try {
            channel.eventLoop().execute(() -> {
                try {
                    if (channel.pipeline().get(HANDLER) != null) {
                        channel.pipeline().remove(HANDLER);
                    }
                } catch (RuntimeException e) {
                    // The channel closed first; nothing is left to remove.
                }
            });
        } catch (RuntimeException e) {
            // The event loop has shut down with the server.
        }
    }

    /**
     * Finds a player's Netty channel by walking their server handle.
     *
     * @param player The player.
     * @return The channel, or empty when none was found.
     */
    static Optional<Channel> channelOf(Player player) {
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

    /**
     * Describes a packet in plain text: its readable fields, with chat
     * components flattened to their text.
     *
     * @param packet   The packet.
     * @param redactor Hides sensitive command arguments.
     * @return The description.
     */
    static String describe(Object packet, UnaryOperator<String> redactor) {
        List<String> parts = new ArrayList<>();
        for (Field field : FIELDS.computeIfAbsent(packet.getClass(), PacketCapture::readable)) {
            try {
                String text = text(field.get(packet), redactor);
                if (text != null && !text.isBlank()) {
                    parts.add(field.getName() + "=" + text);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                // A field that cannot be read is left out.
            }
        }
        return parts.isEmpty() ? redactor.apply(String.valueOf(packet)) : String.join(", ", parts);
    }

    /**
     * Lists a packet class's instance fields, made readable.
     *
     * @param type The packet class.
     * @return The fields.
     */
    private static List<Field> readable(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            try {
                field.setAccessible(true);
                fields.add(field);
            } catch (RuntimeException e) {
                // Inaccessible: left out.
            }
        }
        return List.copyOf(fields);
    }

    /**
     * Turns a field value into text, or null when it carries nothing worth
     * logging.
     *
     * @param value    The value.
     * @param redactor Hides sensitive command arguments.
     * @return The text, or null.
     */
    private static String text(Object value, UnaryOperator<String> redactor) {
        if (value == null) {
            return null;
        }
        if (value instanceof Optional<?> optional) {
            return optional.map(inner -> text(inner, redactor)).orElse(null);
        }
        if (value instanceof String string) {
            return redactor.apply(string);
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof Enum<?> || value instanceof UUID) {
            return value.toString();
        }
        if (value instanceof Collection<?> collection) {
            List<String> items = new ArrayList<>();
            for (Object item : collection) {
                String text = text(item, redactor);
                if (text != null) {
                    items.add(text);
                }
            }
            return items.isEmpty() ? null : "[" + String.join("; ", items) + "]";
        }
        try {
            // Minecraft's chat Component: getString() is its plain text.
            Method getString = value.getClass().getMethod("getString");
            if (getString.getReturnType() == String.class) {
                return redactor.apply((String) getString.invoke(value));
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // Not a component.
        }
        return null;
    }

    /**
     * The handler added to one player's channel.
     */
    private final class Handler extends ChannelDuplexHandler {

        /**
         * The player whose channel this is.
         */
        private final LogPlayer player;

        /**
         * Builds the handler.
         *
         * @param player The player.
         */
        Handler(LogPlayer player) {
            this.player = player;
        }

        @Override
        public void channelRead(ChannelHandlerContext context, Object message) throws Exception {
            capture("packet-in", PacketCapture.this.incoming, message);
            super.channelRead(context, message);
        }

        @Override
        public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) throws Exception {
            capture("packet-out", PacketCapture.this.outgoing, message);
            super.write(context, message, promise);
        }

        /**
         * Queues a packet when the filter selects it. Never throws.
         *
         * @param source  {@code packet-in} or {@code packet-out}.
         * @param filter  The direction's filter.
         * @param message The packet.
         */
        private void capture(String source, LogConfig.PacketFilter filter, Object message) {
            try {
                if (message == null || !message.getClass().getName().startsWith("net.minecraft.")) {
                    return;
                }
                String name = message.getClass().getSimpleName();
                if (!filter.matches(name)) {
                    return;
                }
                // Only what a player typed as a command can hold a password;
                // redacting other text would hide messages such as "Login successful".
                boolean command = "packet-in".equals(source) && name.toLowerCase(Locale.ROOT).contains("command");
                PacketCapture.this.queue.offer(source, name, describe(message,
                        command ? PacketCapture.this.redactor : UnaryOperator.identity()), List.of(this.player));
            } catch (RuntimeException | LinkageError e) {
                // Capture is best effort; the packet always goes through.
            }
        }
    }
}
