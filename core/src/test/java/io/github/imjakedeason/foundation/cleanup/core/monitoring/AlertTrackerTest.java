package io.github.imjakedeason.foundation.cleanup.core.monitoring;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlertTrackerTest {

    private static final long SEC = 1000;

    @Test
    void alertFiresOnlyAfterTheSustainTime() {
        AlertTracker tracker = new AlertTracker(60 * SEC);

        assertEquals(Optional.empty(), tracker.update(Health.DEGRADED, 0));
        assertEquals(Optional.empty(), tracker.update(Health.DEGRADED, 59 * SEC));
        assertEquals(Optional.of(new AlertChange(Health.HEALTHY, Health.DEGRADED)),
                tracker.update(Health.DEGRADED, 60 * SEC));
    }

    @Test
    void alertDoesNotRepeatWhileTheLevelHolds() {
        AlertTracker tracker = new AlertTracker(10 * SEC);
        tracker.update(Health.DEGRADED, 0);
        tracker.update(Health.DEGRADED, 10 * SEC);

        assertEquals(Optional.empty(), tracker.update(Health.DEGRADED, 20 * SEC));
        assertEquals(Health.DEGRADED, tracker.confirmed());
    }

    @Test
    void shortBlipIsIgnored() {
        AlertTracker tracker = new AlertTracker(60 * SEC);
        tracker.update(Health.DEGRADED, 0);
        tracker.update(Health.DEGRADED, 30 * SEC);

        assertEquals(Optional.empty(), tracker.update(Health.HEALTHY, 31 * SEC));
        assertEquals(Optional.empty(), tracker.update(Health.HEALTHY, 200 * SEC));
        assertEquals(Health.HEALTHY, tracker.confirmed());
    }

    @Test
    void flappingRestartsTheTimer() {
        AlertTracker tracker = new AlertTracker(60 * SEC);
        tracker.update(Health.DEGRADED, 0);
        tracker.update(Health.HEALTHY, 50 * SEC);

        assertEquals(Optional.empty(), tracker.update(Health.DEGRADED, 55 * SEC));
        assertEquals(Optional.empty(), tracker.update(Health.DEGRADED, 114 * SEC));
        assertTrue(tracker.update(Health.DEGRADED, 115 * SEC).isPresent());
    }

    @Test
    void escalationAndRecoveryAreReportedSeparately() {
        AlertTracker tracker = new AlertTracker(10 * SEC);
        tracker.update(Health.DEGRADED, 0);
        tracker.update(Health.DEGRADED, 10 * SEC);

        tracker.update(Health.CRITICAL, 11 * SEC);
        AlertChange worse = tracker.update(Health.CRITICAL, 21 * SEC).orElseThrow();
        assertEquals(new AlertChange(Health.DEGRADED, Health.CRITICAL), worse);
        assertTrue(worse.isWorsening());

        tracker.update(Health.HEALTHY, 22 * SEC);
        AlertChange recovered = tracker.update(Health.HEALTHY, 32 * SEC).orElseThrow();
        assertEquals(new AlertChange(Health.CRITICAL, Health.HEALTHY), recovered);
        assertTrue(recovered.isRecovery());
    }
}
