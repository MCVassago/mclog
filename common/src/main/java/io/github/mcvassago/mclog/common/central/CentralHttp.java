package io.github.mcvassago.mclog.common.central;

import com.google.gson.JsonObject;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ExecutionException;

/**
 * Asks the central server's {@code /api/mclog} and waits for the answer.
 */
final class CentralHttp implements AutoCloseable {

    /**
     * The client carrying the Bearer token and the timeout.
     */
    private final CentralHttpClient client;

    /**
     * Builds the client.
     *
     * @param baseUrl        The base URL of the central server.
     * @param apiToken       The Bearer token matching the server's {@code MCCENTRAL_SERVER_API_KEY}.
     * @param timeoutSeconds How long one request may take.
     */
    CentralHttp(String baseUrl, String apiToken, int timeoutSeconds) {
        this.client = new CentralHttpClient(baseUrl, apiToken, Duration.ofSeconds(timeoutSeconds));
    }

    /**
     * Issues one request, failing on anything but a 2xx answer.
     *
     * @param method The HTTP method.
     * @param path   The path and query below {@code /api/mclog}.
     * @param body   The JSON body, or {@code null}.
     * @param action What is attempted, for the message.
     * @return The response body.
     * @throws IllegalStateException When the server cannot be reached or refuses.
     */
    String send(String method, String path, JsonObject body, String action) {
        HttpResponse<String> response;
        try {
            response = this.client.send(method, "/api/mclog" + path, body).get();
        } catch (ExecutionException e) {
            throw new IllegalStateException("Could not reach the central server to " + action + ": "
                    + e.getCause().getMessage(), e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while asking the central server to " + action, e);
        }
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("The central server refused to " + action + ": HTTP "
                    + response.statusCode() + " " + response.body());
        }
        return response.body();
    }

    @Override
    public void close() {
        this.client.close();
    }
}
