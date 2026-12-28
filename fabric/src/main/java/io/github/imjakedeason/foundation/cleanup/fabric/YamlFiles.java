package io.github.imjakedeason.foundation.cleanup.fabric;

import org.slf4j.Logger;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Reads the YAML files in the config folder into the plain nested maps that {@code core} understands. */
final class YamlFiles {

    private YamlFiles() { }

    /** Copies a bundled default file into place unless the admin already has one. */
    static void copyDefault(String resource, Path target, Logger log) {
        if (Files.exists(target)) {
            return;
        }
        try (InputStream in = YamlFiles.class.getResourceAsStream(resource)) {
            if (in == null) {
                log.warn("Bundled file {} is missing", resource);
                return;
            }
            Files.createDirectories(target.getParent());
            Files.copy(in, target);
        } catch (IOException e) {
            log.warn("Could not write {}: {}", target, e.toString());
        }
    }

    /** A missing or unreadable file gives an empty map, so every setting falls back to its default. */
    @SuppressWarnings("unchecked")
    static Map<String, Object> load(Path file, Logger log) {
        if (!Files.exists(file)) {
            return Map.of();
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            Object loaded = new Yaml(new SafeConstructor(new LoaderOptions())).load(reader);
            return loaded instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
        } catch (IOException | RuntimeException e) {
            log.warn("Could not read {}; using defaults. {}", file, e.toString());
            return Map.of();
        }
    }
}
