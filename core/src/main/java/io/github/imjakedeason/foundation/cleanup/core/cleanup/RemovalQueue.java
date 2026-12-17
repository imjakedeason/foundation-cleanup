package io.github.imjakedeason.foundation.cleanup.core.cleanup;

import io.github.imjakedeason.foundation.cleanup.core.port.Clock;
import io.github.imjakedeason.foundation.cleanup.core.port.WorldView;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/**
 * Removes planned entities from one world a little at a time, so a large sweep never
 * blocks the server thread for long. Call {@link #drain} once per tick until {@link #isDone()}.
 */
public final class RemovalQueue {

    /** Entities removed between clock checks. */
    public static final int DEFAULT_BATCH_SIZE = 50;

    private final WorldView world;
    private final Deque<UUID> pending;
    private int removed;

    public RemovalQueue(WorldView world, Collection<UUID> ids) {
        this.world = world;
        this.pending = new ArrayDeque<>(ids);
    }

    /**
     * Removes entities until the time budget is used up. At least one batch is always
     * processed, so the queue makes progress even with a tiny budget.
     *
     * @param budgetNanos maximum time to spend, checked between batches
     * @param batchSize   entities removed between clock checks; must be positive
     * @return how many entities were removed by this call
     */
    public int drain(Clock clock, long budgetNanos, int batchSize) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("batchSize must be positive: " + batchSize);
        }
        long start = clock.nanoTime();
        int removedNow = 0;
        do {
            List<UUID> batch = nextBatch(batchSize);
            if (batch.isEmpty()) {
                break;
            }
            removedNow += world.remove(batch);
        } while (!pending.isEmpty() && clock.nanoTime() - start < budgetNanos);
        removed += removedNow;
        return removedNow;
    }

    private List<UUID> nextBatch(int size) {
        List<UUID> batch = new ArrayList<>(Math.min(size, pending.size()));
        while (batch.size() < size && !pending.isEmpty()) {
            batch.add(pending.poll());
        }
        return batch;
    }

    public boolean isDone() {
        return pending.isEmpty();
    }

    public int remaining() {
        return pending.size();
    }

    /** Total removed across all calls so far. */
    public int removed() {
        return removed;
    }
}
