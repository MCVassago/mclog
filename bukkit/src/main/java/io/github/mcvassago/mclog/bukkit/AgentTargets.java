package io.github.mcvassago.mclog.bukkit;

import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcvassago.mclog.api.ModelNames;
import io.github.mcvassago.mclog.bukkit.capture.AgentTarget;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.github.mcvassago.mclog.common.service.EmbeddingTarget;

import java.util.Optional;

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
     * Resolves the embedding service, model and key. The service is the one
     * MCAgents is set to, so the key and the log never reach another one.
     *
     * @param agents The {@code agents} block.
     * @param service The running agent service, if any.
     * @return The target; the default embedding model when none usable is set.
     */
    static EmbeddingTarget embedding(AgentsSettings agents, Optional<AgentService> service) {
        String model = agents.resolveModel(Modality.EMBEDDINGS, service);
        if (model.isBlank() || FREE_ROUTER.equals(model)) {
            model = ModelNames.DEFAULT_EMBEDDING_MODEL;
        }
        return new EmbeddingTarget(service.map(AgentService::url).orElse(""), model, token(agents, service));
    }

    /**
     * Resolves the agent's model and key: {@code text} in mode {@code all},
     * {@code decisions} (or {@code text} when it is unset) in mode {@code filter}.
     *
     * @param config The settings.
     * @param service The running agent service, if any.
     * @return The target.
     */
    static AgentTarget agent(LogConfig config, Optional<AgentService> service) {
        AgentsSettings agents = config.agents();
        String model = "";
        if (config.mode() == LogConfig.Mode.FILTER) {
            model = agents.resolveModel(Modality.DECISIONS, service);
        }
        if (model.isBlank()) {
            model = agents.resolveModel(Modality.TEXT, service);
        }
        return new AgentTarget(model, token(agents, service));
    }

    /**
     * Resolves the key, treating MCAgents' placeholder as no key.
     *
     * @param agents The {@code agents} block.
     * @param service The running agent service, if any.
     * @return The key, or blank.
     */
    private static String token(AgentsSettings agents, Optional<AgentService> service) {
        String token = agents.resolveToken(service);
        return TOKEN_PLACEHOLDER.equalsIgnoreCase(token) ? "" : token;
    }
}
