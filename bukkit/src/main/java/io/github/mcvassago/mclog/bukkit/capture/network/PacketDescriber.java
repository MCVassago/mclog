package io.github.mcvassago.mclog.bukkit.capture.network;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

/**
 * Describes a packet in plain text: its readable fields, with chat components
 * flattened to their text. Reads the packet only, never changes it.
 */
public final class PacketDescriber {

    /**
     * The readable fields of each packet class.
     */
    private static final Map<Class<?>, List<Field>> FIELDS = new ConcurrentHashMap<>();

    /**
     * Not instantiable.
     */
    private PacketDescriber() {
    }

    /**
     * Reports whether a message is a Minecraft packet worth describing.
     *
     * @param message The message passing through the channel.
     * @return True for a non-null {@code net.minecraft} object.
     */
    static boolean isPacket(Object message) {
        return message != null && message.getClass().getName().startsWith("net.minecraft.");
    }

    /**
     * Describes a packet in plain text.
     *
     * @param packet   The packet.
     * @param redactor Hides sensitive command arguments.
     * @return The description.
     */
    static String describe(Object packet, UnaryOperator<String> redactor) {
        String text = fields(packet, redactor);
        return (text == null) ? redactor.apply(String.valueOf(packet)) : text;
    }

    private static String fields(Object packet, UnaryOperator<String> redactor) {
        List<String> parts = new ArrayList<>();
        for (Field field : FIELDS.computeIfAbsent(packet.getClass(), PacketDescriber::readable)) {
            try {
                String text = text(field.get(packet), redactor);
                if (text != null && !text.isBlank()) {
                    parts.add(field.getName() + "=" + text);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                // A field that cannot be read is left out.
            }
        }
        return parts.isEmpty() ? null : String.join(", ", parts);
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
        if (value instanceof Object[] array) {
            return text(Arrays.asList(array), redactor);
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
        // Such as the signed body of a chat packet. Records cannot hold themselves, so this ends.
        return (value instanceof Record && isPacket(value)) ? fields(value, redactor) : null;
    }
}
