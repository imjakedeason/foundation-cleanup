package io.github.imjakedeason.foundation.cleanup.core.cleanup;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;
import io.github.imjakedeason.foundation.cleanup.core.entity.Traits;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProtectionRulesTest {

    private static EntitySnapshot entity(int ageTicks, Traits traits) {
        return new EntitySnapshot(UUID.randomUUID(), "minecraft:item", EntityCategory.ITEM,
                "world", 0, 0, ageTicks, traits);
    }

    private final ProtectionRules rules = ProtectionRules.defaults();

    @Test
    void plainEntityMayBeRemoved() {
        assertEquals(Optional.empty(), rules.check(entity(10_000, Traits.NONE)));
    }

    @Test
    void playerDropIsKeptUntilGraceEnds() {
        Traits dropped = Traits.NONE.withPlayerDropped(true);
        int grace = rules.playerDropGraceTicks();

        assertEquals(Optional.of(ProtectionReason.PLAYER_DROP_GRACE), rules.check(entity(grace - 1, dropped)));
        assertEquals(Optional.empty(), rules.check(entity(grace, dropped)));
    }

    @Test
    void eachTraitMapsToItsReason() {
        assertEquals(Optional.of(ProtectionReason.NAMED),
                rules.check(entity(0, new Traits(true, false, false, false, false, false))));
        assertEquals(Optional.of(ProtectionReason.TAMED),
                rules.check(entity(0, new Traits(false, true, false, false, false, false))));
        assertEquals(Optional.of(ProtectionReason.LEASHED),
                rules.check(entity(0, new Traits(false, false, true, false, false, false))));
        assertEquals(Optional.of(ProtectionReason.HAS_PASSENGERS),
                rules.check(entity(0, new Traits(false, false, false, true, false, false))));
        assertEquals(Optional.of(ProtectionReason.CARRIES_ITEMS),
                rules.check(entity(0, new Traits(false, false, false, false, true, false))));
    }

    @Test
    void disabledProtectionDoesNotKeepEntity() {
        ProtectionRules none = new ProtectionRules(0, false, false, false, false, false);
        Traits everything = new Traits(true, true, true, true, true, false);

        assertEquals(Optional.empty(), none.check(entity(0, everything)));
    }

    @Test
    void reasonIsDeterministicWhenSeveralApply() {
        Traits named_and_tamed = new Traits(true, true, false, false, false, false);

        assertEquals(Optional.of(ProtectionReason.NAMED), rules.check(entity(0, named_and_tamed)));
    }

    @Test
    void negativeGraceIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ProtectionRules(-1, true, true, true, true, true));
    }
}
