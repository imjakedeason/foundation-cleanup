package io.github.imjakedeason.foundation.cleanup.core.entity;

import java.util.Objects;
import java.util.UUID;

/**
 * Immutable, platform-independent view of one entity at one moment.
 *
 * @param id       stable entity id
 * @param typeKey  namespaced entity type, for example {@code minecraft:item}
 * @param category coarse group used by cleanup rules
 * @param world    world name
 * @param chunkX   chunk x coordinate
 * @param chunkZ   chunk z coordinate
 * @param ageTicks ticks since the entity spawned; never negative
 * @param traits   removal-relevant facts
 */
public record EntitySnapshot(
        UUID id,
        String typeKey,
        EntityCategory category,
        String world,
        int chunkX,
        int chunkZ,
        int ageTicks,
        Traits traits) {

    public EntitySnapshot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(typeKey, "typeKey");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(traits, "traits");
        if (ageTicks < 0) {
            throw new IllegalArgumentException("ageTicks must not be negative: " + ageTicks);
        }
    }
}
