package io.github.imjakedeason.foundation.cleanup.core.cleanup;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;
import io.github.imjakedeason.foundation.cleanup.core.port.Clock;
import io.github.imjakedeason.foundation.cleanup.core.port.WorldView;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemovalQueueTest {

    private static final long MS = 1_000_000L;

    /** A clock that only moves when the test or the fake world moves it. */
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

    /** A world where every remove call costs a fixed amount of fake time. */
    private static class FakeWorld implements WorldView {
        final FakeClock clock;
        final long costPerCallNanos;
        int calls;
        int removedTotal;

        FakeWorld(FakeClock clock, long costPerCallNanos) {
            this.clock = clock;
            this.costPerCallNanos = costPerCallNanos;
        }

        @Override
        public String name() {
            return "world";
        }

        @Override
        public List<EntitySnapshot> snapshotEntities() {
            return List.of();
        }

        @Override
        public int remove(Collection<UUID> ids) {
            calls++;
            clock.now += costPerCallNanos;
            removedTotal += ids.size();
            return ids.size();
        }
    }

    private static List<UUID> ids(int n) {
        return IntStream.range(0, n).mapToObj(i -> UUID.randomUUID()).toList();
    }

    @Test
    void drainsEverythingWhenBudgetIsLargeEnough() {
        FakeClock clock = new FakeClock();
        FakeWorld world = new FakeWorld(clock, MS);
        RemovalQueue queue = new RemovalQueue(world, ids(10));

        int removed = queue.drain(clock, 100 * MS, 3);

        assertEquals(10, removed);
        assertTrue(queue.isDone());
        assertEquals(4, world.calls);
    }

    @Test
    void stopsWhenBudgetIsSpentAndResumesNextTick() {
        FakeClock clock = new FakeClock();
        FakeWorld world = new FakeWorld(clock, MS);
        RemovalQueue queue = new RemovalQueue(world, ids(10));

        int first = queue.drain(clock, 2 * MS, 1);

        assertEquals(2, first);
        assertEquals(8, queue.remaining());

        while (!queue.isDone()) {
            queue.drain(clock, 2 * MS, 1);
        }
        assertEquals(10, queue.removed());
        assertEquals(10, world.removedTotal);
    }

    @Test
    void alwaysMakesProgressEvenWithZeroBudget() {
        FakeClock clock = new FakeClock();
        FakeWorld world = new FakeWorld(clock, MS);
        RemovalQueue queue = new RemovalQueue(world, ids(5));

        assertEquals(2, queue.drain(clock, 0, 2));
        assertEquals(3, queue.remaining());
    }

    @Test
    void countsOnlyWhatTheWorldReallyRemoved() {
        FakeClock clock = new FakeClock();
        WorldView half = new FakeWorld(clock, 0) {
            @Override
            public int remove(Collection<UUID> ids) {
                return ids.size() / 2;
            }
        };
        RemovalQueue queue = new RemovalQueue(half, ids(10));

        assertEquals(5, queue.drain(clock, MS, 10));
        assertEquals(5, queue.removed());
    }

    @Test
    void emptyQueueIsDoneAndDoesNotCallTheWorld() {
        FakeClock clock = new FakeClock();
        FakeWorld world = new FakeWorld(clock, MS);
        RemovalQueue queue = new RemovalQueue(world, List.of());

        assertTrue(queue.isDone());
        assertEquals(0, queue.drain(clock, MS, 10));
        assertEquals(0, world.calls);
    }

    @Test
    void invalidBatchSizeIsRejected() {
        FakeClock clock = new FakeClock();
        RemovalQueue queue = new RemovalQueue(new FakeWorld(clock, 0), ids(1));

        assertThrows(IllegalArgumentException.class, () -> queue.drain(clock, MS, 0));
    }
}
