package io.github.imjakedeason.foundation.cleanup.core.message;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Every player-facing message, with its file key, its English default and the placeholders
 * its code supplies. Texts may use a small subset of MiniMessage tags such as {@code <gray>};
 * each platform turns them into styled text.
 */
public enum Message {
    PREFIX("prefix", "<gray>[Cleanup]</gray> "),

    SWEEP_WARNING("sweep.warning", "Cleanup in {seconds} seconds. Pick up anything you want to keep.", "seconds"),
    SWEEP_DONE("sweep.done", "Cleanup removed {count} entities.", "count"),
    SWEEP_NOTHING("sweep.nothing", "Cleanup found nothing to remove."),
    SWEEP_DRY_RUN("sweep.dry-run", "Dry run: {count} entities would be removed.", "count"),

    PREVIEW_HEADER("preview.header", "Cleanup preview for {world}:", "world"),
    PREVIEW_REMOVE("preview.remove", "Would remove {count} x {type}", "count", "type"),
    PREVIEW_KEPT("preview.kept", "Kept {count}: {reason}", "count", "reason"),
    PREVIEW_NOTHING("preview.nothing", "Nothing would be removed."),
    PREVIEW_YOUNG("preview.too-young", "Kept {count}: items are still too new", "count"),
    PREVIEW_EXCLUDED("preview.excluded", "Kept {count}: type is on the exclusion list", "count"),

    RUN_STARTED("run.started", "Cleanup started: {count} entities selected.", "count"),
    RUN_BUSY("run.busy", "A cleanup is already running."),

    HELP_HEADER("help.header", "Foundation: Cleanup commands:"),
    HELP_LINE("help.line", "/cleanup {command} - {description}", "command", "description"),
    HELP_RUN("help.run", "remove entities now (items, xp, mobs or all)"),
    HELP_PREVIEW("help.preview", "show what a cleanup would remove"),
    HELP_STATUS("help.status", "time to the next cleanup and the last result"),
    HELP_TPS("help.tps", "current TPS and MSPT"),
    HELP_MONITOR("help.monitor", "server health rating"),
    HELP_RELOAD("help.reload", "reload config.yml and messages.yml"),
    HELP_VERSION("help.version", "show the plugin version"),

    STATUS_NEXT("status.next", "Next cleanup in {seconds} seconds.", "seconds"),
    STATUS_LAST("status.last", "Last cleanup removed {removed} and kept {kept}.", "removed", "kept"),
    STATUS_NONE_YET("status.none-yet", "No cleanup has run since the server started."),
    STATUS_DISABLED("status.disabled", "Scheduled cleanup is disabled."),

    TPS_LINE("tps.line", "TPS {tps}, MSPT {mspt}.", "tps", "mspt"),
    MONITOR_HEALTH("monitor.health", "Server health: {health} (decided by {driver}).", "health", "driver"),
    MONITOR_COLLECTING("monitor.collecting", "Still collecting data. Try again in a minute."),
    MONITOR_DISABLED("monitor.disabled", "Monitoring is disabled."),

    ALERT_WORSE("alert.worse", "Server performance is now {health}.", "health"),
    ALERT_RECOVERED("alert.recovered", "Server performance has recovered."),

    RELOAD_DONE("reload.done", "Configuration reloaded."),
    RELOAD_ISSUES("reload.issues", "Configuration reloaded with {count} problems. See the console.", "count"),
    VERSION_LINE("version.line", "Foundation: Cleanup {version} on {platform}.", "version", "platform"),

    ERROR_NO_PERMISSION("error.no-permission", "You do not have permission to do that."),
    ERROR_USAGE("error.usage", "Usage: {usage}", "usage"),
    ERROR_UNKNOWN_CATEGORY("error.unknown-category", "Unknown category: {name}", "name"),
    ERROR_UNKNOWN_WORLD("error.unknown-world", "Unknown world: {name}", "name"),

    HEALTH_HEALTHY("health.healthy", "healthy"),
    HEALTH_DEGRADED("health.degraded", "degraded"),
    HEALTH_CRITICAL("health.critical", "critical"),

    DRIVER_AVERAGE("driver.average-mspt", "average tick time"),
    DRIVER_P95("driver.p95-mspt", "the slowest 5% of ticks"),
    DRIVER_NONE("driver.none", "all measures normal"),

    REASON_PLAYER_DROP_GRACE("reason.player-drop-grace", "recently dropped by a player"),
    REASON_NAMED("reason.named", "has a custom name"),
    REASON_TAMED("reason.tamed", "is a tamed pet"),
    REASON_LEASHED("reason.leashed", "is on a leash"),
    REASON_HAS_PASSENGERS("reason.has-passengers", "is carrying a passenger"),
    REASON_CARRIES_ITEMS("reason.carries-items", "is holding items");

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z0-9-]+)}");

    private final String key;
    private final String defaultText;
    private final Set<String> placeholders;

    Message(String key, String defaultText, String... placeholders) {
        this.key = key;
        this.defaultText = defaultText;
        this.placeholders = Set.of(placeholders);
    }

    /** Dotted path in {@code messages.yml}. */
    public String key() {
        return key;
    }

    public String defaultText() {
        return defaultText;
    }

    /** Placeholders the code supplies for this message. */
    public Set<String> placeholders() {
        return placeholders;
    }

    /** Names of all {@code {placeholder}} tokens in a text. */
    static Set<String> placeholdersIn(String text) {
        Set<String> found = new java.util.LinkedHashSet<>();
        Matcher m = PLACEHOLDER.matcher(text);
        while (m.find()) {
            found.add(m.group(1));
        }
        return found;
    }

    static Pattern placeholderPattern() {
        return PLACEHOLDER;
    }
}
