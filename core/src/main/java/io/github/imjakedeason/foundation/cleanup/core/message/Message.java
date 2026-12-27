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
    PREFIX("prefix", "<dark_gray>[</dark_gray><gold>Cleanup</gold><dark_gray>]</dark_gray> "),

    SWEEP_WARNING("sweep.warning",
            "<yellow>Cleanup in <white>{seconds}</white> seconds.</yellow> <gray>Pick up anything you want to keep.</gray>",
            "seconds"),
    SWEEP_DONE("sweep.done", "<green>Cleanup removed <white>{count}</white> entities.</green>", "count"),
    SWEEP_NOTHING("sweep.nothing", "<gray>Cleanup found nothing to remove.</gray>"),
    SWEEP_DRY_RUN("sweep.dry-run",
            "<aqua>Dry run:</aqua> <white>{count}</white> <gray>entities would be removed.</gray>", "count"),

    PREVIEW_HEADER("preview.header",
            "<gold><bold>Cleanup preview</bold></gold> <dark_gray>-</dark_gray> <white>{world}</white>", "world"),
    PREVIEW_REMOVE("preview.remove",
            "  <red>{count}</red> <dark_gray>x</dark_gray> <gray>{type}</gray>", "count", "type"),
    PREVIEW_MORE("preview.more", "  <dark_gray>...and {count} more types</dark_gray>", "count"),
    PREVIEW_TOTAL("preview.total",
            "<gold>Total:</gold> <white>{count}</white> <gray>would be removed.</gray>", "count"),
    PREVIEW_KEPT("preview.kept",
            "<dark_gray>Kept</dark_gray> <white>{count}</white><dark_gray>:</dark_gray> <gray>{reason}</gray>",
            "count", "reason"),
    PREVIEW_NOTHING("preview.nothing", "<green>Nothing would be removed.</green>"),
    PREVIEW_YOUNG("preview.too-young",
            "<dark_gray>Kept</dark_gray> <white>{count}</white><dark_gray>:</dark_gray> <gray>items are still too new</gray>",
            "count"),
    PREVIEW_EXCLUDED("preview.excluded",
            "<dark_gray>Kept</dark_gray> <white>{count}</white><dark_gray>:</dark_gray> <gray>type is on the exclusion list</gray>",
            "count"),

    RUN_STARTED("run.started",
            "<green>Cleanup started:</green> <white>{count}</white> <gray>entities selected.</gray>", "count"),
    RUN_BUSY("run.busy", "<red>A cleanup is already running.</red>"),

    HELP_HEADER("help.header", "<gold><bold>Foundation: Cleanup</bold></gold> <gray>commands</gray>"),
    HELP_LINE("help.line",
            "<yellow>/cleanup {command}</yellow> <dark_gray>-</dark_gray> <gray>{description}</gray>",
            "command", "description"),
    HELP_RUN("help.run", "remove entities now (items, xp, mobs or all)"),
    HELP_PREVIEW("help.preview", "show what a cleanup would remove"),
    HELP_STATUS("help.status", "time to the next cleanup and the last result"),
    HELP_TPS("help.tps", "current TPS and MSPT"),
    HELP_MONITOR("help.monitor", "server health rating"),
    HELP_RELOAD("help.reload", "reload config.yml and messages.yml"),
    HELP_VERSION("help.version", "show the plugin version"),

    STATUS_NEXT("status.next",
            "<gray>Next cleanup in</gray> <white>{seconds}</white> <gray>seconds.</gray>", "seconds"),
    STATUS_LAST("status.last",
            "<gray>Last cleanup removed</gray> <white>{removed}</white> <gray>and kept</gray> <white>{kept}</white><gray>.</gray>",
            "removed", "kept"),
    STATUS_NONE_YET("status.none-yet", "<gray>No cleanup has run since the server started.</gray>"),
    STATUS_DISABLED("status.disabled", "<yellow>Scheduled cleanup is disabled.</yellow>"),

    TPS_LINE("tps.line",
            "<gray>TPS</gray> <green>{tps}</green> <dark_gray>|</dark_gray> <gray>MSPT</gray> <green>{mspt}</green>",
            "tps", "mspt"),
    TPS_LINE_WARN("tps.line-warn",
            "<gray>TPS</gray> <yellow>{tps}</yellow> <dark_gray>|</dark_gray> <gray>MSPT</gray> <yellow>{mspt}</yellow>",
            "tps", "mspt"),
    TPS_LINE_BAD("tps.line-bad",
            "<gray>TPS</gray> <red>{tps}</red> <dark_gray>|</dark_gray> <gray>MSPT</gray> <red>{mspt}</red>",
            "tps", "mspt"),
    MONITOR_HEALTH("monitor.health",
            "<gray>Server health:</gray> {health} <gray>(decided by {driver}).</gray>", "health", "driver"),
    MONITOR_COLLECTING("monitor.collecting", "<gray>Still collecting data. Try again in a minute.</gray>"),
    MONITOR_DISABLED("monitor.disabled", "<yellow>Monitoring is disabled.</yellow>"),

    ALERT_WORSE("alert.worse", "<gray>Server performance is now</gray> {health}<gray>.</gray>", "health"),
    ALERT_RECOVERED("alert.recovered", "<green>Server performance has recovered.</green>"),

    RELOAD_DONE("reload.done", "<green>Configuration reloaded.</green>"),
    RELOAD_ISSUES("reload.issues",
            "<yellow>Configuration reloaded with <white>{count}</white> problems. See the console.</yellow>", "count"),
    VERSION_LINE("version.line",
            "<gold>Foundation: Cleanup</gold> <white>{version}</white> <gray>on {platform}.</gray>",
            "version", "platform"),

    ERROR_NO_PERMISSION("error.no-permission", "<red>You do not have permission to do that.</red>"),
    ERROR_USAGE("error.usage", "<red>Usage: {usage}</red>", "usage"),
    ERROR_UNKNOWN_CATEGORY("error.unknown-category", "<red>Unknown category: {name}</red>", "name"),
    ERROR_UNKNOWN_WORLD("error.unknown-world", "<red>Unknown world: {name}</red>", "name"),

    HEALTH_HEALTHY("health.healthy", "<green>healthy</green>"),
    HEALTH_DEGRADED("health.degraded", "<yellow>degraded</yellow>"),
    HEALTH_CRITICAL("health.critical", "<red>critical</red>"),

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
