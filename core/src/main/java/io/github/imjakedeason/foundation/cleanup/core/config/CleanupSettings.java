package io.github.imjakedeason.foundation.cleanup.core.config;

import io.github.imjakedeason.foundation.cleanup.core.cleanup.CleanupConfig;
import io.github.imjakedeason.foundation.cleanup.core.cleanup.ProtectionRules;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.schedule.SweepScheduler;

import java.util.List;
import java.util.Set;

/**
 * The {@code cleanup} section, in the units admins write (seconds, milliseconds).
 *
 * @param enabled           whether scheduled sweeps run
 * @param intervalSeconds   time between sweeps
 * @param warningSeconds    warn this many seconds before a sweep; each below the interval
 * @param dryRun            plan and log sweeps without removing anything
 * @param categories        entity groups a sweep may remove
 * @param excludedTypes     namespaced entity types that are never removed
 * @param itemMinAgeSeconds dropped items younger than this are kept
 * @param tickBudgetMillis  most time one tick may spend removing entities
 * @param passiveChunkLimit animals are only removed from chunks holding more than this many; 0 means no limit
 */
public record CleanupSettings(
        boolean enabled,
        int intervalSeconds,
        List<Integer> warningSeconds,
        boolean dryRun,
        Set<EntityCategory> categories,
        Set<String> excludedTypes,
        int itemMinAgeSeconds,
        int tickBudgetMillis,
        int passiveChunkLimit) {

    public static final int TICKS_PER_SECOND = 20;

    public CleanupSettings {
        if (intervalSeconds <= 0) {
            throw new IllegalArgumentException("intervalSeconds must be positive: " + intervalSeconds);
        }
        for (int w : warningSeconds) {
            if (w <= 0 || w >= intervalSeconds) {
                throw new IllegalArgumentException("warning must be between 1 and " + (intervalSeconds - 1) + ": " + w);
            }
        }
        if (itemMinAgeSeconds < 0 || tickBudgetMillis <= 0) {
            throw new IllegalArgumentException("itemMinAgeSeconds must be 0 or more and tickBudgetMillis positive");
        }
        warningSeconds = List.copyOf(warningSeconds);
        categories = Set.copyOf(categories);
        excludedTypes = Set.copyOf(excludedTypes);
    }

    public SweepScheduler newScheduler() {
        return new SweepScheduler(intervalSeconds * TICKS_PER_SECOND,
                warningSeconds.stream().map(s -> s * TICKS_PER_SECOND).toList());
    }

    public CleanupConfig toCleanupConfig(ProtectionRules protection) {
        return new CleanupConfig(categories, excludedTypes, itemMinAgeSeconds * TICKS_PER_SECOND, protection, passiveChunkLimit);
    }

    public long tickBudgetNanos() {
        return tickBudgetMillis * 1_000_000L;
    }
}
