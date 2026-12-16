package io.github.imjakedeason.foundation.cleanup.core.entity;

/**
 * Facts about an entity that decide whether it may be removed.
 * Each platform fills these in from its own API.
 *
 * @param named         has a custom name
 * @param tamed         has an owner (pets)
 * @param leashed       is held on a leash
 * @param hasPassengers carries a rider or passenger
 * @param carriesItems  holds or wears items it picked up or was given
 * @param playerDropped is an item dropped by a player
 */
public record Traits(
        boolean named,
        boolean tamed,
        boolean leashed,
        boolean hasPassengers,
        boolean carriesItems,
        boolean playerDropped) {

    public static final Traits NONE = new Traits(false, false, false, false, false, false);

    public Traits withPlayerDropped(boolean value) {
        return new Traits(named, tamed, leashed, hasPassengers, carriesItems, value);
    }
}
