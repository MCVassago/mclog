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
 * Embeddings from OpenRouter's {@code POST /api/v1/embeddings}, the endpoint
 * MCAgents' platform already routes every other modality through.
 *
 * <pre>
 * request:  {"model": "openai/text-embedding-3-small", "input": "..."}
 * response: {"data": [{"embedding": [0.1, ...]}], ...}
 * </pre>
 *
 * <p>The key is sent as a bearer token to OpenRouter only and never logged.</p>
 */
public final class OpenRouterEmbeddingClient implements IEmbeddingClient {

    /**
     * OpenRouter's API base.
     */
    public static final String DEFAULT_BASE_URL = "https://openrouter.ai/api/v1";

    /**
     * The longest error body quoted back.
     */
    private static final int MAX_ERROR = 300;

    /**
     * Sends the request.
     */
    private final HttpTransport http;

    /**
     * The API base, without a trailing slash.
     */
    private final String baseUrl;

    /**
     * Builds the client.
     *
     * @param http    Sends the request.
     * @param baseUrl The API base; blank for OpenRouter's.
     */
    public OpenRouterEmbeddingClient(HttpTransport http, String baseUrl) {
        this.http = http;
        String base = (baseUrl == null || baseUrl.isBlank()) ? DEFAULT_BASE_URL : baseUrl.strip();
        this.baseUrl = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    @Override
    public float[] embed(String model, String token, String input) {
        if (token == null || token.isBlank()) {
            throw new LogException("No OpenRouter key is configured for embeddings: set agents.token here or in "
                    + "MCAgents' config.yml.");
        }
        JsonObject request = new JsonObject();
        request.addProperty("model", model);
        request.addProperty("input", input);
        Map<String, String> headers = Map.of(
                "Authorization", "Bearer " + token.strip(),
                "Content-Type", "application/json",
                "HTTP-Referer", "https://github.com/MCVassago",
                "X-Title", "MCLog");

        HttpResult response = send(HttpCall.post(URI.create(this.baseUrl + "/embeddings"), headers, request.toString()));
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
