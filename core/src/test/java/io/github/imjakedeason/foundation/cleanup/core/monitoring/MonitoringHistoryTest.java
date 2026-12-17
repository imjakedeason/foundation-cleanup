package io.github.imjakedeason.foundation.cleanup.core.monitoring;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MonitoringHistoryTest {

    private static TickSample sample(long t, double mspt) {
        return new TickSample(t, Math.min(20.0, 1000.0 / Math.max(mspt, 1)), mspt, 500, 1000);
    }

    @Test
    void dropsOldestWhenFull() {
        MonitoringHistory history = new MonitoringHistory(3);
        IntStream.rangeClosed(1, 5).forEach(i -> history.add(sample(i, 10)));

        assertEquals(List.of(3L, 4L, 5L), history.snapshot().stream().map(TickSample::timestampMillis).toList());
    }

    @Test
    void sinceKeepsOnlyRecentSamples() {
        MonitoringHistory history = new MonitoringHistory(10);
        IntStream.rangeClosed(1, 6).forEach(i -> history.add(sample(i * 1000L, 10)));

        assertEquals(3, history.since(4000).size());
    }

    @Test
    void statsSummariseTheWindow() {
        MonitoringHistory history = new MonitoringHistory(200);
        IntStream.rangeClosed(1, 100).forEach(i -> history.add(sample(i, i)));

        MonitoringStats stats = history.statsSince(0).orElseThrow();

        assertEquals(100, stats.sampleCount());
        assertEquals(50.5, stats.avgMspt());
        assertEquals(95.0, stats.p95Mspt());
        assertEquals(100.0, stats.maxMspt());
        assertEquals(10.0, stats.minTps());
        assertEquals(50.0, stats.latestHeapPercent());
    }

    @Test
    void emptyWindowGivesNoStats() {
        assertTrue(new MonitoringHistory(5).statsSince(0).isEmpty());
        MonitoringHistory history = new MonitoringHistory(5);
        history.add(sample(1, 10));
        assertTrue(history.statsSince(2).isEmpty());
    }

    @Test
    void percentileUsesNearestRank() {
        double[] v = {15, 20, 35, 40, 50};
        assertEquals(20.0, MonitoringHistory.percentile(v, 30));
        assertEquals(50.0, MonitoringHistory.percentile(v, 100));
        assertEquals(15.0, MonitoringHistory.percentile(v, 1));
    }

    @Test
    void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MonitoringHistory(0));
        assertThrows(IllegalArgumentException.class, () -> new TickSample(0, -1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new TickSample(0, 20, 1, 1, 0));
    }
}
