package io.github.mcvassago.mclog.tools;

import io.github.mcengine.mclibs.common.agent.ToolArguments;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Reads the arguments an AI passed, tolerating the shapes models send.
 */
final class LogArguments {

    /**
     * Prevents instantiation: this class is a holder of static readers.
     */
    private LogArguments() {
    }

    /**
     * Reads a required text argument.
     *
     * @param arguments The arguments.
     * @param name      The argument name.
     * @return The stripped text.
     * @throws IllegalArgumentException When it is missing or blank.
     */
    static String required(Map<String, Object> arguments, String name) {
        String value = ToolArguments.text(arguments, name);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("The '" + name + "' argument is required.");
        }
        return value;
    }

    /**
     * Reads a list of whole numbers, accepting a JSON array, a single number,
     * or a comma-separated string.
     *
     * @param arguments The arguments.
     * @param name      The argument name.
     * @return The numbers, in order; empty when absent.
     * @throws IllegalArgumentException When an element is not a whole number.
     */
    static List<Long> ids(Map<String, Object> arguments, String name) {
        Object value = arguments.get(name);
        List<Object> items = new ArrayList<>();
        if (value instanceof Collection<?> collection) {
            items.addAll(collection);
        } else if (value instanceof Number number) {
            items.add(number);
        } else if (value != null) {
            for (String part : value.toString().replace("[", "").replace("]", "").split(",")) {
                if (!part.isBlank()) {
                    items.add(part.strip());
                }
            }
        }
        List<Long> ids = new ArrayList<>(items.size());
        for (Object item : items) {
            try {
                ids.add((item instanceof Number number) ? number.longValue() : (long) Double.parseDouble(item.toString()));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("The '" + name + "' argument must list capture numbers; got '"
                        + item + "'.");
            }
        }
        return ids;
    }
}
