package io.github.imjakedeason.foundation.cleanup.core.monitoring;

/** Server health, ordered from best to worst. */
public enum Health {
    HEALTHY,
    DEGRADED,
    CRITICAL;

    public boolean isWorseThan(Health other) {
        return compareTo(other) > 0;
    }

    public static Health worst(Health a, Health b) {
        return a.isWorseThan(b) ? a : b;
    }
}
