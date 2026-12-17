package io.github.imjakedeason.foundation.cleanup.core.monitoring;

/**
 * Limits that separate healthy, degraded and critical. A tick budget is 50 ms at 20 TPS.
 *
 * @param avgDegradedMspt average MSPT at or above which health is degraded
 * @param avgCriticalMspt average MSPT at or above which health is critical
 * @param p95DegradedMspt 95th percentile MSPT at or above which health is degraded
 * @param p95CriticalMspt 95th percentile MSPT at or above which health is critical
 * @param minSamples      fewer samples than this give no rating yet
 */
public record HealthThresholds(
        double avgDegradedMspt,
        double avgCriticalMspt,
        double p95DegradedMspt,
        double p95CriticalMspt,
        int minSamples) {

    public HealthThresholds {
        if (avgDegradedMspt <= 0 || avgDegradedMspt >= avgCriticalMspt) {
            throw new IllegalArgumentException("average thresholds must satisfy 0 < degraded < critical");
        }
        if (p95DegradedMspt <= 0 || p95DegradedMspt >= p95CriticalMspt) {
            throw new IllegalArgumentException("p95 thresholds must satisfy 0 < degraded < critical");
        }
        if (minSamples <= 0) {
            throw new IllegalArgumentException("minSamples must be positive: " + minSamples);
        }
    }

    public static HealthThresholds defaults() {
        return new HealthThresholds(40, 50, 50, 100, 10);
    }
}
