package io.github.mcvassago.mclog.bukkit;

import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcvassago.mclog.api.ModelNames;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TargetsTest {

    private static Optional<AgentService> global(Map<Modality, String> models, String token) {
        AgentService service = mock(AgentService.class);
        when(service.model(any())).thenAnswer(call -> models.getOrDefault(call.<Modality>getArgument(0), ""));
        when(service.token()).thenReturn(token);
        return Optional.of(service);
    }

    @Test
    void embeddingsFallBackWhenMCAgentsNamesTheFreeRouter() {
        AgentsSettings agents = new AgentsSettings("global", Map.of());
        assertEquals(ModelNames.DEFAULT_EMBEDDING_MODEL, AgentTargets.embedding(agents,
                global(Map.of(Modality.EMBEDDINGS, "openrouter/free"), "k")).model());
        assertEquals("openai/text-embedding-3-large", AgentTargets.embedding(agents,
                global(Map.of(Modality.EMBEDDINGS, "OpenAI/Text-Embedding-3-Large"), "k")).model());
    }

    @Test
    void filterModeUsesDecisionsThenText() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("mode", "filter");
        LogConfig config = LogConfig.read(yaml);
        assertEquals("a/decide", AgentTargets.agent(config, global(Map.of(
                Modality.DECISIONS, "a/decide", Modality.TEXT, "a/text"), "k")).model());
        assertEquals("a/text", AgentTargets.agent(config, global(Map.of(
                Modality.TEXT, "a/text"), "k")).model());
    }

    @Test
    void thePlaceholderKeyIsNoKey() {
        LogConfig config = LogConfig.read(new YamlConfiguration());
        assertFalse(AgentTargets.agent(config, global(Map.of(Modality.TEXT, "a/text"),
                "openrouter_api_key")).usable());
    }

    @Test
    void embeddingsGoToTheServiceOfMCAgents() {
        AgentService service = global(Map.of(), "k").orElseThrow();
        when(service.url()).thenReturn("https://ai.example/v1/");
        AgentsSettings agents = new AgentsSettings("global", Map.of());
        assertEquals("https://ai.example/v1", AgentTargets.embedding(agents, Optional.of(service)).url());
        assertEquals("", AgentTargets.embedding(agents, Optional.empty()).url());
    }
}
