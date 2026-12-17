package io.github.imjakedeason.foundation.cleanup.core.monitoring;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Fixed-size rolling history of samples; the oldest sample is dropped when full.
 * Methods are synchronized so a command thread can read while the sampler writes.
 */
public final class MonitoringHistory {

    /** One hour at one sample per second. */
    public static final int DEFAULT_CAPACITY = 3600;

    private final int capacity;
    private final Deque<TickSample> samples;

    public MonitoringHistory(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive: " + capacity);
        }
        this.capacity = capacity;
        this.samples = new ArrayDeque<>(capacity);
    }

    public static MonitoringHistory withDefaults() {
        return new MonitoringHistory(DEFAULT_CAPACITY);
    }

    public synchronized void add(TickSample sample) {
        if (samples.size() == capacity) {
            samples.removeFirst();
        }
        samples.addLast(sample);
    }

    public synchronized int size() {
        return samples.size();
    }

    /** All samples, oldest first. */
    public synchronized List<TickSample> snapshot() {
        return List.copyOf(samples);
    }

    /** Samples taken at or after the given time, oldest first. */
    public synchronized List<TickSample> since(long cutoffMillis) {
        return samples.stream().filter(s -> s.timestampMillis() >= cutoffMillis).toList();
    }

    /** Summary of the samples taken at or after the given time, or empty if there are none. */
    public Optional<MonitoringStats> statsSince(long cutoffMillis) {
        List<TickSample> window = since(cutoffMillis);
        if (window.isEmpty()) {
            return Optional.empty();
        }
        double[] mspt = window.stream().mapToDouble(TickSample::mspt).toArray();
        double[] tps = window.stream().mapToDouble(TickSample::tps).toArray();
        return Optional.of(new MonitoringStats(
                window.size(),
                Arrays.stream(mspt).average().orElse(0),
                percentile(mspt, 95),
                Arrays.stream(mspt).max().orElse(0),
                Arrays.stream(tps).average().orElse(0),
                Arrays.stream(tps).min().orElse(0),
                window.get(window.size() - 1).heapUsedPercent()));
    }

    /** Nearest-rank percentile of the values; {@code p} is between 0 (exclusive) and 100. */
    static double percentile(double[] values, double p) {
        if (values.length == 0) {
            throw new IllegalArgumentException("no values");
        }
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        int rank = (int) Math.ceil(p / 100.0 * sorted.length);
        return sorted[Math.max(rank, 1) - 1];
    }
}
