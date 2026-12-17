package io.github.imjakedeason.foundation.cleanup.core.monitoring;

import java.util.Optional;

/** Rates server health from the 5-minute statistics, and says which measure decided it. */
public final class HealthAssessor {

    /** The measure that set the rating. */
    public enum Driver { AVERAGE_MSPT, P95_MSPT, NONE }

    /** A health rating together with the measure behind it. */
    public record Assessment(Health health, Driver driver) { }

    private final HealthThresholds thresholds;

    public HealthAssessor(HealthThresholds thresholds) {
        this.thresholds = thresholds;
    }

    /** @return the rating, or empty while there are too few samples to judge */
    public Optional<Assessment> assess(MonitoringStats stats) {
        if (stats.sampleCount() < thresholds.minSamples()) {
            return Optional.empty();
        }
        Health byAverage = level(stats.avgMspt(), thresholds.avgDegradedMspt(), thresholds.avgCriticalMspt());
        Health byP95 = level(stats.p95Mspt(), thresholds.p95DegradedMspt(), thresholds.p95CriticalMspt());

        if (byAverage == Health.HEALTHY && byP95 == Health.HEALTHY) {
            return Optional.of(new Assessment(Health.HEALTHY, Driver.NONE));
        }
        if (byP95.isWorseThan(byAverage)) {
            return Optional.of(new Assessment(byP95, Driver.P95_MSPT));
        }
        return Optional.of(new Assessment(byAverage, Driver.AVERAGE_MSPT));
    }

    private static Health level(double value, double degradedAt, double criticalAt) {
        if (value >= criticalAt) {
            return Health.CRITICAL;
        }
        if (value >= degradedAt) {
            return Health.DEGRADED;
        }
        return Health.HEALTHY;
    }
}
