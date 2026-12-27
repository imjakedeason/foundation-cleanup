package io.github.imjakedeason.foundation.cleanup.core.config;

import io.github.imjakedeason.foundation.cleanup.core.cleanup.CleanupConfig;
import io.github.imjakedeason.foundation.cleanup.core.config.ConfigLoader.LoadResult;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigLoaderTest {

    private static List<String> paths(LoadResult result) {
        return result.issues().stream().map(ConfigIssue::path).sorted().toList();
    }

    @Test
    void emptyConfigGivesDefaultsWithoutIssues() {
        LoadResult result = ConfigLoader.load(Map.of());
        FoundationConfig c = result.config();

        assertEquals(List.of(), result.issues());
        assertTrue(c.cleanup().enabled());
        assertEquals(300, c.cleanup().intervalSeconds());
        assertEquals(List.of(30, 10), c.cleanup().warningSeconds());
        assertEquals(Set.of(EntityCategory.ITEM), c.cleanup().categories());
        assertEquals(5, c.cleanup().tickBudgetMillis());
        assertEquals(30, c.cleanup().passiveChunkLimit());
        assertEquals(600, c.protection().playerDropGraceTicks());
        assertTrue(c.diagnosticsEnabled());
        assertEquals(60, c.monitoring().historyMinutes());
    }

    @Test
    void nullRootIsTreatedAsEmpty() {
        assertEquals(List.of(), ConfigLoader.load(null).issues());
        assertEquals(1, FoundationConfig.defaults().version());
    }

    @Test
    void readsValuesFromAllSections() {
        Map<String, Object> root = Map.of(
                "config-version", 1,
                "cleanup", Map.of(
                        "enabled", false,
                        "interval-seconds", 600,
                        "warnings-seconds", List.of(60, 15),
                        "dry-run", true,
                        "categories", List.of("items", "XP", "hostile"),
                        "excluded-types", List.of("Villager", "minecraft:iron_golem"),
                        "item-min-age-seconds", 120,
                        "tick-budget-ms", 2),
                "protection", Map.of("player-drop-grace-seconds", 10, "named", false),
                "diagnostics", Map.of("enabled", false),
                "monitoring", Map.of(
                        "history-minutes", 30,
                        "health", Map.of("avg-degraded-mspt", 30, "avg-critical-mspt", 45),
                        "alerts", Map.of("enabled", false, "sustain-seconds", 20)));

        LoadResult result = ConfigLoader.load(root);
        FoundationConfig c = result.config();

        assertEquals(List.of(), result.issues());
        assertEquals(false, c.cleanup().enabled());
        assertEquals(600, c.cleanup().intervalSeconds());
        assertEquals(List.of(60, 15), c.cleanup().warningSeconds());
        assertTrue(c.cleanup().dryRun());
        assertEquals(Set.of(EntityCategory.ITEM, EntityCategory.XP_ORB, EntityCategory.HOSTILE), c.cleanup().categories());
        assertEquals(Set.of("minecraft:villager", "minecraft:iron_golem"), c.cleanup().excludedTypes());
        assertEquals(200, c.protection().playerDropGraceTicks());
        assertEquals(false, c.protection().protectNamed());
        assertEquals(false, c.diagnosticsEnabled());
        assertEquals(30.0, c.monitoring().thresholds().avgDegradedMspt());
        assertEquals(false, c.monitoring().alertsEnabled());
    }

    @Test
    void badValuesAreReportedByPathAndFallBack() {
        Map<String, Object> root = Map.of(
                "cleanup", Map.of(
                        "interval-seconds", "often",
                        "enabled", "yes",
                        "tick-budget-ms", 5000,
                        "item-min-age-seconds", 1.5),
                "monitoring", Map.of("history-minutes", -3));

        LoadResult result = ConfigLoader.load(root);
        FoundationConfig c = result.config();

        assertEquals(List.of("cleanup.enabled", "cleanup.interval-seconds", "cleanup.item-min-age-seconds",
                "cleanup.tick-budget-ms", "monitoring.history-minutes"), paths(result));
        assertEquals(300, c.cleanup().intervalSeconds());
        assertTrue(c.cleanup().enabled());
        assertEquals(5, c.cleanup().tickBudgetMillis());
        assertEquals(300, c.cleanup().itemMinAgeSeconds());
        assertEquals(60, c.monitoring().historyMinutes());
    }

    @Test
    void wrongShapeOfSectionIsReported() {
        LoadResult result = ConfigLoader.load(Map.of("cleanup", "oops", "protection", List.of(1)));

        assertEquals(List.of("cleanup", "protection"), paths(result));
        assertEquals(300, result.config().cleanup().intervalSeconds());
    }

    @Test
    void warningsNotBelowIntervalAreDroppedWithAnIssue() {
        Map<String, Object> root = Map.of("cleanup", Map.of(
                "interval-seconds", 20, "warnings-seconds", List.of(30, 10, 10)));

        LoadResult result = ConfigLoader.load(root);

        assertEquals(List.of(10), result.config().cleanup().warningSeconds());
        assertEquals(List.of("cleanup.warnings-seconds"), paths(result));
    }

    @Test
    void unknownCategoryAndMixedListEntriesAreReported() {
        Map<String, Object> root = Map.of("cleanup", Map.of(
                "categories", List.of("items", "pets", 5),
                "excluded-types", List.of("minecraft:cow", false)));

        LoadResult result = ConfigLoader.load(root);

        assertEquals(Set.of(EntityCategory.ITEM), result.config().cleanup().categories());
        assertEquals(Set.of("minecraft:cow"), result.config().cleanup().excludedTypes());
        assertEquals(List.of("cleanup.categories", "cleanup.categories[2]", "cleanup.excluded-types[1]"), paths(result));
    }

    @Test
    void invertedHealthThresholdsFallBackToDefaults() {
        Map<String, Object> root = Map.of("monitoring", Map.of("health",
                Map.of("avg-degraded-mspt", 60, "avg-critical-mspt", 50)));

        LoadResult result = ConfigLoader.load(root);

        assertEquals(40.0, result.config().monitoring().thresholds().avgDegradedMspt());
        assertEquals(50.0, result.config().monitoring().thresholds().avgCriticalMspt());
        assertEquals(List.of("monitoring.health.avg-degraded-mspt"), paths(result));
    }

    @Test
    void newerConfigVersionIsReportedButStillRead() {
        LoadResult result = ConfigLoader.load(Map.of("config-version", 7));

        assertEquals(7, result.config().version());
        assertEquals(List.of("config-version"), paths(result));
    }

    @Test
    void settingsBuildTheRuntimeObjects() {
        FoundationConfig c = FoundationConfig.defaults();

        assertEquals(6000, c.cleanup().newScheduler().intervalTicks());
        assertEquals(List.of(600, 200), c.cleanup().newScheduler().warningTicks());
        assertEquals(6000, c.cleanup().toCleanupConfig(c.protection()).itemMinAgeTicks());
        assertEquals(5_000_000L, c.cleanup().tickBudgetNanos());
        assertEquals(0, c.monitoring().newHistory().size());
        assertEquals(CleanupConfig.defaults().categories(), c.cleanup().toCleanupConfig(c.protection()).categories());
    }
}
