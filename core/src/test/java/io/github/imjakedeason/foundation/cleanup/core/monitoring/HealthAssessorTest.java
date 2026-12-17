package io.github.imjakedeason.foundation.cleanup.core.monitoring;

import io.github.imjakedeason.foundation.cleanup.core.monitoring.HealthAssessor.Assessment;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.HealthAssessor.Driver;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HealthAssessorTest {

    private final HealthAssessor assessor = new HealthAssessor(HealthThresholds.defaults());

    private static MonitoringStats stats(int count, double avg, double p95) {
        return new MonitoringStats(count, avg, p95, p95, 20, 20, 40);
    }

    @Test
    void noRatingWithTooFewSamples() {
        assertEquals(Optional.empty(), assessor.assess(stats(9, 80, 200)));
    }

    @Test
    void lowValuesAreHealthy() {
        assertEquals(Optional.of(new Assessment(Health.HEALTHY, Driver.NONE)), assessor.assess(stats(300, 20, 30)));
    }

    @Test
    void averageAboveLimitIsDegradedThenCritical() {
        assertEquals(new Assessment(Health.DEGRADED, Driver.AVERAGE_MSPT), assessor.assess(stats(300, 40, 45)).orElseThrow());
        assertEquals(new Assessment(Health.CRITICAL, Driver.AVERAGE_MSPT), assessor.assess(stats(300, 50, 45)).orElseThrow());
    }

    @Test
    void spikyServerIsCaughtByPercentile() {
        Assessment a = assessor.assess(stats(300, 25, 60)).orElseThrow();

        assertEquals(Health.DEGRADED, a.health());
        assertEquals(Driver.P95_MSPT, a.driver());
    }

    @Test
    void worstMeasureWins() {
        Assessment a = assessor.assess(stats(300, 41, 120)).orElseThrow();

        assertEquals(new Assessment(Health.CRITICAL, Driver.P95_MSPT), a);
    }

    @Test
    void invalidThresholdsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new HealthThresholds(50, 40, 50, 100, 10));
        assertThrows(IllegalArgumentException.class, () -> new HealthThresholds(40, 50, 50, 100, 0));
    }
}
