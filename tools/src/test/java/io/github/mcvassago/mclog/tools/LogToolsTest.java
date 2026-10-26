package io.github.mcvassago.mclog.tools;

import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.api.model.LogPlayer;
import io.github.mcvassago.mclog.common.service.LogService;
import io.github.mcvassago.mclog.common.store.SqliteLogStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogToolsTest {

    private static final ToolCaller SERVER = new ToolCaller(ToolCaller.SERVER_TYPE,
            UUID.nameUUIDFromBytes("mcagents:server".getBytes()).toString());

    @TempDir
    Path dir;

    private SqliteLogStore store;
    private FakePort port;
    private LogPlayer steve;
    private LogPlayer alex;

    @BeforeEach
    void setUp() {
        this.store = new SqliteLogStore(this.dir.resolve("mclog.db"));
        this.store.initialize();
        this.port = new FakePort(new LogService(this.store, (model, token, input) ->
                input.contains("diamond") ? new float[]{0, 1} : new float[]{1, 0}));
        this.steve = this.port.add("Steve", true);
        this.alex = this.port.add("Alex", false);
    }

    @AfterEach
    void tearDown() {
        this.store.close();
    }

    private static ToolCaller player(LogPlayer player) {
        return new ToolCaller(ToolCaller.PLAYER_TYPE, player.uuid().toString());
    }

    private PluginTool tool(String name) {
        return LogTools.registered(this.port).stream().filter(t -> t.getName().equals(name)).findFirst().orElseThrow();
    }

    @Test
    void registersTheFourReadToolsInTheCategory() {
        List<PluginTool> tools = LogTools.registered(this.port);
        assertEquals(List.of("get_player_uuid", "get_player_name", "get_log_contents", "get_recent_logs"),
                tools.stream().map(PluginTool::getName).toList());
        assertTrue(tools.stream().allMatch(t -> t.getCategories().equals(List.of(LogTools.CATEGORY_ID))));
    }

    @Test
    void looksUpUuidAndName() {
        String uuid = tool("get_player_uuid").execute(Map.of("name", "alex"), player(this.steve)).join();
        assertTrue(uuid.contains(this.alex.uuid().toString()), uuid);
        String name = tool("get_player_name").execute(Map.of("uuid", this.alex.uuid().toString()), SERVER).join();
        assertTrue(name.contains("Alex"), name);
    }

    @Test
    void searchNeedsOperatorOrPermission() {
        String denied = tool("get_log_contents").execute(Map.of("query", "x"), player(this.steve)).join();
        assertTrue(denied.contains(LogTools.SEARCH_PERMISSION), denied);

        this.port.searchers.add(this.steve.uuid());
        String allowed = tool("get_log_contents").execute(Map.of("query", "x"), player(this.steve)).join();
        assertEquals("No log entries match.", allowed);
    }

    @Test
    void writesFromABatchAndSearchesByMeaning() {
        OpenBatches batches = new OpenBatches();
        OpenBatches.Batch batch = batches.open(List.of(
                new Capture(1, Instant.now(), "event", "block_break", "diamond ore", List.of(this.alex)),
                new Capture(2, Instant.now(), "event", "chat", "hi", List.of(this.steve))));
        PluginTool writer = LogTools.writer(this.port, batches);

        String written = writer.execute(Map.of("batch_id", batch.id(), "capture_ids", List.of(1),
                "contents", "Alex mined diamond ore."), SERVER).join();
        assertTrue(written.startsWith("Written as log entry #"), written);
        assertEquals(1, batch.unwritten().size());

        String contents = this.store.recent(1).get(0).contents();
        assertTrue(contents.contains(this.alex.label()), contents);

        String found = tool("get_log_contents").execute(Map.of("query", "diamond", "player", "Alex"), SERVER).join();
        assertTrue(found.contains("Alex mined diamond ore."), found);
        assertTrue(tool("get_recent_logs").execute(Map.of(), SERVER).join().contains("#1"));
    }

    @Test
    void writerRefusesPlayersUnknownBatchesAndForeignCaptures() {
        OpenBatches batches = new OpenBatches();
        OpenBatches.Batch batch = batches.open(List.of(
                new Capture(1, Instant.now(), "event", "chat", "hi", List.of(this.steve))));
        PluginTool writer = LogTools.writer(this.port, batches);
        Map<String, Object> args = Map.of("batch_id", batch.id(), "capture_ids", "1", "contents", "x");

        assertTrue(writer.execute(args, player(this.steve)).join().startsWith("Error:"));
        assertTrue(writer.execute(Map.of("batch_id", batch.id(), "capture_ids", "7", "contents", "x"), SERVER)
                .join().contains("Capture 7"));
        batches.close(batch);
        assertTrue(writer.execute(args, SERVER).join().contains("is not open"));
        assertFalse(batch.anyWritten());
        assertEquals(0, this.store.count());
    }
}
