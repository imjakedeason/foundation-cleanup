package io.github.imjakedeason.foundation.cleanup.core.config;

import io.github.imjakedeason.foundation.cleanup.core.cleanup.CleanupConfig;
import io.github.imjakedeason.foundation.cleanup.core.cleanup.ProtectionRules;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.HealthThresholds;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Builds a {@link FoundationConfig} from a parsed config tree. Never throws on bad values. */
public final class ConfigLoader {

    /** Version written by this build. Future versions add one migration step each. */
    public static final int CURRENT_VERSION = 1;

    /** The config and every problem found while reading it. */
    public record LoadResult(FoundationConfig config, List<ConfigIssue> issues) { }

    private ConfigLoader() { }

    /** @param root the parsed top-level map, or {@code null} for an empty config */
    public static LoadResult load(Map<?, ?> root) {
        List<ConfigIssue> issues = new ArrayList<>();
        ConfigReader reader = new ConfigReader(root, issues);

        int version = reader.integer("config-version", CURRENT_VERSION, 1, Integer.MAX_VALUE);
        if (version > CURRENT_VERSION) {
            reader.report("config-version", "version " + version + " is newer than this build supports ("
                    + CURRENT_VERSION + "); reading it anyway");
        }

        CleanupSettings cleanup = readCleanup(reader.section("cleanup"));
        ProtectionRules protection = readProtection(reader.section("protection"));
        boolean diagnostics = reader.section("diagnostics").bool("enabled", true);
        MonitoringSettings monitoring = readMonitoring(reader.section("monitoring"));

        return new LoadResult(new FoundationConfig(version, cleanup, protection, diagnostics, monitoring), issues);
    }

    private static CleanupSettings readCleanup(ConfigReader r) {
        int interval = r.integer("interval-seconds", 300, 5, 86_400);

        List<Integer> warnings = new ArrayList<>();
        for (int w : new LinkedHashSet<>(r.integers("warnings-seconds", List.of(30, 10), 1, 86_400))) {
            if (w < interval) {
                warnings.add(w);
            } else {
                r.report("warnings-seconds", w + " must be smaller than interval-seconds (" + interval + "); ignored");
            }
        }

        return new CleanupSettings(
                r.bool("enabled", true),
                interval,
                warnings,
                r.bool("dry-run", false),
                readCategories(r),
                readTypes(r),
                r.integer("item-min-age-seconds", 300, 0, 86_400),
                r.integer("tick-budget-ms", 5, 1, 50),
                r.integer("passive-chunk-limit", CleanupConfig.DEFAULT_PASSIVE_CHUNK_LIMIT, 0, 1000));
    }

    private static Set<EntityCategory> readCategories(ConfigReader r) {
        Set<EntityCategory> result = EnumSet.noneOf(EntityCategory.class);
        for (String name : r.strings("categories", List.of("items"))) {
            switch (name.toLowerCase(Locale.ROOT)) {
                case "items" -> result.add(EntityCategory.ITEM);
                case "xp" -> result.add(EntityCategory.XP_ORB);
                case "hostile" -> result.add(EntityCategory.HOSTILE);
                case "passive" -> result.add(EntityCategory.PASSIVE);
                case "other" -> result.add(EntityCategory.OTHER);
                default -> r.report("categories", "unknown category \"" + name
                        + "\"; use items, xp, hostile, passive or other");
            }
        }
        return result;
    }

    private static Set<String> readTypes(ConfigReader r) {
        Set<String> result = new LinkedHashSet<>();
        for (String type : r.strings("excluded-types", List.of())) {
            String key = type.trim().toLowerCase(Locale.ROOT);
            if (!key.isEmpty()) {
                result.add(key.contains(":") ? key : "minecraft:" + key);
            }
        }
        return result;
    }

    private static ProtectionRules readProtection(ConfigReader r) {
        return new ProtectionRules(
                r.integer("player-drop-grace-seconds", 30, 0, 3_600) * CleanupSettings.TICKS_PER_SECOND,
                r.bool("named", true),
                r.bool("tamed", true),
                r.bool("leashed", true),
                r.bool("ridden", true),
                r.bool("carrying-items", true));
    }

    private static MonitoringSettings readMonitoring(ConfigReader r) {
        ConfigReader health = r.section("health");
        double avgDegraded = health.number("avg-degraded-mspt", 40, 1, 1_000);
        double avgCritical = health.number("avg-critical-mspt", 50, 1, 1_000);
        if (avgDegraded >= avgCritical) {
            health.report("avg-degraded-mspt", "must be lower than avg-critical-mspt; using defaults 40 and 50");
            avgDegraded = 40;
            avgCritical = 50;
        }
        double p95Degraded = health.number("p95-degraded-mspt", 50, 1, 1_000);
        double p95Critical = health.number("p95-critical-mspt", 100, 1, 1_000);
        if (p95Degraded >= p95Critical) {
            health.report("p95-degraded-mspt", "must be lower than p95-critical-mspt; using defaults 50 and 100");
            p95Degraded = 50;
            p95Critical = 100;
        }
        HealthThresholds thresholds = new HealthThresholds(avgDegraded, avgCritical, p95Degraded, p95Critical,
                health.integer("min-samples", 10, 1, 3_600));

        ConfigReader alerts = r.section("alerts");
        return new MonitoringSettings(
                r.bool("enabled", true),
                r.integer("history-minutes", 60, 1, 1_440),
                thresholds,
                alerts.bool("enabled", true),
                alerts.integer("sustain-seconds", 60, 0, 3_600));
    }
}
