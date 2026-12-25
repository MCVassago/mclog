package io.github.mcvassago.mclog.common.service;

import java.util.Locale;

/**
 * The embedding service, model and key a write or a search runs on, resolved for the
 * moment it runs.
 *
 * @param url   The base address of the service the key belongs to; blank when it is not known.
 * @param model The model as configured, lower-cased.
 * @param token The API key; never logged.
 */
public record EmbeddingTarget(String url, String model, String token) {

    /**
     * Normalizes the model so one model has one stored name.
     */
    public EmbeddingTarget {
        url = (url == null) ? "" : url.strip().replaceAll("/+$", "");
        model = (model == null) ? "" : model.strip().toLowerCase(Locale.ROOT);
        token = (token == null) ? "" : token.strip();
    }

    /**
     * Hides the key from a printed record.
     *
     * @return The target without its key.
     */
    @Override
    public String toString() {
        return "EmbeddingTarget[" + this.model + "]";
    }
}
