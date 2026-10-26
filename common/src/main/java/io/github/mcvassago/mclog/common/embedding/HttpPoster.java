package io.github.mcvassago.mclog.common.embedding;

import java.util.Map;

/**
 * Sends one JSON POST and returns the answer, so the embedding client can be
 * tested without a network.
 */
@FunctionalInterface
public interface HttpPoster {

    /**
     * An HTTP answer.
     *
     * @param status The status code.
     * @param body   The body text.
     */
    record Response(int status, String body) {
    }

    /**
     * Posts a JSON body.
     *
     * @param url     The URL.
     * @param headers The request headers.
     * @param body    The JSON body.
     * @return The answer.
     * @throws Exception When the request cannot be sent or times out.
     */
    Response post(String url, Map<String, String> headers, String body) throws Exception;
}
