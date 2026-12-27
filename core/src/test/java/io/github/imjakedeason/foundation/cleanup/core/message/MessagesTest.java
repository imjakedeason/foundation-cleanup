package io.github.imjakedeason.foundation.cleanup.core.message;

import io.github.imjakedeason.foundation.cleanup.core.cleanup.ProtectionReason;
import io.github.imjakedeason.foundation.cleanup.core.config.ConfigIssue;
import io.github.imjakedeason.foundation.cleanup.core.message.Messages.LoadResult;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.Health;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.HealthAssessor.Driver;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessagesTest {

    @Test
    void keysAreUniqueAndDefaultsOnlyUseDeclaredPlaceholders() {
        Set<String> seen = new HashSet<>();
        for (Message m : Message.values()) {
            assertTrue(seen.add(m.key()), "duplicate key " + m.key());
            Set<String> used = Message.placeholdersIn(m.defaultText());
            assertTrue(m.placeholders().containsAll(used), m.key() + " uses undeclared placeholder");
            assertTrue(used.containsAll(m.placeholders()), m.key() + " never uses a declared placeholder");
        }
    }

    @Test
    void everyHealthDriverAndReasonHasAText() {
        Messages messages = Messages.defaults();

        for (Health h : Health.values()) {
            assertTrue(!messages.health(h).isEmpty());
        }
        for (Driver d : Driver.values()) {
            assertTrue(!messages.driver(d).isEmpty());
        }
        for (ProtectionReason r : ProtectionReason.values()) {
            assertTrue(!messages.reason(r).isEmpty());
        }
    }

    @Test
    void formatFillsPlaceholders() {
        assertEquals("<yellow>Cleanup in <white>30</white> seconds.</yellow> <gray>Pick up anything you want to keep.</gray>",
                Messages.defaults().format(Message.SWEEP_WARNING, "seconds", 30));
    }

    @Test
    void missingValuesStayAsWritten() {
        assertTrue(Messages.defaults().format(Message.PREVIEW_KEPT, "count", 3).endsWith("<gray>{reason}</gray>"));
    }

    @Test
    void valuesCannotInjectTagsOrNewPlaceholders() {
        Messages messages = Messages.defaults();

        assertEquals("<red>Unknown world: \\<red>Hacked</red>", messages.format(Message.ERROR_UNKNOWN_WORLD, "name", "<red>Hacked"));
        assertEquals("<red>Unknown world: {name}</red>", messages.format(Message.ERROR_UNKNOWN_WORLD, "name", "{name}"));
    }

    @Test
    void trustedValuesKeepTheirTags() {
        Messages messages = Messages.defaults();

        assertEquals("<gray>Server performance is now</gray> <green>healthy</green><gray>.</gray>",
                messages.format(Message.ALERT_WORSE, "health", Messages.trusted(messages.health(Health.HEALTHY))));
    }

    @Test
    void valuesWithDollarAndBackslashAreInsertedLiterally() {
        assertEquals("<red>Unknown world: $1\\\\x</red>", Messages.defaults().format(Message.ERROR_UNKNOWN_WORLD, "name", "$1\\x"));
    }

    @Test
    void oddNumberOfPairsIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Messages.defaults().format(Message.SWEEP_DONE, "count"));
    }

    @Test
    void overridesReplaceDefaultsAndOthersKeepTheirs() {
        Map<String, Object> file = Map.of("sweep", Map.of("done", "Removed {count} things!"));

        LoadResult result = Messages.load(file);

        assertEquals(List.of(), result.issues());
        assertEquals("Removed 5 things!", result.messages().format(Message.SWEEP_DONE, "count", 5));
        assertEquals(Message.SWEEP_NOTHING.defaultText(), result.messages().raw(Message.SWEEP_NOTHING));
    }

    @Test
    void typosNonTextAndUnknownPlaceholdersAreReported() {
        Map<String, Object> file = Map.of(
                "sweep", Map.of("dnoe", "oops", "done", "Removed {total}", "nothing", 5),
                "reload", Map.of("done", "Reloaded."));

        LoadResult result = Messages.load(file);

        assertEquals(List.of("sweep.dnoe", "sweep.done", "sweep.nothing"),
                result.issues().stream().map(ConfigIssue::path).toList());
        assertEquals(Message.SWEEP_DONE.defaultText(), result.messages().raw(Message.SWEEP_DONE));
        assertEquals("Reloaded.", result.messages().raw(Message.RELOAD_DONE));
    }

    @Test
    void nullFileGivesDefaults() {
        LoadResult result = Messages.load(null);

        assertEquals(List.of(), result.issues());
        assertEquals(Message.PREFIX.defaultText(), result.messages().raw(Message.PREFIX));
    }
}
