package io.github.mcvassago.mclog.bukkit.capture;

import io.github.mcengine.mclibs.api.agent.AgentRequest;
import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcvassago.mclog.api.model.Capture;
import io.github.mcvassago.mclog.bukkit.config.LogConfig;
import io.github.mcvassago.mclog.tools.LogToolPort;
import io.github.mcvassago.mclog.tools.LogTools;
import io.github.mcvassago.mclog.tools.OpenBatches;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * Writes one batch of captures into the log, through MCLog's agent.
 *
 * <p>The agent is prompted as the server with the batch (see
 * {@link BatchPrompt}) and given one tool, {@code write_log_contents}, which
 * only accepts capture numbers from this batch. In mode {@code all} it writes
 * every capture up, and anything it left out — or the whole batch, when the
 * agent cannot be reached — is written as a plain entry by
 * {@link PlainEntryWriter}, so nothing captured is lost. In mode
 * {@code filter} it writes only what it judges important, and a batch the
 * agent cannot judge is skipped and counted.</p>
 */
public final class BatchWriter {

    /**
     * The settings.
     */
    private final LogConfig config;

    /**
     * The agent.
     */
    private final Supplier<Optional<AgentService>> service;

    /**
     * The model and key the agent runs on, resolved per batch.
     */
    private final Supplier<AgentTarget> agent;

    /**
     * The batches the agent is writing.
     */
    private final OpenBatches batches = new OpenBatches();

    /**
     * The write tool, shared by every batch.
     */
    private final AgentTool writeTool;

    /**
     * Writes what the agent did not.
     */
    private final PlainEntryWriter plain;

    /**
     * Batches the agent wrote entries for.
     */
    private final AtomicLong agentEntries = new AtomicLong();

    /**
     * Captures skipped: judged unimportant, or unjudged in mode {@code filter}.
     */
    private final AtomicLong skipped = new AtomicLong();

    /**
     * Rate-limits the warnings.
     */
    private final WarningThrottle warnings;

    /**
     * Builds the writer.
     *
     * @param config The settings.
     * @param service Finds the running agent service, asked before each batch.
     * @param port   The tools' view of the server.
     * @param agent  Resolves the model and key per batch.
     * @param logger The plugin logger.
     */
    public BatchWriter(LogConfig config, Supplier<Optional<AgentService>> service, LogToolPort port,
                       Supplier<AgentTarget> agent, Logger logger) {
        this.config = config;
        this.service = service;
        this.agent = agent;
        this.warnings = new WarningThrottle(logger);
        this.plain = new PlainEntryWriter(port, this.warnings);
        this.writeTool = LogTools.writer(port, this.batches);
    }

    /**
     * Writes one batch. Blocks the calling worker until the agent is done.
     *
     * @param captures The captures, oldest first.
     */
    public void write(List<Capture> captures) {
        if (captures.isEmpty()) {
            return;
        }
        boolean all = this.config.mode() == LogConfig.Mode.ALL;
        Optional<AgentService> running = this.service.get();
        AgentTarget target = this.agent.get();
        if (running.isEmpty() || !target.usable()) {
            this.warnings.warn("agent", "MCLog's agent has no "
                    + (running.isEmpty() ? "MCAgents" : "OpenRouter key or model") + "; "
                    + (all ? "captures are written as plain entries." : "mode 'filter' skips captures until it does."));
            finish(captures, all);
            return;
        }
        OpenBatches.Batch batch = this.batches.open(captures);
        try {
            running.get().send(AgentRequest.of(ToolCaller.SERVER, target.model(),
                                    BatchPrompt.build(batch.id(), captures, all))
                            .withToken(target.token())
                            .withTools(List.of(this.writeTool)))
                    .get(this.config.queue().timeoutSeconds(), TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (TimeoutException e) {
            this.warnings.warn("timeout", "MCLog's agent took longer than " + this.config.queue().timeoutSeconds()
                    + "s on a batch.");
        } catch (Exception e) {
            Throwable cause = (e.getCause() == null) ? e : e.getCause();
            this.warnings.warn("prompt", "MCLog's agent failed on a batch: " + cause);
        } finally {
            this.batches.close(batch);
        }
        int written = captures.size() - batch.unwritten().size();
        if (written > 0) {
            this.agentEntries.incrementAndGet();
        }
        finish(batch.unwritten(), all);
    }

    /**
     * Writes what the agent left out in mode {@code all}, or counts it as
     * skipped in mode {@code filter}.
     *
     * @param left The captures no entry covers.
     * @param all  True in mode {@code all}.
     */
    private void finish(List<Capture> left, boolean all) {
        if (all) {
            this.plain.write(left);
        } else {
            this.skipped.addAndGet(left.size());
        }
    }

    /**
     * Counts the batches the agent wrote entries for.
     *
     * @return The count since enable.
     */
    public long agentBatches() {
        return this.agentEntries.get();
    }

    /**
     * Counts the entries written plainly.
     *
     * @return The count since enable.
     */
    public long plainEntries() {
        return this.plain.written();
    }

    /**
     * Counts the captures skipped.
     *
     * @return The count since enable.
     */
    public long skipped() {
        return this.skipped.get();
    }
}
