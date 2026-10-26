package io.github.mcvassago.mclog.bukkit;

import io.github.mcvassago.mclog.api.ModelNames;
import io.github.mcvassago.mclog.bukkit.config.AgentsSettings;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class TargetsTest {

    private static AgentsSettings.Global global(Map<AgentsSettings.Modality, String> models, String token) {
        return new AgentsSettings.Global() {
            @Override
            public String model(AgentsSettings.Modality modality) {
                return models.getOrDefault(modality, "");
            }

            @Override
            public String token() {
                return token;
            }
        };
    }

    @Test
    void embeddingsFallBackWhenMCAgentsNamesTheFreeRouter() {
        AgentsSettings agents = new AgentsSettings("global", Map.of());
        assertEquals(ModelNames.DEFAULT_EMBEDDING_MODEL, MCLogRuntime.embeddingTarget(agents,
                global(Map.of(AgentsSettings.Modality.EMBEDDINGS, "openrouter/free"), "k")).model());
        assertEquals("openai/text-embedding-3-large", MCLogRuntime.embeddingTarget(agents,
                global(Map.of(AgentsSettings.Modality.EMBEDDINGS, "OpenAI/Text-Embedding-3-Large"), "k")).model());
    }

    @Test
    void filterModeUsesDecisionsThenText() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("mode", "filter");
        LogConfig config = LogConfig.read(yaml);
        assertEquals("a/decide", MCLogRuntime.agentTarget(config, global(Map.of(
                AgentsSettings.Modality.DECISIONS, "a/decide", AgentsSettings.Modality.TEXT, "a/text"), "k")).model());
        assertEquals("a/text", MCLogRuntime.agentTarget(config, global(Map.of(
                AgentsSettings.Modality.TEXT, "a/text"), "k")).model());
    }

    @Test
    void thePlaceholderKeyIsNoKey() {
        LogConfig config = LogConfig.read(new YamlConfiguration());
        assertFalse(MCLogRuntime.agentTarget(config, global(Map.of(AgentsSettings.Modality.TEXT, "a/text"),
                "openrouter_api_key")).usable());
    }
}
