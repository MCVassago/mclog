package io.github.mcvassago.mclog.api;

import java.util.Locale;

/**
 * Stored model identifiers: {@code {platform}/{model}}, lower-cased before the
 * write, so one model has exactly one name in {@code log_embeddings.model_name}.
 */
public final class ModelNames {

    /**
     * The embedding model used when none is configured: 1536 dimensions, the
     * size of {@code log_embeddings.embedding}.
     */
    public static final String DEFAULT_EMBEDDING_MODEL = "openai/text-embedding-3-small";

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private ModelNames() {
    }

    /**
     * Normalizes a model identifier for storage.
     *
     * @param model The identifier as configured.
     * @return The trimmed, lower-cased identifier.
     * @throws IllegalArgumentException When it is not {@code {platform}/{model}}
     *                                  with exactly one slash and two non-empty parts.
     */
    public static String normalize(String model) {
        String value = (model == null) ? "" : model.trim().toLowerCase(Locale.ROOT);
        int slash = value.indexOf('/');
        if (slash <= 0 || slash == value.length() - 1 || value.indexOf('/', slash + 1) >= 0) {
            throw new IllegalArgumentException("A model name must be {platform}/{model}, such as "
                    + DEFAULT_EMBEDDING_MODEL + "; got '" + model + "'.");
        }
        return value;
    }
}
