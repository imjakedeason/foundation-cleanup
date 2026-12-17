package io.github.imjakedeason.foundation.cleanup.core.monitoring;

/**
 * Summary of a window of samples.
 *
 * @param sampleCount        number of samples in the window
 * @param avgMspt            mean milliseconds per tick
 * @param p95Mspt            95th percentile milliseconds per tick (nearest rank)
 * @param maxMspt            slowest sample
 * @param avgTps             mean ticks per second
 * @param minTps             lowest ticks per second
 * @param latestHeapPercent  heap usage of the newest sample, in percent
 */
public record MonitoringStats(
        int sampleCount,
        double avgMspt,
        double p95Mspt,
        double maxMspt,
        double avgTps,
        double minTps,
        double latestHeapPercent) { }
