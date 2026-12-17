package io.github.imjakedeason.foundation.cleanup.core.monitoring;

/**
 * One reading of server performance, taken about once per second by the platform.
 *
 * @param timestampMillis wall-clock time of the reading
 * @param tps             ticks per second over the last interval, at most 20
 * @param mspt            average milliseconds per tick over the last interval
 * @param heapUsedBytes   JVM heap in use
 * @param heapMaxBytes    JVM heap limit; must be positive
 */
public record TickSample(long timestampMillis, double tps, double mspt, long heapUsedBytes, long heapMaxBytes) {

    public TickSample {
        if (tps < 0 || Double.isNaN(tps)) {
            throw new IllegalArgumentException("tps must be zero or more: " + tps);
        }
        if (mspt < 0 || Double.isNaN(mspt)) {
            throw new IllegalArgumentException("mspt must be zero or more: " + mspt);
        }
        if (heapUsedBytes < 0) {
            throw new IllegalArgumentException("heapUsedBytes must not be negative: " + heapUsedBytes);
        }
        if (heapMaxBytes <= 0) {
            throw new IllegalArgumentException("heapMaxBytes must be positive: " + heapMaxBytes);
        }
    }

    public double heapUsedPercent() {
        return 100.0 * heapUsedBytes / heapMaxBytes;
    }
}
