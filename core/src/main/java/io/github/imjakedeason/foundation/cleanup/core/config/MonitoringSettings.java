package io.github.imjakedeason.foundation.cleanup.core.config;

import io.github.imjakedeason.foundation.cleanup.core.monitoring.AlertTracker;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.HealthAssessor;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.HealthThresholds;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.MonitoringHistory;

/**
 * The {@code monitoring} section.
 *
 * @param enabled            whether sampling runs
 * @param historyMinutes     how long samples are kept in memory (one sample per second)
 * @param thresholds         limits for degraded and critical
 * @param alertsEnabled      whether admins are alerted about sustained problems
 * @param alertSustainSeconds how long a level must hold before an alert fires
 */
public record MonitoringSettings(
        boolean enabled,
        int historyMinutes,
        HealthThresholds thresholds,
        boolean alertsEnabled,
        int alertSustainSeconds) {

    public MonitoringHistory newHistory() {
        return new MonitoringHistory(historyMinutes * 60);
    }

    public HealthAssessor newAssessor() {
        return new HealthAssessor(thresholds);
    }

    public AlertTracker newAlertTracker() {
        return new AlertTracker(alertSustainSeconds * 1000L);
    }
}
