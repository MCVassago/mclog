package io.github.mcvassago.mclog.bukkit.capture;

/**
 * The model and key MCLog's agent runs on.
 *
 * @param model The OpenRouter model; blank when none is configured.
 * @param token The OpenRouter API key; blank when none is configured.
 */
public record AgentTarget(String model, String token) {

    /**
     * Reports whether the agent can be prompted with these.
     *
     * @return True when both are set.
     */
    public boolean usable() {
        return this.model != null && !this.model.isBlank() && this.token != null && !this.token.isBlank();
    }
}
