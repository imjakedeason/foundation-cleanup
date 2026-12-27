package io.github.imjakedeason.foundation.cleanup.core.service;

import io.github.imjakedeason.foundation.cleanup.core.config.ConfigLoader;
import io.github.imjakedeason.foundation.cleanup.core.config.MonitoringSettings;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.AlertChange;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.Health;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.TickSample;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MonitoringServiceTest {

    private static MonitoringSettings settings(Map<String, Object> monitoring) {
        return ConfigLoader.load(Map.of("monitoring", monitoring)).config().monitoring();
    }

    private static TickSample sample(long second, double mspt) {
        return new TickSample(second * 1000, Math.min(20, 1000 / mspt), mspt, 100, 1000);
    }

    @Test
    void noRatingBeforeEnoughSamples() {
        MonitoringService service = new MonitoringService(settings(Map.of()));
        for (int s = 0; s < 5; s++) {
            service.onSample(sample(s, 20));
        }

        assertEquals(Optional.empty(), service.assessment(5000));
    }

    @Test
    void sustainedSlowTicksRaiseOneAlertThenRecover() {
        MonitoringService service = new MonitoringService(settings(Map.of("alerts", Map.of("sustain-seconds", 10))));
        AlertChange raised = null;
        int raisedAt = -1;
        for (int s = 0; s < 120 && raised == null; s++) {
            raised = service.onSample(sample(s, 80)).orElse(null);
            raisedAt = s;
        }

        assertEquals(Health.CRITICAL, raised.to());
        assertEquals(19, raisedAt, "rated from the 10th sample (second 9), confirmed 10 seconds later");

        java.util.List<AlertChange> later = new java.util.ArrayList<>();
        for (int s2 = raisedAt + 1; s2 < raisedAt + 1 + 600; s2++) {
            service.onSample(sample(s2, 10)).ifPresent(later::add);
        }
        assertTrue(!later.isEmpty(), "performance recovered, so a change is reported");
        AlertChange finalChange = later.get(later.size() - 1);
        assertEquals(Health.HEALTHY, finalChange.to());
        assertTrue(finalChange.isRecovery());
    }

    @Test
    void disabledMonitoringRecordsNothing() {
        MonitoringService service = new MonitoringService(settings(Map.of("enabled", false)));

        assertEquals(Optional.empty(), service.onSample(sample(1, 200)));
        assertEquals(Optional.empty(), service.latest());
    }

    @Test
    void disabledAlertsStillRecordSamples() {
        MonitoringService service = new MonitoringService(settings(Map.of("alerts", Map.of("enabled", false))));
        for (int s = 0; s < 100; s++) {
            assertEquals(Optional.empty(), service.onSample(sample(s, 90)));
        }

        assertEquals(99_000L, service.latest().orElseThrow().timestampMillis());
        assertEquals(Health.CRITICAL, service.assessment(99_000).orElseThrow().health());
    }
}
