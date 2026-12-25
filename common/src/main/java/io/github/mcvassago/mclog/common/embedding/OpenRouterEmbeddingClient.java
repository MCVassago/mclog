package io.github.mcvassago.mclog.common.embedding;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcengine.mclibs.common.http.HttpCall;
import io.github.mcengine.mclibs.common.http.HttpResult;
import io.github.mcengine.mclibs.common.http.HttpTransport;
import io.github.mcvassago.mclog.api.LogException;
import io.github.mcvassago.mclog.api.embedding.IEmbeddingClient;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletionException;

/**
 * Embeddings from {@code POST {url}/embeddings} of OpenRouter, or of the
 * OpenRouter compatible service MCAgents is set to.
 *
 * <pre>
 * request:  {"model": "openai/text-embedding-3-small", "input": "..."}
 * response: {"data": [{"embedding": [0.1, ...]}], ...}
 * </pre>
 *
 * <p>The key is sent as a bearer token to that service only and never logged.</p>
 */
public final class OpenRouterEmbeddingClient implements IEmbeddingClient {

    /**
     * The longest error body quoted back.
     */
    private static final int MAX_ERROR = 300;

    /**
     * Sends the request.
     */
    private final HttpTransport http;

    /**
     * Builds the client.
     *
     * @param http Sends the request.
     */
    public OpenRouterEmbeddingClient(HttpTransport http) {
        this.http = http;
    }

    @Override
    public float[] embed(String url, String model, String token, String input) {
        if (token == null || token.isBlank()) {
            throw new LogException("No OpenRouter key is configured for embeddings: set agents.token here or in "
                    + "MCAgents' config.yml.");
        }
        if (url == null || url.isBlank()) {
            throw new LogException("MCAgents is not running, so the service for embeddings is not known.");
        }
        // The JDK's own message for a bad header quotes the key.
        if (!token.strip().chars().allMatch(c -> c > ' ' && c < 0x7f)) {
            throw new LogException("The API key for embeddings holds a character a key cannot have; copy it again.");
        }
        JsonObject request = new JsonObject();
        request.addProperty("model", model);
        request.addProperty("input", input);
        Map<String, String> headers = Map.of(
                "Authorization", "Bearer " + token.strip(),
                "Content-Type", "application/json",
                "HTTP-Referer", "https://github.com/MCVassago",
                "X-Title", "MCLog");

        HttpResult response = send(HttpCall.post(URI.create(url + "/embeddings"), headers, request.toString()));
        if (!response.isSuccess()) {
            String body = response.text();
            throw new LogException("OpenRouter answered " + response.status() + " for embeddings with " + model + ": "
                    + (body.length() > MAX_ERROR ? body.substring(0, MAX_ERROR) + "…" : body));
        }
        return parse(response.text(), model);
    }

    /**
     * Sends the request and waits for the answer; callers run off the game
     * thread.
     *
     * @param call The request.
     * @return The answer.
     * @throws LogException When no answer arrived.
     */
    private HttpResult send(HttpCall call) {
        try {
            return this.http.send(call).join();
        } catch (CompletionException e) {
            Throwable cause = (e.getCause() == null) ? e : e.getCause();
            throw new LogException("The embedding request failed: " + cause.getMessage(), cause);
        }
    }

    /**
     * Reads the first embedding out of an answer.
     *
     * @param body  The answer body.
     * @param model The model, for the error message.
     * @return The vector.
     * @throws LogException When the answer holds no embedding.
     */
    static float[] parse(String body, String model) {
        try {
            JsonObject root = JsonParser.parseString(body).getAsJsonObject();
            if (root.has("error")) {
                throw new LogException("OpenRouter refused embeddings with " + model + ": " + root.get("error"));
            }
            JsonArray data = root.getAsJsonArray("data");
            if (data == null || data.isEmpty()) {
                throw new LogException("OpenRouter returned no embedding for " + model + ".");
            }
            JsonArray values = data.get(0).getAsJsonObject().getAsJsonArray("embedding");
            if (values == null || values.isEmpty()) {
                throw new LogException("OpenRouter returned an empty embedding for " + model + ".");
            }
            float[] vector = new float[values.size()];
            int i = 0;
            for (JsonElement value : values) {
                vector[i++] = value.getAsFloat();
            }
            return vector;
        } catch (LogException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new LogException("OpenRouter's embedding answer could not be read: " + e.getMessage(), e);
        }
    }
}
