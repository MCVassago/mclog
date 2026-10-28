package io.github.mcvassago.mclog.common.central;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcvassago.mclog.api.model.LogEntry;

import java.time.Instant;
import java.util.Locale;

/**
 * Maps between MCLog's models and the central server's snake_case JSON.
 */
final class CentralJson {

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private CentralJson() {
    }

    /**
     * Lower-cases a model name, as every store keys embeddings by it.
     *
     * @param modelName The model name.
     * @return The key.
     */
    static String normalize(String modelName) {
        return modelName == null ? "" : modelName.strip().toLowerCase(Locale.ROOT);
    }

    /**
     * Writes a vector as a JSON array.
     *
     * @param values The vector.
     * @return The array.
     */
    static JsonArray vector(float[] values) {
        JsonArray array = new JsonArray(values.length);
        for (float value : values) {
            array.add(value);
        }
        return array;
    }

    /**
     * Maps one entry from the server's snake_case shape.
     *
     * @param row The entry.
     * @return The entry.
     */
    static LogEntry entry(JsonObject row) {
        Instant createdAt;
        try {
            createdAt = Instant.parse(row.get("created_at").getAsString());
        } catch (RuntimeException e) {
            createdAt = Instant.EPOCH;
        }
        return new LogEntry(row.get("id").getAsLong(), row.get("contents").getAsString(), createdAt);
    }

    /**
     * Parses a body as a JSON object.
     *
     * @param body The body.
     * @return The object.
     */
    static JsonObject object(String body) {
        return JsonParser.parseString(body).getAsJsonObject();
    }
}
