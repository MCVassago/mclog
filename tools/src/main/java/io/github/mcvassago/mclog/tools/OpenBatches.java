package io.github.mcvassago.mclog.tools;

import io.github.mcvassago.mclog.api.model.Capture;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The batches of captures MCLog's agent is writing up right now.
 *
 * <p>A batch is opened before the agent is prompted and closed when it
 * answers. {@code write_log_contents} only accepts an open batch's id and the
 * capture numbers in it, so the tool cannot be used to write anything the
 * server did not capture.</p>
 */
public final class OpenBatches {

    /**
     * One batch.
     */
    public static final class Batch {

        /**
         * The batch id the agent is given.
         */
        private final String id;

        /**
         * The captures, by number.
         */
        private final Map<Long, Capture> captures;

        /**
         * The numbers a log entry already covers.
         */
        private final Set<Long> written = ConcurrentHashMap.newKeySet();

        /**
         * Builds a batch.
         *
         * @param id       The id.
         * @param captures The captures.
         */
        private Batch(String id, List<Capture> captures) {
            this.id = id;
            Map<Long, Capture> byId = new LinkedHashMap<>();
            for (Capture capture : captures) {
                byId.put(capture.id(), capture);
            }
            this.captures = byId;
        }

        /**
         * Gets the id the agent is given.
         *
         * @return The id.
         */
        public String id() {
            return this.id;
        }

        /**
         * Gets every capture, in order.
         *
         * @return The captures.
         */
        public List<Capture> captures() {
            return List.copyOf(this.captures.values());
        }

        /**
         * Finds a capture by number.
         *
         * @param captureId The number.
         * @return The capture, or empty when it is not in this batch.
         */
        public Optional<Capture> capture(long captureId) {
            return Optional.ofNullable(this.captures.get(captureId));
        }

        /**
         * Marks captures as covered by a log entry.
         *
         * @param captureIds The numbers.
         */
        public void markWritten(Collection<Long> captureIds) {
            this.written.addAll(captureIds);
        }

        /**
         * Gets the captures no log entry covers yet.
         *
         * @return The captures, in order.
         */
        public List<Capture> unwritten() {
            return this.captures.values().stream().filter(c -> !this.written.contains(c.id())).toList();
        }

        /**
         * Reports whether any log entry was written from this batch.
         *
         * @return True after the first write.
         */
        public boolean anyWritten() {
            return !this.written.isEmpty();
        }
    }

    /**
     * The open batches, by id.
     */
    private final Map<String, Batch> open = new ConcurrentHashMap<>();

    /**
     * Opens a batch.
     *
     * @param captures The captures the agent will see.
     * @return The batch.
     */
    public Batch open(List<Capture> captures) {
        Batch batch = new Batch(UUID.randomUUID().toString(), captures);
        this.open.put(batch.id(), batch);
        return batch;
    }

    /**
     * Finds an open batch.
     *
     * @param id The id.
     * @return The batch, or empty when it is unknown or closed.
     */
    public Optional<Batch> get(String id) {
        return (id == null) ? Optional.empty() : Optional.ofNullable(this.open.get(id));
    }

    /**
     * Closes a batch; later writes to it are refused.
     *
     * @param batch The batch.
     */
    public void close(Batch batch) {
        this.open.remove(batch.id());
    }

    /**
     * Counts the open batches.
     *
     * @return The number of batches the agent is working on.
     */
    public int size() {
        return this.open.size();
    }
}
