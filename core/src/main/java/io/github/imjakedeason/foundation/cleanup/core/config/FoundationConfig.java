package io.github.imjakedeason.foundation.cleanup.core.config;

import io.github.imjakedeason.foundation.cleanup.core.cleanup.ProtectionRules;

/**
 * The whole validated configuration.
 *
 * @param version     the {@code config-version} that was read
 * @param cleanup     sweep settings
 * @param protection  rules that keep individual entities
 * @param diagnosticsEnabled whether read-only diagnostics are available
 * @param monitoring  performance monitoring settings
 */
public record FoundationConfig(
        int version,
        CleanupSettings cleanup,
        ProtectionRules protection,
        boolean diagnosticsEnabled,
        MonitoringSettings monitoring) {

    public static FoundationConfig defaults() {
        return ConfigLoader.load(null).config();
    }
}
