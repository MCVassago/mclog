package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcengine.mclibs.api.agent.AgentReply;
import io.github.mcengine.mclibs.api.agent.AgentRequest;
import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.api.storage.ILogStore;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.github.mcvassago.mclog.common.service.EmbeddingTarget;
import io.github.mcvassago.mclog.common.MCLogProvider;
import io.github.mcvassago.mclog.common.service.LogService;
import io.github.mcvassago.mclog.common.store.SqliteLogStore;
import io.github.mcvassago.mclog.tools.LogToolPort;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BatchWriterTest {

    private static final List<Capture> CAPTURES = List.of(
            new Capture(1, Instant.now(), "event", "chat", "hi", List.of()),
            new Capture(2, Instant.now(), "event", "chat", "bye", List.of()));

    @TempDir
    Path dir;

    private ILogStore store;
    private LogToolPort port;

    @BeforeEach
    void setUp() {
        this.store = new SqliteLogStore(this.dir.resolve("mclog.db"));
        this.store.initialize();
        this.port = mock(LogToolPort.class);
        when(this.port.log()).thenReturn(new MCLogProvider(
                new LogService(this.store, (model, token, input) -> new float[]{1, 0}), this.store,
                () -> new EmbeddingTarget("a/embed", "key"), Runnable::run));
    }

    @AfterEach
    void tearDown() {
        this.store.close();
    }

    private BatchWriter writer(AgentService service) {
        return new BatchWriter(LogConfig.read(new YamlConfiguration()), () -> Optional.ofNullable(service), this.port,
                () -> new AgentTarget("a/text", "key"), Logger.getAnonymousLogger());
    }

    @Test
    void theAgentWritesAsTheServerWithOnlyTheWriteTool() {
        AtomicReference<AgentRequest> sent = new AtomicReference<>();
        AgentService service = mock(AgentService.class);
        when(service.send(any())).thenAnswer(call -> {
            AgentRequest request = call.getArgument(0);
            sent.set(request);
            Matcher batch = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}").matcher(request.prompt());
            assertTrue(batch.find(), request.prompt());
            request.tools().get(0).execute(Map.of("batch_id", batch.group(), "capture_ids", List.of(1, 2),
                    "contents", "Somebody said hi and bye."), request.caller()).join();
            return CompletableFuture.completedFuture(new AgentReply("done", 1, 1, 2));
        });

        BatchWriter writer = writer(service);
        writer.write(CAPTURES);

        assertEquals(ToolCaller.SERVER, sent.get().caller());
        assertEquals("a/text", sent.get().model());
        assertEquals("key", sent.get().token());
        assertEquals(List.of("write_log_contents"), sent.get().tools().stream().map(AgentTool::getName).toList());
        assertEquals(1, writer.agentBatches());
        assertEquals(0, writer.plainEntries());
        assertEquals(1, this.store.count());
    }

    @Test
    void capturesAreWrittenPlainlyWithoutAnAgentOrWhenItFails() {
        BatchWriter without = writer(null);
        without.write(CAPTURES);
        assertEquals(2, without.plainEntries());

        AgentService failing = mock(AgentService.class);
        when(failing.send(any())).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")));
        BatchWriter writer = writer(failing);
        writer.write(CAPTURES);
        assertEquals(2, writer.plainEntries());
        assertEquals(4, this.store.count());
    }
}
