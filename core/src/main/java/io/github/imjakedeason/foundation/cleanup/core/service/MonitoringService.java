package io.github.imjakedeason.foundation.cleanup.core.service;

import io.github.imjakedeason.foundation.cleanup.core.config.MonitoringSettings;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.AlertChange;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.AlertTracker;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.HealthAssessor;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.HealthAssessor.Assessment;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.MonitoringHistory;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.MonitoringStats;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.TickSample;

import java.util.Optional;

/** Collects samples, rates health over the last 5 minutes and reports confirmed changes. */
public final class MonitoringService {

    /** Window used for the health rating. */
    public static final long HEALTH_WINDOW_MILLIS = 5 * 60_000L;

    private final MonitoringSettings settings;
    private final MonitoringHistory history;
    private final HealthAssessor assessor;
    private final AlertTracker alerts;

    public MonitoringService(MonitoringSettings settings) {
        this.settings = settings;
        this.history = settings.newHistory();
        this.assessor = settings.newAssessor();
        this.alerts = settings.newAlertTracker();
    }

    public boolean isEnabled() {
        return settings.enabled();
    }

    /**
     * Records a reading, normally once per second.
     *
     * @return a change when an alert level has just been confirmed
     */
    public Optional<AlertChange> onSample(TickSample sample) {
        if (!settings.enabled()) {
            return Optional.empty();
        }
        history.add(sample);
        if (!settings.alertsEnabled()) {
            return Optional.empty();
        }
        return assessment(sample.timestampMillis())
                .flatMap(a -> alerts.update(a.health(), sample.timestampMillis()));
    }

    /** Health over the last 5 minutes, or empty while there are too few samples. */
    public Optional<Assessment> assessment(long nowMillis) {
        return stats(nowMillis, HEALTH_WINDOW_MILLIS).flatMap(assessor::assess);
    }

    public Optional<MonitoringStats> stats(long nowMillis, long windowMillis) {
        return history.statsSince(nowMillis - windowMillis);
    }

    public Optional<TickSample> latest() {
        var all = history.snapshot();
        return all.isEmpty() ? Optional.empty() : Optional.of(all.get(all.size() - 1));
    }
}
