package io.github.imjakedeason.foundation.cleanup.core.schedule;

/** What the platform should do after a tick. */
public sealed interface SweepEvent {

    /** Nothing to do this tick. */
    record None() implements SweepEvent { }

    /** Warn players that a sweep is coming. */
    record Warn(int ticksRemaining) implements SweepEvent {
        public int secondsRemaining() {
            return (ticksRemaining + 19) / 20;
        }
    }

    /** Run the sweep now. */
    record Sweep() implements SweepEvent { }

    None NONE = new None();
    Sweep SWEEP = new Sweep();
}
