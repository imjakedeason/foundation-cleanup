package io.github.imjakedeason.foundation.cleanup.core.cleanup;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;
import io.github.imjakedeason.foundation.cleanup.core.entity.Traits;

import java.util.Optional;

/**
 * Decides whether an entity must be kept. Checks run in a fixed order, so the
 * reported reason is deterministic when several apply.
 *
 * @param playerDropGraceTicks items dropped by a player are kept until they reach this age
 * @param protectNamed         keep entities with a custom name
 * @param protectTamed         keep owned pets
 * @param protectLeashed       keep leashed entities
 * @param protectRidden        keep entities carrying a passenger
 * @param protectCarriers      keep entities holding or wearing items
 */
public record ProtectionRules(
        int playerDropGraceTicks,
        boolean protectNamed,
        boolean protectTamed,
        boolean protectLeashed,
        boolean protectRidden,
        boolean protectCarriers) {

    /** 30 seconds at 20 ticks per second. */
    public static final int DEFAULT_GRACE_TICKS = 600;

    public ProtectionRules {
        if (playerDropGraceTicks < 0) {
            throw new IllegalArgumentException("playerDropGraceTicks must not be negative: " + playerDropGraceTicks);
        }
    }

    public static ProtectionRules defaults() {
        return new ProtectionRules(DEFAULT_GRACE_TICKS, true, true, true, true, true);
    }

    /** @return the first reason to keep the entity, or empty if it may be removed */
    public Optional<ProtectionReason> check(EntitySnapshot entity) {
        Traits t = entity.traits();
        if (t.playerDropped() && entity.ageTicks() < playerDropGraceTicks) {
            return Optional.of(ProtectionReason.PLAYER_DROP_GRACE);
        }
        if (protectNamed && t.named()) {
            return Optional.of(ProtectionReason.NAMED);
        }
        if (protectTamed && t.tamed()) {
            return Optional.of(ProtectionReason.TAMED);
        }
        if (protectLeashed && t.leashed()) {
            return Optional.of(ProtectionReason.LEASHED);
        }
        if (protectRidden && t.hasPassengers()) {
            return Optional.of(ProtectionReason.HAS_PASSENGERS);
        }
        if (protectCarriers && t.carriesItems()) {
            return Optional.of(ProtectionReason.CARRIES_ITEMS);
        }
        return Optional.empty();
    }
}
