package io.github.imjakedeason.foundation.cleanup.core.message;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EntityNamesTest {

    @Test
    void vanillaKeysLoseTheNamespaceAndAreTitleCased() {
        assertEquals("Cow", EntityNames.pretty("minecraft:cow"));
        assertEquals("Glow Squid", EntityNames.pretty("minecraft:glow_squid"));
        assertEquals("Zombie Villager", EntityNames.pretty("minecraft:zombie_villager"));
    }

    @Test
    void otherNamespacesAreKeptInBrackets() {
        assertEquals("Big Dragon (mymod)", EntityNames.pretty("mymod:big_dragon"));
    }

    @Test
    void oddInputStillGivesSomething() {
        assertEquals("Pig", EntityNames.pretty("pig"));
        assertEquals("Unknown", EntityNames.pretty(""));
        assertEquals("Unknown", EntityNames.pretty(null));
    }
}
