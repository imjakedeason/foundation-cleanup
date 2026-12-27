package io.github.imjakedeason.foundation.cleanup.core.message;

import io.github.imjakedeason.foundation.cleanup.core.cleanup.ProtectionReason;
import io.github.imjakedeason.foundation.cleanup.core.config.ConfigIssue;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.Health;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.HealthAssessor.Driver;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;

/**
 * The loaded message texts. Missing keys use the bundled English default. Unknown keys,
 * non-text values and overrides with unknown placeholders are reported and ignored.
 */
public final class Messages {

    /** The messages and every problem found while reading the file. */
    public record LoadResult(Messages messages, List<ConfigIssue> issues) { }

    /**
     * A value that is already message text and may contain formatting tags, such as a health
     * level taken from {@code messages.yml}. Never wrap text a player can influence.
     */
    public record Trusted(String text) { }

    public static Trusted trusted(String text) {
        return new Trusted(text);
    }

    private final Map<Message, String> overrides;

    private Messages(Map<Message, String> overrides) {
        this.overrides = overrides;
    }

    public static Messages defaults() {
        return new Messages(new EnumMap<>(Message.class));
    }

    /** @param root the parsed {@code messages.yml} tree, or {@code null} for an empty file */
    public static LoadResult load(Map<?, ?> root) {
        List<ConfigIssue> issues = new ArrayList<>();
        Map<String, Object> flat = new HashMap<>();
        flatten("", root, flat, issues);

        Map<String, Message> known = new HashMap<>();
        for (Message m : Message.values()) {
            known.put(m.key(), m);
        }

        Map<Message, String> overrides = new EnumMap<>(Message.class);
        for (Map.Entry<String, Object> entry : flat.entrySet()) {
            Message message = known.get(entry.getKey());
            if (message == null) {
                issues.add(new ConfigIssue(entry.getKey(), "unknown message key; ignored"));
            } else if (!(entry.getValue() instanceof String text)) {
                issues.add(new ConfigIssue(entry.getKey(), "expected text but found " + entry.getValue()));
            } else {
                var unknown = Message.placeholdersIn(text);
                unknown.removeAll(message.placeholders());
                if (unknown.isEmpty()) {
                    overrides.put(message, text);
                } else {
                    issues.add(new ConfigIssue(entry.getKey(), "unknown placeholder "
                            + unknown + "; allowed: " + message.placeholders() + "; using the default text"));
                }
            }
        }
        issues.sort(java.util.Comparator.comparing(ConfigIssue::path));
        return new LoadResult(new Messages(overrides), issues);
    }

    private static void flatten(String prefix, Map<?, ?> tree, Map<String, Object> out, List<ConfigIssue> issues) {
        if (tree == null) {
            return;
        }
        for (Map.Entry<?, ?> e : tree.entrySet()) {
            String path = prefix.isEmpty() ? String.valueOf(e.getKey()) : prefix + "." + e.getKey();
            if (e.getValue() instanceof Map<?, ?> nested) {
                flatten(path, nested, out, issues);
            } else {
                out.put(path, e.getValue());
            }
        }
    }

    /** The text with its {@code {placeholders}} still in place. */
    public String raw(Message message) {
        return overrides.getOrDefault(message, message.defaultText());
    }

    /**
     * Fills in placeholders. Values are escaped so that text such as a player-chosen entity
     * name cannot inject formatting tags, and are never searched for further placeholders.
     * Placeholders without a value are left as written.
     *
     * @param pairs alternating placeholder name and value
     */
    public String format(Message message, Object... pairs) {
        if (pairs.length % 2 != 0) {
            throw new IllegalArgumentException("pairs must be name, value, name, value ...");
        }
        Map<String, String> values = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            Object value = pairs[i + 1];
            values.put(String.valueOf(pairs[i]),
                    value instanceof Trusted t ? t.text() : escapeTags(String.valueOf(value)));
        }
        Matcher m = Message.placeholderPattern().matcher(raw(message));
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String value = values.get(m.group(1));
            m.appendReplacement(out, Matcher.quoteReplacement(value != null ? value : m.group()));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Message text for a health level. */
    public String health(Health health) {
        return raw(switch (health) {
            case HEALTHY -> Message.HEALTH_HEALTHY;
            case DEGRADED -> Message.HEALTH_DEGRADED;
            case CRITICAL -> Message.HEALTH_CRITICAL;
        });
    }

    /** Message text for the measure behind a health rating. */
    public String driver(Driver driver) {
        return raw(switch (driver) {
            case AVERAGE_MSPT -> Message.DRIVER_AVERAGE;
            case P95_MSPT -> Message.DRIVER_P95;
            case NONE -> Message.DRIVER_NONE;
        });
    }

    /** Message text explaining why an entity was kept. */
    public String reason(ProtectionReason reason) {
        return raw(switch (reason) {
            case PLAYER_DROP_GRACE -> Message.REASON_PLAYER_DROP_GRACE;
            case NAMED -> Message.REASON_NAMED;
            case TAMED -> Message.REASON_TAMED;
            case LEASHED -> Message.REASON_LEASHED;
            case HAS_PASSENGERS -> Message.REASON_HAS_PASSENGERS;
            case CARRIES_ITEMS -> Message.REASON_CARRIES_ITEMS;
        });
    }

    /** Escapes {@code <} so that inserted values are shown literally by a tag-aware formatter. */
    static String escapeTags(String value) {
        return value.replace("\\", "\\\\").replace("<", "\\<");
    }
}
