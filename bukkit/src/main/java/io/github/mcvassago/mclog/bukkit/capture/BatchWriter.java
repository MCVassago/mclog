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
import java.util.Set;
import java.util.concurrent.CompletableFuture;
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
 * {@code filter} it writes only what it judges important. What a player might
 * talk the agent out of ({@link #ALWAYS_KEPT}), and a batch the agent did not
 * judge, is kept in both modes.</p>
 */
public final class BatchWriter {

    /**
     * The types mode {@code filter} never leaves out.
     */
    private static final Set<String> ALWAYS_KEPT = Set.of("command", "server-command", "kick", "gamemode");

    /**
     * Completes when MCLog stops.
     */
    private final CompletableFuture<Void> closing = new CompletableFuture<>();

    /**
     * How often the agent may still be asked.
     */
    private final AgentBudget budget;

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
     * Captures skipped: judged unimportant in mode {@code filter}.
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
        this.budget = new AgentBudget(config.queue().maxAgentBatchesPerHour());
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
        Optional<AgentService> running = this.service.get();
        AgentTarget target = this.agent.get();
        if (this.closing.isDone()) {
            keep(captures);
            return;
        }
        if (running.isEmpty() || !target.usable()) {
            this.warnings.warn("agent", "MCLog's agent has no "
                    + (running.isEmpty() ? "MCAgents" : "API key or model") + "; captures are written as plain entries.");
            keep(captures);
            return;
        }
        if (!this.budget.take(System.currentTimeMillis())) {
            this.warnings.warn("budget", "MCLog's agent has used its queue.max_agent_batches_per_hour; captures are "
                    + "written as plain entries.");
            keep(captures);
            return;
        }
        ask(running.get(), target, captures);
    }

    /**
     * Has the agent write a batch, and keeps the captures it did not judge.
     *
     * @param running  The agent service.
     * @param target   The model and key.
     * @param captures The captures.
     */
    private void ask(AgentService running, AgentTarget target, List<Capture> captures) {
        boolean all = this.config.mode() == LogConfig.Mode.ALL;
        OpenBatches.Batch batch = this.batches.open(captures);
        boolean judged = false;
        try {
            CompletableFuture<?> reply = running.send(AgentRequest.of(ToolCaller.SERVER, target.model(),
                            BatchPrompt.build(batch.id(), captures, all))
                    .withToken(target.token())
                    .withTools(List.of(this.writeTool)));
            CompletableFuture.anyOf(reply, this.closing).get(this.config.queue().timeoutSeconds(), TimeUnit.SECONDS);
            judged = reply.isDone();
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
        List<Capture> left = batch.unwritten();
        if (left.size() < captures.size()) {
            this.agentEntries.incrementAndGet();
        }
        if (all || !judged) {
            keep(left);
            return;
        }
        List<Capture> evidence = left.stream().filter(capture -> ALWAYS_KEPT.contains(capture.type())).toList();
        this.skipped.addAndGet(left.size() - evidence.size());
        keep(evidence);
    }

    private void keep(List<Capture> captures) {
        this.plain.write(captures, this.closing::isDone);
    }

    /**
     * Stops asking the agent, also for the batches it works on now: every
     * capture left is written as a plain entry at once.
     */
    public void hurry() {
        this.closing.complete(null);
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
