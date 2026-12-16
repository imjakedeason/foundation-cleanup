package io.github.imjakedeason.foundation.cleanup.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Enforces the architecture rule: core must not depend on any platform API. */
class NoPlatformImportsTest {

    private static final List<String> FORBIDDEN = List.of(
            "org.bukkit", "io.papermc", "com.destroystokyo", "net.minecraft", "net.fabricmc");

    @Test
    void coreSourcesDoNotReferencePlatformPackages() throws IOException {
        Path sources = Path.of("src", "main", "java");
        assertTrue(Files.isDirectory(sources), "run from the core module directory: " + sources.toAbsolutePath());

        try (Stream<Path> files = Files.walk(sources)) {
            List<String> violations = files
                    .filter(p -> p.toString().endsWith(".java"))
                    .flatMap(p -> forbiddenReferences(p).stream())
                    .toList();
            assertEquals(List.of(), violations);
        }
    }

    private static List<String> forbiddenReferences(Path file) {
        try {
            String text = Files.readString(file);
            return FORBIDDEN.stream()
                    .filter(text::contains)
                    .map(f -> file + " references " + f)
                    .toList();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
