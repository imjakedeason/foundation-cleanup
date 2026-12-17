package io.github.imjakedeason.foundation.cleanup.core.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Typed, forgiving access to a parsed config tree (nested maps and lists, as a YAML parser
 * produces). A missing key silently gives the default. A wrong type or an out-of-range value
 * records a {@link ConfigIssue} with the full path and also gives the default, so a bad config
 * never stops the server from starting.
 */
public final class ConfigReader {

    private final Map<?, ?> values;
    private final String prefix;
    private final List<ConfigIssue> issues;

    /** @param root   the parsed top-level map; {@code null} is treated as empty
     *  @param issues list that collects problems */
    public ConfigReader(Map<?, ?> root, List<ConfigIssue> issues) {
        this(root == null ? Map.of() : root, "", issues);
    }

    private ConfigReader(Map<?, ?> values, String prefix, List<ConfigIssue> issues) {
        this.values = values;
        this.prefix = prefix;
        this.issues = issues;
    }

    /** A nested section; a missing section reads as empty. */
    public ConfigReader section(String key) {
        Object value = values.get(key);
        if (value == null) {
            return new ConfigReader(Map.of(), path(key), issues);
        }
        if (value instanceof Map<?, ?> map) {
            return new ConfigReader(map, path(key), issues);
        }
        report(key, "expected a section but found " + describe(value));
        return new ConfigReader(Map.of(), path(key), issues);
    }

    public boolean bool(String key, boolean fallback) {
        Object value = values.get(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Boolean b) {
            return b;
        }
        report(key, "expected true or false but found " + describe(value));
        return fallback;
    }

    public int integer(String key, int fallback, int min, int max) {
        Object value = values.get(key);
        if (value == null) {
            return fallback;
        }
        Integer parsed = asInt(value, min, max, key);
        return parsed == null ? fallback : parsed;
    }

    public double number(String key, double fallback, double min, double max) {
        Object value = values.get(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Number n && Double.isFinite(n.doubleValue())) {
            double d = n.doubleValue();
            if (d >= min && d <= max) {
                return d;
            }
            report(key, "must be between " + min + " and " + max + " but was " + d);
            return fallback;
        }
        report(key, "expected a number but found " + describe(value));
        return fallback;
    }

    /** A list of text values; entries that are not text are reported and skipped. */
    public List<String> strings(String key, List<String> fallback) {
        List<?> raw = list(key);
        if (raw == null) {
            return fallback;
        }
        List<String> result = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) {
            if (raw.get(i) instanceof String s) {
                result.add(s);
            } else {
                report(key + "[" + i + "]", "expected text but found " + describe(raw.get(i)));
            }
        }
        return result;
    }

    /** A list of whole numbers within range; other entries are reported and skipped. */
    public List<Integer> integers(String key, List<Integer> fallback, int min, int max) {
        List<?> raw = list(key);
        if (raw == null) {
            return fallback;
        }
        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) {
            Integer parsed = asInt(raw.get(i), min, max, key + "[" + i + "]");
            if (parsed != null) {
                result.add(parsed);
            }
        }
        return result;
    }

    /** The raw value, for settings that need custom handling. */
    public Object raw(String key) {
        return values.get(key);
    }

    /** Records a problem for a key in this section. */
    public void report(String key, String message) {
        issues.add(new ConfigIssue(path(key), message));
    }

    private List<?> list(String key) {
        Object value = values.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof List<?> list) {
            return list;
        }
        report(key, "expected a list but found " + describe(value));
        return null;
    }

    private Integer asInt(Object value, int min, int max, String key) {
        if (value instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue())
                && Double.isFinite(n.doubleValue())) {
            long whole = n.longValue();
            if (whole >= min && whole <= max) {
                return (int) whole;
            }
            report(key, "must be between " + min + " and " + max + " but was " + whole);
            return null;
        }
        report(key, "expected a whole number but found " + describe(value));
        return null;
    }

    private String path(String key) {
        return prefix.isEmpty() ? key : prefix + "." + key;
    }

    private static String describe(Object value) {
        if (value instanceof String s) {
            return "\"" + s + "\"";
        }
        return String.valueOf(value);
    }
}
