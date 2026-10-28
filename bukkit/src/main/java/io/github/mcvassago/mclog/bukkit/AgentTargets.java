package io.github.mcvassago.mclog.bukkit;

import io.github.mcvassago.mclog.api.ModelNames;
import io.github.mcvassago.mclog.bukkit.capture.AgentTarget;
import io.github.mcvassago.mclog.bukkit.config.AgentsSettings;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.github.mcvassago.mclog.common.service.EmbeddingTarget;

/**
 * Resolves the models and key MCLog runs on, from its own {@code agents}
 * block and, where that defers, from MCAgents' settings.
 */
final class AgentTargets {

    /**
     * The placeholder MCAgents ships for "no key".
     */
    static final String TOKEN_PLACEHOLDER = "openrouter_api_key";

    /**
     * A chat model id that cannot embed, replaced by the default embedding model.
     */
    static final String FREE_ROUTER = "openrouter/free";

    /**
     * Prevents instantiation: this class is a holder of static resolvers.
     */
    private AgentTargets() {
    }

    /**
     * Resolves the embedding model and key.
     *
     * @param agents The {@code agents} block.
     * @param global MCAgents' own settings.
     * @return The target; the default embedding model when none usable is set.
     */
    static EmbeddingTarget embedding(AgentsSettings agents, AgentsSettings.Global global) {
        String model = agents.resolveModel(AgentsSettings.Modality.EMBEDDINGS, global);
        if (model.isBlank() || FREE_ROUTER.equals(model)) {
            model = ModelNames.DEFAULT_EMBEDDING_MODEL;
        }
        return new EmbeddingTarget(model, token(agents, global));
    }

    /**
     * Resolves the agent's model and key: {@code text} in mode {@code all},
     * {@code decisions} (or {@code text} when it is unset) in mode {@code filter}.
     *
     * @param config The settings.
     * @param global MCAgents' own settings.
     * @return The target.
     */
    static AgentTarget agent(LogConfig config, AgentsSettings.Global global) {
        AgentsSettings agents = config.agents();
        String model = "";
        if (config.mode() == LogConfig.Mode.FILTER) {
            model = agents.resolveModel(AgentsSettings.Modality.DECISIONS, global);
        }
        if (model.isBlank()) {
            model = agents.resolveModel(AgentsSettings.Modality.TEXT, global);
        }
        return new AgentTarget(model, token(agents, global));
    }

    /**
     * Resolves the key, treating MCAgents' placeholder as no key.
     *
     * @param agents The {@code agents} block.
     * @param global MCAgents' own settings.
     * @return The key, or blank.
     */
    private static String token(AgentsSettings agents, AgentsSettings.Global global) {
        String token = agents.resolveToken(global);
        return TOKEN_PLACEHOLDER.equalsIgnoreCase(token) ? "" : token;
    }
}
