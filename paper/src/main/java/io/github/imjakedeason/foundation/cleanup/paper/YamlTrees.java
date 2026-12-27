package io.github.imjakedeason.foundation.cleanup.paper;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/** Turns Bukkit YAML sections into the plain nested maps that {@code core} reads. */
final class YamlTrees {

    private YamlTrees() { }

    /** Loads a YAML file as a nested map. A missing file gives an empty map. */
    static Map<String, Object> load(File file) {
        return toMap(YamlConfiguration.loadConfiguration(file));
    }

    static Map<String, Object> toMap(ConfigurationSection section) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            if (value instanceof ConfigurationSection nested) {
                result.put(key, toMap(nested));
            } else {
                result.put(key, value);
            }
        }
        return result;
    }
}
