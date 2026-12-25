package io.github.mcvassago.mclog.api.embedding;

/**
 * Turns text into a vector embedding.
 *
 * <p>The call blocks on the network, so it is made from a background thread.
 * Failures are thrown as {@link io.github.mcvassago.mclog.api.LogException}.</p>
 */
public interface IEmbeddingClient {

    /**
     * Embeds one text.
     *
     * @param url   The base address of the service, such as {@code https://openrouter.ai/api/v1}.
     * @param model The embedding model, {@code {platform}/{model}}.
     * @param token The API key the call spends.
     * @param input The text.
     * @return The vector.
     */
    float[] embed(String url, String model, String token, String input);
}
