package io.github.imjakedeason.foundation.cleanup.core.monitoring;

/** A confirmed change of health level; recoveries are changes to {@link Health#HEALTHY}. */
public record AlertChange(Health from, Health to) {

    public boolean isRecovery() {
        return to == Health.HEALTHY;
    }

    public boolean isWorsening() {
        return to.isWorseThan(from);
    }
}
