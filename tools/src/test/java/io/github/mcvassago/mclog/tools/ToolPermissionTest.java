package io.github.mcvassago.mclog.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Locks the permission node of every tool to what {@code plugin.yml} declares.
 */
class ToolPermissionTest {

    @Test
    void registeredToolsKeepTheirNodes() {
        assertEquals(Map.of(
                        "get_player_uuid", "mcvassago.mclog.tool.get_player_uuid",
                        "get_player_name", "mcvassago.mclog.tool.get_player_name",
                        "get_log_contents", "mcvassago.mclog.search",
                        "get_recent_logs", "mcvassago.mclog.search"),
                LogTools.registered(null).stream()
                        .collect(Collectors.toMap(AgentTool::getName, AgentTool::getPermission)));
    }

    @Test
    void theWriterKeepsItsNode() {
        assertEquals("mcvassago.mclog.tool.write_log_contents",
                LogTools.writer(null, new OpenBatches()).getPermission());
    }
}
