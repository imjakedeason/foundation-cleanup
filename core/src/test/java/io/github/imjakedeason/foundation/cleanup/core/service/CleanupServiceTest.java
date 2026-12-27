package io.github.imjakedeason.foundation.cleanup.core.service;

import io.github.imjakedeason.foundation.cleanup.core.config.ConfigLoader;
import io.github.imjakedeason.foundation.cleanup.core.config.FoundationConfig;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;
import io.github.imjakedeason.foundation.cleanup.core.entity.Traits;
import io.github.imjakedeason.foundation.cleanup.core.message.Messages;
import io.github.imjakedeason.foundation.cleanup.core.port.Clock;
import io.github.imjakedeason.foundation.cleanup.core.port.Messenger;
import io.github.imjakedeason.foundation.cleanup.core.port.WorldView;
import io.github.imjakedeason.foundation.cleanup.core.service.CleanupService.WorldPlan;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CleanupServiceTest {

    private static final long MS = 1_000_000L;

    private static final class FakeClock implements Clock {
        long now;

        @Override
        public long nanoTime() {
            return now;
        }

        @Override
        public long currentTimeMillis() {
            return now / MS;
        }
    }

    private static final class FakeWorld implements WorldView {
        final String name;
        final FakeClock clock;
        final List<EntitySnapshot> entities;
        int removeCalls;

        FakeWorld(String name, FakeClock clock, List<EntitySnapshot> entities) {
            this.name = name;
            this.clock = clock;
            this.entities = new ArrayList<>(entities);
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public List<EntitySnapshot> snapshotEntities() {
            return List.copyOf(entities);
        }

        @Override
        public int remove(Collection<UUID> ids) {
            removeCalls++;
            clock.now += MS;
            int before = entities.size();
            entities.removeIf(e -> ids.contains(e.id()));
            return before - entities.size();
        }
    }

    private static final class RecordingMessenger implements Messenger {
        final List<String> broadcasts = new ArrayList<>();

        @Override
        public void broadcast(String message) {
            broadcasts.add(message);
        }

        @Override
        public void log(LogLevel level, String message) { }

        boolean saw(String fragment) {
            return broadcasts.stream().anyMatch(m -> m.replaceAll("<[^>]*>", "").contains(fragment));
        }
    }

    private static List<EntitySnapshot> items(String world, int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> new EntitySnapshot(UUID.randomUUID(), "minecraft:item", EntityCategory.ITEM,
                        world, 0, 0, 10_000, Traits.NONE))
                .toList();
    }

    private static FoundationConfig config(Map<String, Object> cleanup) {
        Map<String, Object> merged = new java.util.HashMap<>(Map.of("item-min-age-seconds", 0));
        merged.putAll(cleanup);
        return ConfigLoader.load(Map.of("cleanup", merged)).config();
    }

    private final FakeClock clock = new FakeClock();
    private final RecordingMessenger messenger = new RecordingMessenger();

    private CleanupService service(FoundationConfig config, FakeWorld... worlds) {
        return new CleanupService(() -> List.of(worlds), messenger, clock, config, Messages.defaults());
    }

    private void tick(CleanupService service, int times) {
        for (int i = 0; i < times; i++) {
            service.tick();
        }
    }

    @Test
    void scheduledSweepWarnsThenRemovesAndReports() {
        FakeWorld world = new FakeWorld("world", clock, items("world", 5));
        CleanupService service = service(config(Map.of("interval-seconds", 5, "warnings-seconds", List.of(3, 1))), world);

        tick(service, 40);
        assertTrue(messenger.saw("Cleanup in 3 seconds"));
        assertEquals(5, world.entities.size());

        tick(service, 60);
        assertTrue(service.isSweeping());
        assertEquals(5, world.entities.size(), "removal starts on the tick after the sweep is planned");
        assertTrue(messenger.saw("Cleanup in 1 seconds"));

        tick(service, 1);
        assertEquals(0, world.entities.size());
        assertTrue(messenger.saw("Cleanup removed 5 entities."));
        assertEquals(new CleanupService.SweepSummary(5, 0, false), service.lastSummary().orElseThrow());
        assertTrue(!service.isSweeping());
    }

    @Test
    void largeSweepIsSpreadOverSeveralTicks() {
        FakeWorld world = new FakeWorld("world", clock, items("world", 120));
        CleanupService service = service(config(Map.of("interval-seconds", 5, "tick-budget-ms", 1)), world);

        tick(service, 100);
        assertTrue(service.isSweeping());

        tick(service, 1);
        assertEquals(70, world.entities.size());
        tick(service, 1);
        assertEquals(20, world.entities.size());
        tick(service, 1);
        assertEquals(0, world.entities.size());
        assertTrue(messenger.saw("Cleanup removed 120 entities."));
    }

    @Test
    void dryRunReportsButRemovesNothing() {
        FakeWorld world = new FakeWorld("world", clock, items("world", 4));
        CleanupService service = service(config(Map.of("interval-seconds", 5, "dry-run", true)), world);

        tick(service, 110);

        assertEquals(4, world.entities.size());
        assertTrue(messenger.saw("Dry run: 4 entities would be removed."));
        assertEquals(new CleanupService.SweepSummary(4, 0, true), service.lastSummary().orElseThrow());
    }

    @Test
    void disabledCleanupDoesNothing() {
        FakeWorld world = new FakeWorld("world", clock, items("world", 3));
        CleanupService service = service(config(Map.of("enabled", false, "interval-seconds", 5)), world);

        tick(service, 500);

        assertEquals(3, world.entities.size());
        assertEquals(List.of(), messenger.broadcasts);
    }

    @Test
    void emptySweepSaysNothingToRemove() {
        FakeWorld world = new FakeWorld("world", clock, List.of());
        CleanupService service = service(config(Map.of("interval-seconds", 5)), world);

        tick(service, 100);

        assertTrue(messenger.saw("found nothing"));
    }

    @Test
    void previewHasNoSideEffects() {
        FakeWorld a = new FakeWorld("a", clock, items("a", 2));
        FakeWorld b = new FakeWorld("b", clock, items("b", 3));
        CleanupService service = service(config(Map.of()), a, b);

        List<WorldPlan> plans = service.preview(null);

        assertEquals(List.of("a", "b"), plans.stream().map(WorldPlan::world).toList());
        assertEquals(List.of(2, 3), plans.stream().map(p -> p.plan().toRemove().size()).toList());
        assertEquals(5, a.entities.size() + b.entities.size());
        assertEquals(List.of(), messenger.broadcasts);
        assertEquals(0, a.removeCalls + b.removeCalls);
    }

    @Test
    void manualRunCanChooseCategoriesAndWorksAcrossWorlds() {
        EntitySnapshot zombie = new EntitySnapshot(UUID.randomUUID(), "minecraft:zombie", EntityCategory.HOSTILE,
                "a", 0, 0, 5, Traits.NONE);
        FakeWorld a = new FakeWorld("a", clock, List.of(zombie));
        FakeWorld b = new FakeWorld("b", clock, items("b", 2));
        CleanupService service = service(config(Map.of()), a, b);

        service.runNow(Set.of(EntityCategory.HOSTILE), false);
        tick(service, 1);

        assertEquals(0, a.entities.size());
        assertEquals(2, b.entities.size());
        assertEquals(1, service.lastSummary().orElseThrow().removed());
    }

    @Test
    void reloadRestartsTheCountdown() {
        FakeWorld world = new FakeWorld("world", clock, List.of());
        CleanupService service = service(config(Map.of("interval-seconds", 5)), world);
        tick(service, 30);

        service.reload(config(Map.of("interval-seconds", 10)), Messages.defaults());

        assertEquals(200, service.ticksUntilSweep());
    }
}
