package io.github.imjakedeason.foundation.cleanup.core.config;

/**
 * A problem found while reading the config. The setting named by {@code path} fell back to its default.
 *
 * @param path    dotted path of the setting, for example {@code cleanup.interval-seconds}
 * @param message what was wrong
 */
public record ConfigIssue(String path, String message) {

    @Override
    public String toString() {
        return path + ": " + message;
    }
}
