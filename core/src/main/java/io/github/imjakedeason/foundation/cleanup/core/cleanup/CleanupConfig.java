package io.github.imjakedeason.foundation.cleanup.core.cleanup;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;

import java.util.Objects;
import java.util.Set;

/**
 * What one sweep may remove.
 *
 * @param categories       entity groups that are eligible
 * @param excludedTypeKeys namespaced entity types that are never removed, for example {@code minecraft:villager}
 * @param itemMinAgeTicks  dropped items younger than this are kept
 * @param protection       rules that keep individual entities
 * @param passiveChunkLimit passive animals are only removed from chunks holding more than this many, and
 *                         only the excess; 0 removes every eligible animal
 */
public record CleanupConfig(
        Set<EntityCategory> categories,
        Set<String> excludedTypeKeys,
        int itemMinAgeTicks,
        ProtectionRules protection,
        int passiveChunkLimit) {

    /** 5 minutes at 20 ticks per second. */
    public static final int DEFAULT_ITEM_MIN_AGE_TICKS = 6000;

    public CleanupConfig {
        Objects.requireNonNull(categories, "categories");
        Objects.requireNonNull(excludedTypeKeys, "excludedTypeKeys");
        Objects.requireNonNull(protection, "protection");
        if (itemMinAgeTicks < 0) {
            throw new IllegalArgumentException("itemMinAgeTicks must not be negative: " + itemMinAgeTicks);
        }
        if (passiveChunkLimit < 0) {
            throw new IllegalArgumentException("passiveChunkLimit must not be negative: " + passiveChunkLimit);
        }
        categories = Set.copyOf(categories);
        excludedTypeKeys = Set.copyOf(excludedTypeKeys);
    }

    /** 30 animals per chunk, the usual size of a busy farm. */
    public static final int DEFAULT_PASSIVE_CHUNK_LIMIT = 30;

    /** Same as the full constructor with no chunk limit. */
    public CleanupConfig(Set<EntityCategory> categories, Set<String> excludedTypeKeys,
                         int itemMinAgeTicks, ProtectionRules protection) {
        this(categories, excludedTypeKeys, itemMinAgeTicks, protection, 0);
    }

    /** Dropped items only, as in the default configuration. */
    public static CleanupConfig defaults() {
        return new CleanupConfig(Set.of(EntityCategory.ITEM), Set.of(),
                DEFAULT_ITEM_MIN_AGE_TICKS, ProtectionRules.defaults(), DEFAULT_PASSIVE_CHUNK_LIMIT);
    }

    /** Same settings with a different per-chunk animal limit. */
    public CleanupConfig withPassiveChunkLimit(int limit) {
        return new CleanupConfig(categories, excludedTypeKeys, itemMinAgeTicks, protection, limit);
    }

    /** Same settings with a different category selection, used by manual runs. */
    public CleanupConfig withCategories(Set<EntityCategory> selected) {
        return new CleanupConfig(selected, excludedTypeKeys, itemMinAgeTicks, protection, passiveChunkLimit);
    }
}
