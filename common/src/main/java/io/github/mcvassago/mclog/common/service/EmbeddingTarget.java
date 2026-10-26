package io.github.mcvassago.mclog.common.service;

import io.github.mcvassago.mclog.api.ModelNames;

/**
 * The embedding model and key a write or a search runs on, resolved for the
 * moment it runs.
 *
 * @param model The model, {@code {platform}/{model}} lower-cased.
 * @param token The OpenRouter key; never logged.
 */
public record EmbeddingTarget(String model, String token) {

    /**
     * Normalizes the model so one model has one stored name.
     */
    public EmbeddingTarget {
        model = ModelNames.normalize(model);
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
