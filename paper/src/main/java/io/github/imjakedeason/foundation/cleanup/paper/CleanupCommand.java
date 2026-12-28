package io.github.imjakedeason.foundation.cleanup.paper;

import io.github.imjakedeason.foundation.cleanup.core.cleanup.CleanupPlan;
import io.github.imjakedeason.foundation.cleanup.core.diagnostics.DiagnosticReport;
import io.github.imjakedeason.foundation.cleanup.core.cleanup.ProtectionReason;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.message.EntityNames;
import io.github.imjakedeason.foundation.cleanup.core.message.Message;
import io.github.imjakedeason.foundation.cleanup.core.message.Messages;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.TickSample;
import io.github.imjakedeason.foundation.cleanup.core.service.CleanupService.WorldPlan;
import io.github.imjakedeason.foundation.cleanup.core.service.CleanupService;
import io.github.imjakedeason.foundation.cleanup.core.service.DiagnosticsService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The {@code /cleanup} command. */
final class CleanupCommand implements TabExecutor {
    private static final int MAX_PREVIEW_ROWS = 10;


    private static final List<String> SUBCOMMANDS =
            List.of("help", "run", "preview", "diagnose", "status", "tps", "monitor", "reload", "version");
    private static final List<String> DIAGNOSE_VIEWS = List.of("chunks", "hoppers");
    private static final List<String> CATEGORY_WORDS = List.of("items", "xp", "mobs", "animals", "all");

    private final FoundationCleanupPlugin plugin;

