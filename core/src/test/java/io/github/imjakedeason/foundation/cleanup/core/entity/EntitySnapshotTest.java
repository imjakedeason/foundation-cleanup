package io.github.imjakedeason.foundation.cleanup.core.entity;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;

class EntitySnapshotTest {

    @Test
    void negativeAgeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new EntitySnapshot(
                UUID.randomUUID(), "minecraft:item", EntityCategory.ITEM, "world", 0, 0, -1, Traits.NONE));
    }

    @Test
    void nullFieldsAreRejected() {
        assertThrows(NullPointerException.class, () -> new EntitySnapshot(
                null, "minecraft:item", EntityCategory.ITEM, "world", 0, 0, 0, Traits.NONE));
        assertThrows(NullPointerException.class, () -> new EntitySnapshot(
                UUID.randomUUID(), "minecraft:item", null, "world", 0, 0, 0, Traits.NONE));
    }
}
