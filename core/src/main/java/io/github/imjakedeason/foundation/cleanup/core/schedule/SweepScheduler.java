package io.github.imjakedeason.foundation.cleanup.core.schedule;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Tick-driven countdown to the next sweep. The platform calls {@link #tick()} once per
 * server tick and acts on the returned event; the scheduler owns no threads or timers.
 */
public final class SweepScheduler {

    /** Every 5 minutes at 20 ticks per second. */
    public static final int DEFAULT_INTERVAL_TICKS = 6000;
    /** Warn 30 seconds and 10 seconds before a sweep. */
    public static final List<Integer> DEFAULT_WARNING_TICKS = List.of(600, 200);

    private final int intervalTicks;
    private final int[] warningTicks;
    private int ticksUntilSweep;

    /**
     * @param intervalTicks ticks between sweeps; must be positive
     * @param warningTicks  remaining-tick values that trigger a warning; each must be
     *                      positive and smaller than the interval, with no duplicates
     */
    public SweepScheduler(int intervalTicks, List<Integer> warningTicks) {
        Objects.requireNonNull(warningTicks, "warningTicks");
        if (intervalTicks <= 0) {
            throw new IllegalArgumentException("intervalTicks must be positive: " + intervalTicks);
        }
        int[] sorted = warningTicks.stream()
                .sorted(Comparator.reverseOrder())
                .mapToInt(Integer::intValue)
                .toArray();
        for (int i = 0; i < sorted.length; i++) {
            if (sorted[i] <= 0 || sorted[i] >= intervalTicks) {
                throw new IllegalArgumentException(
                        "warning must be between 1 and " + (intervalTicks - 1) + " ticks: " + sorted[i]);
            }
            if (i > 0 && sorted[i] == sorted[i - 1]) {
                throw new IllegalArgumentException("duplicate warning: " + sorted[i]);
            }
        }
        this.intervalTicks = intervalTicks;
        this.warningTicks = sorted;
        this.ticksUntilSweep = intervalTicks;
    }

    public static SweepScheduler withDefaults() {
        return new SweepScheduler(DEFAULT_INTERVAL_TICKS, DEFAULT_WARNING_TICKS);
    }

    /** Advances one tick. */
    public SweepEvent tick() {
        ticksUntilSweep--;
        if (ticksUntilSweep <= 0) {
            ticksUntilSweep = intervalTicks;
            return SweepEvent.SWEEP;
        }
        for (int warning : warningTicks) {
            if (warning == ticksUntilSweep) {
                return new SweepEvent.Warn(warning);
            }
        }
        return SweepEvent.NONE;
    }

    public int ticksUntilSweep() {
        return ticksUntilSweep;
    }

    /** Restarts the countdown, for example after a manual sweep or a config reload. */
    public void reset() {
        ticksUntilSweep = intervalTicks;
    }

    public int intervalTicks() {
        return intervalTicks;
    }

    public List<Integer> warningTicks() {
        return Arrays.stream(warningTicks).boxed().toList();
    }
}
