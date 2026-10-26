package io.github.mcvassago.mclog.common.embedding;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * {@link HttpPoster} on the JDK's own HTTP client, so no library is shaded.
 */
public final class JdkHttpPoster implements HttpPoster {

    /**
     * The shared client.
     */
    private final HttpClient client;

    /**
     * How long one request may take.
     */
    private final Duration timeout;

    /**
     * Builds the poster.
     *
     * @param timeout How long one request may take.
     */
    public JdkHttpPoster(Duration timeout) {
        this.timeout = timeout;
        this.client = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    @Override
    public Response post(String url, Map<String, String> headers, String body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .timeout(this.timeout)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        headers.forEach(request::header);
        HttpResponse<String> response = this.client.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return new Response(response.statusCode(), response.body());
    }
}
