package io.github.imjakedeason.foundation.cleanup.core.service;

import io.github.imjakedeason.foundation.cleanup.core.cleanup.CleanupConfig;
import io.github.imjakedeason.foundation.cleanup.core.cleanup.CleanupPlan;
import io.github.imjakedeason.foundation.cleanup.core.cleanup.CleanupPlanner;
import io.github.imjakedeason.foundation.cleanup.core.cleanup.RemovalQueue;
import io.github.imjakedeason.foundation.cleanup.core.config.FoundationConfig;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.message.Message;
import io.github.imjakedeason.foundation.cleanup.core.message.Messages;
import io.github.imjakedeason.foundation.cleanup.core.port.Clock;
import io.github.imjakedeason.foundation.cleanup.core.port.Messenger;
import io.github.imjakedeason.foundation.cleanup.core.port.WorldView;
import io.github.imjakedeason.foundation.cleanup.core.schedule.SweepEvent;
import io.github.imjakedeason.foundation.cleanup.core.schedule.SweepScheduler;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Runs scheduled and manual sweeps. A platform calls {@link #tick()} once per server tick,
 * on the thread that owns the worlds, and uses the other methods for commands.
 */
public final class CleanupService {

    /** A plan for one world. */
    public record WorldPlan(String world, CleanupPlan plan) { }

    /**
     * What the last sweep did.
     *
     * @param removed entities removed (or, for a dry run, that would have been removed)
     * @param kept    matching entities that were kept by a rule
     * @param dryRun  whether nothing was actually removed
     */
    public record SweepSummary(int removed, int kept, boolean dryRun) { }

    private final Supplier<List<? extends WorldView>> worlds;
    private final Messenger messenger;
    private final Clock clock;

    private FoundationConfig config;
    private Messages messages;
    private SweepScheduler scheduler;

    private final List<RemovalQueue> active = new ArrayList<>();
    private int activeKept;
    private SweepSummary last;

    public CleanupService(Supplier<List<? extends WorldView>> worlds, Messenger messenger, Clock clock,
                          FoundationConfig config, Messages messages) {
        this.worlds = worlds;
        this.messenger = messenger;
        this.clock = clock;
        this.config = config;
        this.messages = messages;
        this.scheduler = config.cleanup().newScheduler();
    }

    /** Applies a new configuration. The countdown to the next sweep starts over. */
    public void reload(FoundationConfig newConfig, Messages newMessages) {
        this.config = newConfig;
        this.messages = newMessages;
        this.scheduler = newConfig.cleanup().newScheduler();
    }

    /** Advances scheduled cleanup by one server tick. */
    public void tick() {
        if (!active.isEmpty()) {
            drainActive();
        }
        if (!config.cleanup().enabled()) {
            return;
        }
        SweepEvent event = scheduler.tick();
        if (event instanceof SweepEvent.Warn warn) {
            broadcast(Message.SWEEP_WARNING, "seconds", warn.secondsRemaining());
        } else if (event instanceof SweepEvent.Sweep && active.isEmpty()) {
            start(scheduledConfig(), config.cleanup().dryRun());
        }
    }

    /**
     * Starts a manual sweep now.
     *
     * @param categories entity groups to sweep, or {@code null} for the configured ones
     * @param dryRun     plan only, remove nothing
     * @return the plan for every world
     */
    public List<WorldPlan> runNow(Set<EntityCategory> categories, boolean dryRun) {
        return start(configFor(categories), dryRun);
    }

    /** Plans a sweep without doing anything. */
    public List<WorldPlan> preview(Set<EntityCategory> categories) {
        return plan(configFor(categories));
    }

    public boolean isSweeping() {
        return !active.isEmpty();
    }

    public int ticksUntilSweep() {
        return scheduler.ticksUntilSweep();
    }

    public Optional<SweepSummary> lastSummary() {
        return Optional.ofNullable(last);
    }

    private CleanupConfig scheduledConfig() {
        return config.cleanup().toCleanupConfig(config.protection());
    }

    private CleanupConfig configFor(Set<EntityCategory> categories) {
        CleanupConfig base = scheduledConfig();
        return categories == null ? base : base.withCategories(categories);
    }

    private List<WorldPlan> plan(CleanupConfig cleanupConfig) {
        List<WorldPlan> plans = new ArrayList<>();
        for (WorldView world : worlds.get()) {
            plans.add(new WorldPlan(world.name(), CleanupPlanner.plan(world.snapshotEntities(), cleanupConfig)));
        }
        return plans;
    }

    private List<WorldPlan> start(CleanupConfig cleanupConfig, boolean dryRun) {
        List<WorldPlan> plans = plan(cleanupConfig);
        CleanupPlan total = CleanupPlan.combine(plans.stream().map(WorldPlan::plan).toList());
        int kept = total.totalProtected() + total.tooYoung() + total.excludedByType() + total.withinLimit();

        if (dryRun) {
            last = new SweepSummary(total.toRemove().size(), kept, true);
            broadcast(Message.SWEEP_DRY_RUN, "count", total.toRemove().size());
            return plans;
        }
        if (total.isEmpty()) {
            last = new SweepSummary(0, kept, false);
            broadcast(Message.SWEEP_NOTHING);
            return plans;
        }
        if (!active.isEmpty()) {
            return plans;
        }
        List<? extends WorldView> loaded = worlds.get();
        for (WorldPlan wp : plans) {
            if (wp.plan().isEmpty()) {
                continue;
            }
            for (WorldView world : loaded) {
                if (world.name().equals(wp.world())) {
                    active.add(new RemovalQueue(world, wp.plan().idsToRemove()));
                }
            }
        }
        activeKept = kept;
        return plans;
    }

    private void drainActive() {
        long budget = config.cleanup().tickBudgetNanos();
        long start = clock.nanoTime();
        for (RemovalQueue queue : active) {
            long left = Math.max(0, budget - (clock.nanoTime() - start));
            queue.drain(clock, left, RemovalQueue.DEFAULT_BATCH_SIZE);
        }
        if (active.stream().allMatch(RemovalQueue::isDone)) {
            int removed = active.stream().mapToInt(RemovalQueue::removed).sum();
            active.clear();
            last = new SweepSummary(removed, activeKept, false);
            broadcast(Message.SWEEP_DONE, "count", removed);
        }
    }

    private void broadcast(Message message, Object... pairs) {
        messenger.broadcast(messages.format(Message.PREFIX) + messages.format(message, pairs));
    }
}
