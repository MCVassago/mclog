package io.github.mcvassago.mclog.common.central;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Issues the requests to the central server's {@code /api/mclog}, each with
 * the Bearer token and the timeout. The calls block.
 */
final class CentralHttp {

    /**
     * The base URL of {@code /api/mclog}, without a trailing slash.
     */
    private final String baseUrl;

    /**
     * The Bearer token matching the central server's {@code SERVER_API_TOKEN}.
     */
    private final String apiToken;

    /**
     * How long one request may take.
     */
    private final Duration timeout;

    /**
     * The HTTP client used to issue requests.
     */
    private final HttpClient httpClient;

    /**
     * JSON serializer.
     */
    private final Gson gson = new Gson();

    /**
     * Builds the client.
     *
     * @param baseUrl        The base URL of the central server (a trailing slash is stripped).
     * @param apiToken       The Bearer token matching the server's {@code SERVER_API_TOKEN}.
     * @param timeoutSeconds How long one request may take; zero or less falls back to 120 seconds.
     */
    CentralHttp(String baseUrl, String apiToken, int timeoutSeconds) {
        String url = baseUrl == null ? "" : baseUrl.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        this.baseUrl = url + "/api/mclog";
        this.apiToken = apiToken == null ? "" : apiToken;
        this.timeout = Duration.ofSeconds(timeoutSeconds > 0 ? timeoutSeconds : 120);
        this.httpClient = HttpClient.newBuilder().connectTimeout(this.timeout).build();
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
            response = this.httpClient.send(HttpRequest.newBuilder(URI.create(this.baseUrl + path))
                    .timeout(this.timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + this.apiToken)
                    .method(method, body == null
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(this.gson.toJson(body), StandardCharsets.UTF_8))
                    .build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Could not reach the central server to " + action + ": " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while asking the central server to " + action, e);
        }
        if (response.statusCode() >= 400) {
            throw new IllegalStateException("The central server refused to " + action + ": HTTP "
                    + response.statusCode() + " " + response.body());
        }
        return response.body();
    }
}
