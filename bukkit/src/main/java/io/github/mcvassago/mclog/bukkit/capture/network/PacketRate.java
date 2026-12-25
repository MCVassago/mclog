package io.github.mcvassago.mclog.bukkit.capture.network;

import java.util.function.LongSupplier;

/**
 * Limits the captures of one player's packets in one direction: a client can
 * send any number of them. Commands and chat are captured as events, which
 * this never drops, so a flood of packets cannot hide them.
 */
final class PacketRate {

    private static final double PER_SECOND = 5;
    private static final double BURST = 20;

    private final LongSupplier nanos;
    private long last;
    private double tokens = BURST;

    PacketRate() {
        this(System::nanoTime);
    }

    PacketRate(LongSupplier nanos) {
        this.nanos = nanos;
        this.last = nanos.getAsLong();
    }

    /** {@return whether one more packet may be captured now} */
    synchronized boolean take() {
        long now = this.nanos.getAsLong();
        this.tokens = Math.min(BURST, this.tokens + (now - this.last) / 1e9 * PER_SECOND);
        this.last = now;
        if (this.tokens < 1) {
            return false;
        }
        this.tokens--;
        return true;
    }
}
