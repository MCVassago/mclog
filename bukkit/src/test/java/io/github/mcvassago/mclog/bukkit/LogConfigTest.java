package io.github.mcvassago.mclog.bukkit;

import io.github.mcvassago.mclog.bukkit.config.AgentsSettings;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogConfigTest {

    private static YamlConfiguration shipped() throws Exception {
        Path file = Path.of("..", "platforms", "engine", "src", "main", "resources", "config.yml");
        try (InputStreamReader reader = new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    @Test
    void readsTheShippedFile() throws Exception {
        LogConfig config = LogConfig.read(shipped());
        assertEquals(LogConfig.Mode.ALL, config.mode());
        assertEquals("sqlite", config.databaseType());
        for (AgentsSettings.Modality modality : AgentsSettings.Modality.values()) {
            assertTrue(config.agents().globalModel(modality), modality.key());
        }
        assertTrue(config.agents().globalToken());
        assertTrue(config.redactCommands().contains("login"));
        assertTrue(config.incoming().matches("ServerboundChatCommandPacket"));
        assertFalse(config.incoming().matches("ServerboundChatAckPacket"));
        assertTrue(config.outgoing().matches("ClientboundSystemChatPacket"));
        assertFalse(config.outgoing().matches("ClientboundMoveEntityPacket"));
    }

    @Test
    void readsFilterModeAndClampsTheQueue() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("mode", "FILTER");
        yaml.set("queue.batch_size", 5000);
        yaml.set("queue.workers", 0);
        LogConfig config = LogConfig.read(yaml);
        assertEquals(LogConfig.Mode.FILTER, config.mode());
        assertEquals(100, config.queue().batchSize());
        assertEquals(1, config.queue().workers());
    }

    @Test
    void anEmptyIncludeMatchesEverythingButExcludes() {
        LogConfig.PacketFilter filter = new LogConfig.PacketFilter(java.util.List.of(), java.util.List.of("KeepAlive"));
        assertTrue(filter.matches("AnyPacket"));
        assertFalse(filter.matches("ClientboundKeepAlivePacket"));
    }
}