    CleanupCommand(FoundationCleanupPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        if (!SUBCOMMANDS.contains(sub)) {
            sub = "help";
        }
        if (!sender.hasPermission("foundation.cleanup." + sub)) {
            plugin.send(sender, Message.ERROR_NO_PERMISSION);
            return true;
        }
        String argument = args.length > 1 ? args[1] : null;
        switch (sub) {
            case "run" -> run(sender, argument);
            case "preview" -> preview(sender, argument);
            case "diagnose" -> diagnose(sender, args);
            case "status" -> status(sender);
            case "tps" -> tps(sender);
            case "monitor" -> monitor(sender);
            case "reload" -> reload(sender);
            case "version" -> version(sender);
            default -> help(sender);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return SUBCOMMANDS.stream()
                    .filter(s -> sender.hasPermission("foundation.cleanup." + s))
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("run") || args[0].equalsIgnoreCase("preview"))) {
            return CATEGORY_WORDS.stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("diagnose")) {
            List<String> options = new ArrayList<>(DIAGNOSE_VIEWS);
            options.addAll(plugin.diagnostics().worldNames());
            return options.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("diagnose") && DIAGNOSE_VIEWS.contains(args[1].toLowerCase(Locale.ROOT))) {
            return plugin.diagnostics().worldNames().stream()
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT))).toList();
        }
        return List.of();
    }

    private void help(CommandSender sender) {
        plugin.send(sender, Message.HELP_HEADER);
        Messages texts = plugin.messages();
        String options = String.join(texts.raw(Message.HELP_SEPARATOR), CATEGORY_WORDS);
        Messages.Trusted args = Messages.trusted(texts.format(Message.HELP_ARGS, "options", Messages.trusted(options)));
        for (String name : List.of("run", "preview")) {
            plugin.send(sender, Message.HELP_LINE_ARGS, "command", name, "args", args);
        }
        Messages.Trusted viewArgs = Messages.trusted(texts.format(Message.HELP_ARGS, "options",
                Messages.trusted(String.join(texts.raw(Message.HELP_SEPARATOR), DIAGNOSE_VIEWS))));
        plugin.send(sender, Message.HELP_LINE_ARGS, "command", "diagnose", "args", viewArgs);
        for (String name : List.of("status", "tps", "monitor", "reload", "version")) {
            plugin.send(sender, Message.HELP_LINE, "command", name);
        }
    }

    private void diagnose(CommandSender sender, String[] args) {
        if (!plugin.diagnosticsEnabled()) {
            plugin.send(sender, Message.DIAG_DISABLED);
            return;
        }
        String view = "summary";
        String worldName = null;
        if (args.length > 1) {
            String first = args[1].toLowerCase(Locale.ROOT);
            if (DIAGNOSE_VIEWS.contains(first)) {
                view = first;
                worldName = args.length > 2 ? args[2] : null;
            } else {
                worldName = args[1];
            }
        }
        List<DiagnosticReport> reports = plugin.diagnostics().reports(worldName);
        if (reports.isEmpty()) {
            plugin.send(sender, Message.ERROR_UNKNOWN_WORLD, "name", worldName == null ? "-" : worldName);
            return;
        }
        for (DiagnosticReport report : reports) {
            plugin.send(sender, Message.DIAG_HEADER, "world", report.world());
            if (report.isEmpty()) {
                plugin.send(sender, Message.DIAG_EMPTY);
                continue;
            }
            switch (view) {
                case "chunks" -> sendChunks(sender, report, DiagnosticsService.TOP_N);
                case "hoppers" -> sendHoppers(sender, report, DiagnosticsService.TOP_N);
                default -> {
                    plugin.send(sender, Message.DIAG_TOTALS,
                            "count", report.totalEntities(),
                            "items", report.count(EntityCategory.ITEM),
                            "xp", report.count(EntityCategory.XP_ORB),
                            "hostile", report.count(EntityCategory.HOSTILE),
                            "animals", report.count(EntityCategory.PASSIVE),
                            "other", report.count(EntityCategory.OTHER));
                    if (!report.topTypes().isEmpty()) {
                        plugin.send(sender, Message.DIAG_TYPES_TITLE);
                        for (DiagnosticReport.TypeCount t : report.topTypes().subList(0, Math.min(5, report.topTypes().size()))) {
                            plugin.send(sender, Message.DIAG_TYPE_ROW,
                                    "count", t.count(), "type", EntityNames.pretty(t.typeKey()));
                        }
                    }
                    sendChunks(sender, report, 3);
                    sendHoppers(sender, report, 3);
                }
            }
        }
    }

    private void sendChunks(CommandSender sender, DiagnosticReport report, int rows) {
        if (report.busiestChunks().isEmpty()) {
            return;
        }
        plugin.send(sender, Message.DIAG_CHUNKS_TITLE);
        for (DiagnosticReport.ChunkHotspot c : report.busiestChunks().subList(0, Math.min(rows, report.busiestChunks().size()))) {
            plugin.send(sender, Message.DIAG_CHUNK_ROW, "count", c.count(),
                    "x", c.pos().centerBlockX(), "z", c.pos().centerBlockZ(),
                    "type", EntityNames.pretty(c.topType()));
        }
    }

    private void sendHoppers(CommandSender sender, DiagnosticReport report, int rows) {
        if (report.totalHoppers() == 0) {
            return;
        }
        plugin.send(sender, Message.DIAG_HOPPER_TOTAL, "count", report.totalHoppers());
        plugin.send(sender, Message.DIAG_HOPPERS_TITLE);
        for (DiagnosticReport.ChunkCount c : report.hopperChunks().subList(0, Math.min(rows, report.hopperChunks().size()))) {
            plugin.send(sender, Message.DIAG_HOPPER_ROW, "count", c.count(),
                    "x", c.pos().centerBlockX(), "z", c.pos().centerBlockZ());
        }
    }

    private void run(CommandSender sender, String word) {
        Optional<Set<EntityCategory>> categories = parseCategories(sender, word);
        if (categories == null) {
            return;
        }
        CleanupService cleanup = plugin.cleanup();
        if (cleanup.isSweeping()) {
            plugin.send(sender, Message.RUN_BUSY);
            return;
        }
        List<WorldPlan> plans = cleanup.runNow(categories.orElse(null), false);
        int count = CleanupPlan.combine(plans.stream().map(WorldPlan::plan).toList()).toRemove().size();
        if (count > 0) {
            plugin.send(sender, Message.RUN_STARTED, "count", count);
        } else {
            sendKept(sender, CleanupPlan.combine(plans.stream().map(WorldPlan::plan).toList()));
        }
    }

    private void preview(CommandSender sender, String word) {
        Optional<Set<EntityCategory>> categories = parseCategories(sender, word);
        if (categories == null) {
            return;
        }
        for (WorldPlan wp : plugin.cleanup().preview(categories.orElse(null))) {
            plugin.send(sender, Message.PREVIEW_HEADER, "world", wp.world());
            CleanupPlan plan = wp.plan();
            if (plan.isEmpty()) {
                plugin.send(sender, Message.PREVIEW_NOTHING);
            } else {
                List<Map.Entry<String, Integer>> rows = new ArrayList<>(plan.removalsByType().entrySet());
                rows.sort((a, b) -> {
                    int byCount = Integer.compare(b.getValue(), a.getValue());
                    return byCount != 0 ? byCount : a.getKey().compareTo(b.getKey());
                });
                for (int i = 0; i < Math.min(rows.size(), MAX_PREVIEW_ROWS); i++) {
                    plugin.send(sender, Message.PREVIEW_REMOVE,
                            "count", rows.get(i).getValue(), "type", EntityNames.pretty(rows.get(i).getKey()));
                }
                if (rows.size() > MAX_PREVIEW_ROWS) {
                    plugin.send(sender, Message.PREVIEW_MORE, "count", rows.size() - MAX_PREVIEW_ROWS);
                }
                plugin.send(sender, Message.PREVIEW_TOTAL, "count", plan.toRemove().size());
            }
            sendKept(sender, plan);
        }
    }

    /** Lists what a plan keeps and why. */
    private void sendKept(CommandSender sender, CleanupPlan plan) {
        for (ProtectionReason reason : ProtectionReason.values()) {
            int count = plan.protectedCounts().getOrDefault(reason, 0);
            if (count > 0) {
                plugin.send(sender, Message.PREVIEW_KEPT, "count", count,
                        "reason", plugin.messages().reason(reason));
            }
        }
        if (plan.tooYoung() > 0) {
            plugin.send(sender, Message.PREVIEW_YOUNG, "count", plan.tooYoung());
        }
        if (plan.withinLimit() > 0) {
            plugin.send(sender, Message.PREVIEW_WITHIN_LIMIT, "count", plan.withinLimit());
        }
        if (plan.excludedByType() > 0) {
            plugin.send(sender, Message.PREVIEW_EXCLUDED, "count", plan.excludedByType());
        }
    }

    private void status(CommandSender sender) {
        CleanupService cleanup = plugin.cleanup();
        if (!plugin.configEnabled()) {
            plugin.send(sender, Message.STATUS_DISABLED);
        } else {
            plugin.send(sender, Message.STATUS_NEXT, "seconds", cleanup.ticksUntilSweep() / 20);
        }
        cleanup.lastSummary().ifPresentOrElse(
                last -> plugin.send(sender, Message.STATUS_LAST, "removed", last.removed(), "kept", last.kept()),
                () -> plugin.send(sender, Message.STATUS_NONE_YET));
    }

    private void tps(CommandSender sender) {
        if (!plugin.monitoring().isEnabled()) {
            plugin.send(sender, Message.MONITOR_DISABLED);
            return;
        }
        Optional<TickSample> latest = plugin.monitoring().latest();
        if (latest.isEmpty()) {
            plugin.send(sender, Message.MONITOR_COLLECTING);
            return;
        }
        double tps = latest.get().tps();
        Message line = tps >= 19.0 ? Message.TPS_LINE : tps >= 15.0 ? Message.TPS_LINE_WARN : Message.TPS_LINE_BAD;
        plugin.send(sender, line,
                "tps", String.format(Locale.ROOT, "%.1f", tps),
                "mspt", String.format(Locale.ROOT, "%.1f", latest.get().mspt()));
    }

    private void monitor(CommandSender sender) {
        if (!plugin.monitoring().isEnabled()) {
            plugin.send(sender, Message.MONITOR_DISABLED);
            return;
        }
        plugin.monitoring().assessment(System.currentTimeMillis()).ifPresentOrElse(
                a -> plugin.send(sender, Message.MONITOR_HEALTH,
                        "health", Messages.trusted(plugin.messages().health(a.health())),
                        "driver", plugin.messages().driver(a.driver())),
                () -> plugin.send(sender, Message.MONITOR_COLLECTING));
    }

    private void reload(CommandSender sender) {
        int problems = plugin.reloadAll();
        if (problems == 0) {
            plugin.send(sender, Message.RELOAD_DONE);
        } else {
            plugin.send(sender, Message.RELOAD_ISSUES, "count", problems);
        }
    }

    private void version(CommandSender sender) {
        plugin.send(sender, Message.VERSION_LINE,
                "version", plugin.getPluginMeta().getVersion(),
                "platform", "Paper " + plugin.getServer().getMinecraftVersion());
    }

    /**
     * @return empty for "use the configured categories", a set for an explicit choice, or
     *         {@code null} after telling the sender the word was not understood
     */
    private Optional<Set<EntityCategory>> parseCategories(CommandSender sender, String word) {
        if (word == null) {
            return Optional.empty();
        }
        switch (word.toLowerCase(Locale.ROOT)) {
            case "items":
                return Optional.of(EnumSet.of(EntityCategory.ITEM));
            case "xp":
                return Optional.of(EnumSet.of(EntityCategory.XP_ORB));
            case "mobs":
                return Optional.of(EnumSet.of(EntityCategory.HOSTILE));
            case "animals":
                return Optional.of(EnumSet.of(EntityCategory.PASSIVE));
            case "all":
                return Optional.of(EnumSet.allOf(EntityCategory.class));
            default:
                plugin.send(sender, Message.ERROR_UNKNOWN_CATEGORY, "name", word);
                return null;
        }
    }
}
