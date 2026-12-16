package io.github.imjakedeason.foundation.cleanup.core.cleanup;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;

import java.util.Collection;
import java.util.EnumMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * The outcome of planning one sweep: what would be removed and why everything else stays.
 * A preview prints this; a real sweep removes {@link #toRemove()}.
 *
 * @param toRemove          entities selected for removal
 * @param protectedCounts   how many matching entities were kept, per protection reason
 * @param tooYoung          matching items kept because they are younger than the minimum age
 * @param excludedByType    matching entities kept because their type is excluded
 * @param notSelected       entities ignored because their category was not selected
 */
public record CleanupPlan(
        List<EntitySnapshot> toRemove,
        Map<ProtectionReason, Integer> protectedCounts,
        int tooYoung,
        int excludedByType,
        int notSelected) {

    public CleanupPlan {
        toRemove = List.copyOf(toRemove);
        protectedCounts = Map.copyOf(protectedCounts);
    }

    public List<UUID> idsToRemove() {
        return toRemove.stream().map(EntitySnapshot::id).toList();
    }

    public int totalProtected() {
        return protectedCounts.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** Removal counts per entity type, sorted by type key, for logs and previews. */
    public Map<String, Integer> removalsByType() {
        Map<String, Integer> counts = new TreeMap<>();
        for (EntitySnapshot e : toRemove) {
            counts.merge(e.typeKey(), 1, Integer::sum);
        }
        return counts;
    }

    public boolean isEmpty() {
        return toRemove.isEmpty();
    }

    /** Merges plans from several worlds into one summary. */
    public static CleanupPlan combine(Collection<CleanupPlan> plans) {
        List<EntitySnapshot> removals = new ArrayList<>();
        Map<ProtectionReason, Integer> protectedTotals = new EnumMap<>(ProtectionReason.class);
        int young = 0;
        int excluded = 0;
        int ignored = 0;
        for (CleanupPlan p : plans) {
            removals.addAll(p.toRemove());
            p.protectedCounts().forEach((reason, n) -> protectedTotals.merge(reason, n, Integer::sum));
            young += p.tooYoung();
            excluded += p.excludedByType();
            ignored += p.notSelected();
        }
        return new CleanupPlan(removals, protectedTotals, young, excluded, ignored);
    }
}
