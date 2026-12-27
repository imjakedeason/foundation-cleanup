package io.github.imjakedeason.foundation.cleanup.core.cleanup;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pure planning logic for one sweep. It never touches the world, so the same code
 * serves real sweeps, {@code /cleanup preview} and tests.
 *
 * <p>Each entity is checked in this order and counted once, under the first check it meets:
 * category selected, type not excluded, old enough (items only), not protected. Passive animals
 * that pass all of these are then thinned out per chunk: only the animals above
 * {@link CleanupConfig#passiveChunkLimit()} are removed, oldest first.</p>
 */
public final class CleanupPlanner {

    private CleanupPlanner() { }

    public static CleanupPlan plan(Iterable<EntitySnapshot> entities, CleanupConfig config) {
        List<EntitySnapshot> removals = new ArrayList<>();
        Map<ProtectionReason, Integer> kept = new EnumMap<>(ProtectionReason.class);
        int tooYoung = 0;
        int excluded = 0;
        int notSelected = 0;
        int withinLimit = 0;
        Map<ChunkKey, Integer> passivePerChunk = new HashMap<>();
        Map<ChunkKey, List<EntitySnapshot>> passiveCandidates = new HashMap<>();

        for (EntitySnapshot e : entities) {
            if (e.category() == EntityCategory.PASSIVE) {
                passivePerChunk.merge(ChunkKey.of(e), 1, Integer::sum);
            }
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
                } else if (e.category() == EntityCategory.PASSIVE && config.passiveChunkLimit() > 0) {
                    passiveCandidates.computeIfAbsent(ChunkKey.of(e), k -> new ArrayList<>()).add(e);
                } else {
                    removals.add(e);
                }
            }
        }

        for (Map.Entry<ChunkKey, List<EntitySnapshot>> chunk : passiveCandidates.entrySet()) {
            List<EntitySnapshot> candidates = chunk.getValue();
            int excess = passivePerChunk.get(chunk.getKey()) - config.passiveChunkLimit();
            int toRemove = Math.max(0, Math.min(excess, candidates.size()));
            candidates.sort(Comparator.comparingInt(EntitySnapshot::ageTicks).reversed()
                    .thenComparing(EntitySnapshot::id));
            removals.addAll(candidates.subList(0, toRemove));
            withinLimit += candidates.size() - toRemove;
        }
        return new CleanupPlan(removals, kept, tooYoung, excluded, notSelected, withinLimit);
    }

    private record ChunkKey(String world, int x, int z) {
        static ChunkKey of(EntitySnapshot e) {
            return new ChunkKey(e.world(), e.chunkX(), e.chunkZ());
        }
    }
}
