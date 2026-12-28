package io.github.mcvassago.mclog.common;

import io.github.mcengine.mclibs.common.log.LogDraft;

/** Says what a change of the log database writes to the log. */
public final class StoreLogEntries {

    private StoreLogEntries() {
    }

    /**
     * Describes a call of the storage.
     *
     * @param method    The function of the storage.
     * @param arguments What it was called with.
     * @param answer    What it answered; null when it answered nothing or failed.
     * @return What changed, or null when the call only reads.
     */
    public static LogDraft describe(String method, Object[] arguments, Object answer) {
        return switch (method) {
            // Entries that MCLog writes are its own log, so they are not written down a second time.
            case "prune" -> LogDraft.operation("entries.deleted").with("before", arguments[0]).with("count", answer);
            default -> null;
        };
    }
}
