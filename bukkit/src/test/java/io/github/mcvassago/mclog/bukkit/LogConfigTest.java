package io.github.mcvassago.mclog.bukkit;

import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogConfigTest {

    private static YamlConfiguration shipped() {
        return YamlConfiguration.loadConfiguration(new java.io.StringReader(DefaultSettings.YAML));
    }

    @Test
    void readsTheShippedFile() throws Exception {
        LogConfig config = LogConfig.read(shipped());
        assertEquals(LogConfig.Mode.ALL, config.mode());
        assertEquals("sqlite", config.databaseType());
        for (Modality modality : Modality.values()) {
            assertTrue(config.agents().globalModel(modality), modality.key());
        }
        assertTrue(config.agents().globalToken());
        assertTrue(config.redactCommands().contains("login"));
        assertTrue(config.incoming().matches("ServerboundSignUpdatePacket"));
        assertFalse(config.incoming().matches("ServerboundChatPacket"));
        assertFalse(config.incoming().matches("ServerboundChatCommandPacket"));
        assertEquals(30, config.retentionDays());
        assertEquals(120, config.queue().maxAgentBatchesPerHour());
        assertFalse(config.incoming().matches("ServerboundChatAckPacket"));
        assertTrue(config.outgoing().matches("ClientboundOpenScreenPacket"));
        assertFalse(config.outgoing().matches("ClientboundSystemChatPacket"));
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
