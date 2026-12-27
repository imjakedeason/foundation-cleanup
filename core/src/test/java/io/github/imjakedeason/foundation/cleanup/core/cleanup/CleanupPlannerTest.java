package io.github.imjakedeason.foundation.cleanup.core.cleanup;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;
import io.github.imjakedeason.foundation.cleanup.core.entity.Traits;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CleanupPlannerTest {

    private static final int OLD = CleanupConfig.DEFAULT_ITEM_MIN_AGE_TICKS + 1;

    private static EntitySnapshot item(int age, Traits traits) {
        return new EntitySnapshot(UUID.randomUUID(), "minecraft:item", EntityCategory.ITEM, "world", 0, 0, age, traits);
    }

    private static EntitySnapshot mob(String type, EntityCategory category, Traits traits) {
        return new EntitySnapshot(UUID.randomUUID(), type, category, "world", 0, 0, 100, traits);
    }

    @Test
    void oldItemsAreRemovedAndYoungOnesKept() {
        EntitySnapshot old = item(OLD, Traits.NONE);
        EntitySnapshot young = item(10, Traits.NONE);

        CleanupPlan plan = CleanupPlanner.plan(List.of(old, young), CleanupConfig.defaults());

        assertEquals(List.of(old), plan.toRemove());
        assertEquals(1, plan.tooYoung());
    }

    @Test
    void unselectedCategoriesAreIgnored() {
        EntitySnapshot zombie = mob("minecraft:zombie", EntityCategory.HOSTILE, Traits.NONE);

        CleanupPlan plan = CleanupPlanner.plan(List.of(zombie), CleanupConfig.defaults());

        assertTrue(plan.isEmpty());
        assertEquals(1, plan.notSelected());
    }

    @Test
    void manualRunCanSelectOtherCategories() {
        EntitySnapshot zombie = mob("minecraft:zombie", EntityCategory.HOSTILE, Traits.NONE);
        CleanupConfig config = CleanupConfig.defaults().withCategories(Set.of(EntityCategory.HOSTILE));

        CleanupPlan plan = CleanupPlanner.plan(List.of(zombie), config);

        assertEquals(List.of(zombie), plan.toRemove());
    }

    @Test
    void mobAgeDoesNotMatterOnlyItemsHaveMinimumAge() {
        EntitySnapshot youngMob = mob("minecraft:zombie", EntityCategory.HOSTILE, Traits.NONE);
        CleanupConfig config = CleanupConfig.defaults().withCategories(Set.of(EntityCategory.HOSTILE));

        assertEquals(1, CleanupPlanner.plan(List.of(youngMob), config).toRemove().size());
    }

    @Test
    void excludedTypesAreKept() {
        CleanupConfig config = new CleanupConfig(Set.of(EntityCategory.PASSIVE), Set.of("minecraft:villager"),
                CleanupConfig.DEFAULT_ITEM_MIN_AGE_TICKS, ProtectionRules.defaults());
        EntitySnapshot villager = mob("minecraft:villager", EntityCategory.PASSIVE, Traits.NONE);
        EntitySnapshot cow = mob("minecraft:cow", EntityCategory.PASSIVE, Traits.NONE);

        CleanupPlan plan = CleanupPlanner.plan(List.of(villager, cow), config);

        assertEquals(List.of(cow), plan.toRemove());
        assertEquals(1, plan.excludedByType());
    }

    @Test
    void protectedEntitiesAreKeptWithReasonCounts() {
        CleanupConfig config = CleanupConfig.defaults()
                .withCategories(Set.of(EntityCategory.PASSIVE)).withPassiveChunkLimit(0);
        EntitySnapshot pet = mob("minecraft:wolf", EntityCategory.PASSIVE,
                new Traits(false, true, false, false, false, false));
        EntitySnapshot named = mob("minecraft:cow", EntityCategory.PASSIVE,
                new Traits(true, false, false, false, false, false));
        EntitySnapshot plain = mob("minecraft:cow", EntityCategory.PASSIVE, Traits.NONE);

        CleanupPlan plan = CleanupPlanner.plan(List.of(pet, named, plain), config);

        assertEquals(List.of(plain), plan.toRemove());
        assertEquals(Map.of(ProtectionReason.TAMED, 1, ProtectionReason.NAMED, 1), plan.protectedCounts());
        assertEquals(2, plan.totalProtected());
    }

    @Test
    void playerDropsAreKeptEvenWhenOldEnoughForItemRule() {
        CleanupConfig config = new CleanupConfig(Set.of(EntityCategory.ITEM), Set.of(), 0,
                new ProtectionRules(600, true, true, true, true, true));
        EntitySnapshot fresh = item(100, Traits.NONE.withPlayerDropped(true));
        EntitySnapshot settled = item(700, Traits.NONE.withPlayerDropped(true));

        CleanupPlan plan = CleanupPlanner.plan(List.of(fresh, settled), config);

        assertEquals(List.of(settled), plan.toRemove());
        assertEquals(Map.of(ProtectionReason.PLAYER_DROP_GRACE, 1), plan.protectedCounts());
    }

    @Test
    void everyEntityIsCountedExactlyOnce() {
        CleanupConfig config = CleanupConfig.defaults();
        List<EntitySnapshot> all = List.of(
                item(OLD, Traits.NONE),
                item(5, Traits.NONE),
                item(OLD, new Traits(true, false, false, false, false, false)),
                mob("minecraft:zombie", EntityCategory.HOSTILE, Traits.NONE));

        CleanupPlan plan = CleanupPlanner.plan(all, config);

        int accounted = plan.toRemove().size() + plan.totalProtected()
                + plan.tooYoung() + plan.excludedByType() + plan.notSelected();
        assertEquals(all.size(), accounted);
    }

    @Test
    void removalsAreSummarisedByTypeAndCombinable() {
        CleanupPlan a = CleanupPlanner.plan(List.of(item(OLD, Traits.NONE), item(OLD, Traits.NONE)), CleanupConfig.defaults());
        CleanupPlan b = CleanupPlanner.plan(List.of(item(OLD, Traits.NONE), item(1, Traits.NONE)), CleanupConfig.defaults());

        CleanupPlan both = CleanupPlan.combine(List.of(a, b));

        assertEquals(Map.of("minecraft:item", 3), both.removalsByType());
        assertEquals(1, both.tooYoung());
        assertEquals(3, both.idsToRemove().size());
    }

    private static EntitySnapshot animal(int chunkX, int age) {
        return new EntitySnapshot(UUID.randomUUID(), "minecraft:cow", EntityCategory.PASSIVE, "world",
                chunkX, 0, age, Traits.NONE);
    }

    private static CleanupConfig animalsWithLimit(int limit) {
        return CleanupConfig.defaults().withCategories(Set.of(EntityCategory.PASSIVE)).withPassiveChunkLimit(limit);
    }

    @Test
    void animalsInAChunkWithinTheLimitAreKept() {
        List<EntitySnapshot> herd = List.of(animal(0, 1), animal(0, 2), animal(0, 3));

        CleanupPlan plan = CleanupPlanner.plan(herd, animalsWithLimit(3));

        assertTrue(plan.isEmpty());
        assertEquals(3, plan.withinLimit());
    }

    @Test
    void onlyTheExcessIsRemovedOldestFirst() {
        EntitySnapshot oldest = animal(0, 500);
        EntitySnapshot older = animal(0, 400);
        EntitySnapshot young1 = animal(0, 10);
        EntitySnapshot young2 = animal(0, 20);

        CleanupPlan plan = CleanupPlanner.plan(List.of(young1, oldest, young2, older), animalsWithLimit(2));

        assertEquals(Set.copyOf(List.of(oldest, older)), Set.copyOf(plan.toRemove()));
        assertEquals(2, plan.withinLimit());
    }

    @Test
    void eachChunkIsJudgedOnItsOwn() {
        List<EntitySnapshot> crowded = List.of(animal(0, 1), animal(0, 2), animal(0, 3));
        EntitySnapshot lonely = animal(5, 1);
        List<EntitySnapshot> all = new java.util.ArrayList<>(crowded);
        all.add(lonely);

        CleanupPlan plan = CleanupPlanner.plan(all, animalsWithLimit(2));

        assertEquals(1, plan.toRemove().size());
        assertTrue(!plan.toRemove().contains(lonely));
    }

    @Test
    void protectedAnimalsStillCountTowardsTheChunk() {
        EntitySnapshot pet = new EntitySnapshot(UUID.randomUUID(), "minecraft:wolf", EntityCategory.PASSIVE, "world",
                0, 0, 100, new Traits(false, true, false, false, false, false));
        EntitySnapshot cow1 = animal(0, 1);
        EntitySnapshot cow2 = animal(0, 2);

        CleanupPlan plan = CleanupPlanner.plan(List.of(pet, cow1, cow2), animalsWithLimit(2));

        assertEquals(1, plan.toRemove().size());
        assertEquals(1, plan.withinLimit());
        assertEquals(1, plan.totalProtected());
    }

    @Test
    void limitZeroRemovesEveryEligibleAnimal() {
        CleanupPlan plan = CleanupPlanner.plan(List.of(animal(0, 1), animal(0, 2)), animalsWithLimit(0));

        assertEquals(2, plan.toRemove().size());
        assertEquals(0, plan.withinLimit());
    }
}
