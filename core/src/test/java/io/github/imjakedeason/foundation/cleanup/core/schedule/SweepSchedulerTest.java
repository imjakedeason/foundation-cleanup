package io.github.imjakedeason.foundation.cleanup.core.schedule;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SweepSchedulerTest {

    /** Runs the scheduler and records (tick number, event) for every non-empty event. */
    private static List<String> run(SweepScheduler scheduler, int ticks) {
        List<String> log = new ArrayList<>();
        for (int t = 1; t <= ticks; t++) {
            SweepEvent e = scheduler.tick();
            if (e instanceof SweepEvent.Warn w) {
                log.add(t + ":warn" + w.ticksRemaining());
            } else if (e instanceof SweepEvent.Sweep) {
                log.add(t + ":sweep");
            }
        }
        return log;
    }

    @Test
    void warnsThenSweepsThenRepeats() {
        SweepScheduler s = new SweepScheduler(100, List.of(10, 40));

        assertEquals(List.of("60:warn40", "90:warn10", "100:sweep", "160:warn40", "190:warn10", "200:sweep"),
                run(s, 200));
    }

    @Test
    void defaultsWarnAtThirtyAndTenSeconds() {
        SweepScheduler s = SweepScheduler.withDefaults();

        List<String> log = run(s, SweepScheduler.DEFAULT_INTERVAL_TICKS);

        assertEquals(List.of("5400:warn600", "5800:warn200", "6000:sweep"), log);
    }

    @Test
    void warnReportsSecondsRoundedUp() {
        assertEquals(30, new SweepEvent.Warn(600).secondsRemaining());
        assertEquals(1, new SweepEvent.Warn(1).secondsRemaining());
    }

    @Test
    void resetRestartsTheCountdown() {
        SweepScheduler s = new SweepScheduler(50, List.of());
        run(s, 30);
        s.reset();

        assertEquals(50, s.ticksUntilSweep());
        assertEquals(List.of("50:sweep"), run(s, 50));
    }

    @Test
    void noWarningsIsAllowed() {
        assertEquals(List.of("10:sweep", "20:sweep"), run(new SweepScheduler(10, List.of()), 20));
    }

    @Test
    void invalidSettingsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SweepScheduler(0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new SweepScheduler(100, List.of(100)));
        assertThrows(IllegalArgumentException.class, () -> new SweepScheduler(100, List.of(0)));
        assertThrows(IllegalArgumentException.class, () -> new SweepScheduler(100, List.of(20, 20)));
    }

    @Test
    void warningsAreStoredLargestFirst() {
        assertEquals(List.of(40, 10), new SweepScheduler(100, List.of(10, 40)).warningTicks());
    }
}
