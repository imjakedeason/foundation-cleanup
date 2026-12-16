package io.github.imjakedeason.foundation.cleanup.core.port;

/** Time source, replaceable in tests. */
public interface Clock {

    /** Monotonic time for measuring durations, in nanoseconds. */
    long nanoTime();

    /** Wall-clock time in milliseconds since the Unix epoch. */
    long currentTimeMillis();

    static Clock system() {
        return new Clock() {
            @Override
            public long nanoTime() {
                return System.nanoTime();
            }

            @Override
            public long currentTimeMillis() {
                return System.currentTimeMillis();
            }
        };
    }
}
