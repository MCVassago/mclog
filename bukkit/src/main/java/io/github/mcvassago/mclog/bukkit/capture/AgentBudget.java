package io.github.mcvassago.mclog.bukkit.capture;

import java.util.concurrent.TimeUnit;

/**
 * Counts the batches handed to the agent, so nobody can make the server spend
 * its API key without limit by flooding the log.
 */
final class AgentBudget {

    private static final long HOUR_MILLIS = TimeUnit.HOURS.toMillis(1);

    private final int perHour;
    private long start;
    private int used;

    /**
     * @param perHour The most batches per hour; 0 never uses the agent.
     */
    AgentBudget(int perHour) {
        this.perHour = perHour;
    }

    /**
     * Takes one batch from the budget.
     *
     * @param now The time in milliseconds.
     * @return False when this hour's batches are used up.
     */
    synchronized boolean take(long now) {
        if (now - this.start >= HOUR_MILLIS) {
            this.start = now;
            this.used = 0;
        }
        if (this.used >= this.perHour) {
            return false;
        }
        this.used++;
        return true;
    }
}
