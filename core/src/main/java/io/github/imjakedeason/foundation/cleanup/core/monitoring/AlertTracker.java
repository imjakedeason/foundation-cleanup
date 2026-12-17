package io.github.imjakedeason.foundation.cleanup.core.monitoring;

import java.util.Optional;

/**
 * Turns a stream of health ratings into alerts, ignoring short blips. A new level is
 * confirmed only after it has been held without interruption for the sustain time.
 */
public final class AlertTracker {

    /** One minute. */
    public static final long DEFAULT_SUSTAIN_MILLIS = 60_000;

    private final long sustainMillis;
    private Health confirmed = Health.HEALTHY;
    private Health candidate = Health.HEALTHY;
    private long candidateSince;

    public AlertTracker(long sustainMillis) {
        if (sustainMillis < 0) {
            throw new IllegalArgumentException("sustainMillis must not be negative: " + sustainMillis);
        }
        this.sustainMillis = sustainMillis;
    }

    public static AlertTracker withDefaults() {
        return new AlertTracker(DEFAULT_SUSTAIN_MILLIS);
    }

    /**
     * Feeds the newest rating.
     *
     * @return a change when a new level has just been confirmed, otherwise empty
     */
    public Optional<AlertChange> update(Health health, long nowMillis) {
        if (health != candidate) {
            candidate = health;
            candidateSince = nowMillis;
        }
        if (candidate != confirmed && nowMillis - candidateSince >= sustainMillis) {
            AlertChange change = new AlertChange(confirmed, candidate);
            confirmed = candidate;
            return Optional.of(change);
        }
        return Optional.empty();
    }

    /** The last confirmed level. */
    public Health confirmed() {
        return confirmed;
    }
}
