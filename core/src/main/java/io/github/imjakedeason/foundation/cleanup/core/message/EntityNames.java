package io.github.imjakedeason.foundation.cleanup.core.message;

import java.util.Locale;

/** Turns entity type keys such as {@code minecraft:glow_squid} into readable names. */
public final class EntityNames {

    private static final String VANILLA = "minecraft:";

    private EntityNames() { }

    /**
     * {@code minecraft:glow_squid} becomes "Glow Squid". Keys from other namespaces keep the
     * namespace in brackets, for example "Dragon (mymod)".
     */
    public static String pretty(String typeKey) {
        if (typeKey == null || typeKey.isBlank()) {
            return "Unknown";
        }
        int colon = typeKey.indexOf(':');
        String namespace = colon < 0 ? "minecraft" : typeKey.substring(0, colon);
        String path = colon < 0 ? typeKey : typeKey.substring(colon + 1);
        String name = titleCase(path);
        return namespace.equals("minecraft") ? name : name + " (" + namespace + ")";
    }

    private static String titleCase(String path) {
        StringBuilder out = new StringBuilder();
        for (String word : path.split("[_\\s]+")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return out.length() == 0 ? "Unknown" : out.toString();
    }
}
