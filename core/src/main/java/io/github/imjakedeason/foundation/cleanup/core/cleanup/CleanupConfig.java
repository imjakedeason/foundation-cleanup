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
 */
public record CleanupConfig(
        Set<EntityCategory> categories,
        Set<String> excludedTypeKeys,
        int itemMinAgeTicks,
        ProtectionRules protection) {

    /** 5 minutes at 20 ticks per second. */
    public static final int DEFAULT_ITEM_MIN_AGE_TICKS = 6000;

    public CleanupConfig {
        Objects.requireNonNull(categories, "categories");
        Objects.requireNonNull(excludedTypeKeys, "excludedTypeKeys");
        Objects.requireNonNull(protection, "protection");
        if (itemMinAgeTicks < 0) {
            throw new IllegalArgumentException("itemMinAgeTicks must not be negative: " + itemMinAgeTicks);
        }
        categories = Set.copyOf(categories);
        excludedTypeKeys = Set.copyOf(excludedTypeKeys);
    }

    /** Dropped items only, as in the default configuration. */
    public static CleanupConfig defaults() {
        return new CleanupConfig(Set.of(EntityCategory.ITEM), Set.of(),
                DEFAULT_ITEM_MIN_AGE_TICKS, ProtectionRules.defaults());
    }

    /** Same settings with a different category selection, used by manual runs. */
    public CleanupConfig withCategories(Set<EntityCategory> selected) {
        return new CleanupConfig(selected, excludedTypeKeys, itemMinAgeTicks, protection);
    }
}
