package io.github.imjakedeason.foundation.cleanup.core.cleanup;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pure planning logic for one sweep. It never touches the world, so the same code
 * serves real sweeps, {@code /cleanup preview} and tests.
 *
 * <p>Each entity is checked in this order and counted once, under the first check it meets:
 * category selected, type not excluded, old enough (items only), not protected.</p>
 */
public final class CleanupPlanner {

    private CleanupPlanner() { }

    public static CleanupPlan plan(Iterable<EntitySnapshot> entities, CleanupConfig config) {
        List<EntitySnapshot> removals = new ArrayList<>();
        Map<ProtectionReason, Integer> kept = new EnumMap<>(ProtectionReason.class);
        int tooYoung = 0;
        int excluded = 0;
        int notSelected = 0;

        for (EntitySnapshot e : entities) {
            if (!config.categories().contains(e.category())) {
                notSelected++;
            } else if (config.excludedTypeKeys().contains(e.typeKey())) {
                excluded++;
            } else if (e.category() == EntityCategory.ITEM && e.ageTicks() < config.itemMinAgeTicks()) {
                tooYoung++;
            } else {
                Optional<ProtectionReason> reason = config.protection().check(e);
                if (reason.isPresent()) {
                    kept.merge(reason.get(), 1, Integer::sum);
                } else {
                    removals.add(e);
                }
            }
        }
        return new CleanupPlan(removals, kept, tooYoung, excluded, notSelected);
    }
}
