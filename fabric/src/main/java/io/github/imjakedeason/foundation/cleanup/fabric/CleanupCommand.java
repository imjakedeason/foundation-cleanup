package io.github.imjakedeason.foundation.cleanup.fabric;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.imjakedeason.foundation.cleanup.core.cleanup.CleanupPlan;
import io.github.imjakedeason.foundation.cleanup.core.cleanup.ProtectionReason;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.message.EntityNames;
import io.github.imjakedeason.foundation.cleanup.core.message.Message;
import io.github.imjakedeason.foundation.cleanup.core.message.Messages;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.TickSample;
import io.github.imjakedeason.foundation.cleanup.core.service.CleanupService;
import io.github.imjakedeason.foundation.cleanup.core.service.CleanupService.WorldPlan;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The {@code /cleanup} command tree. It uses only fixed words (no typed arguments), so every
 * option shows up in tab completion and the tree stays valid across Minecraft versions.
 */
final class CleanupCommand {

    private static final List<String> CATEGORY_WORDS = List.of("items", "xp", "mobs", "animals", "all");
    private static final int MAX_PREVIEW_ROWS = 10;

    private final FoundationCleanupMod mod;

    private CleanupCommand(FoundationCleanupMod mod) {
        this.mod = mod;
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher, FoundationCleanupMod mod) {
        CleanupCommand c = new CleanupCommand(mod);
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("cleanup")
                .executes(ctx -> c.help(ctx.getSource()));

        root.then(Commands.literal("help").executes(ctx -> c.help(ctx.getSource())));
        root.then(Commands.literal("version").executes(ctx -> c.version(ctx.getSource())));
        root.then(admin("status").executes(ctx -> c.status(ctx.getSource())));
        root.then(admin("tps").executes(ctx -> c.tps(ctx.getSource())));
        root.then(admin("monitor").executes(ctx -> c.monitor(ctx.getSource())));
        root.then(admin("reload").executes(ctx -> c.reload(ctx.getSource())));

        LiteralArgumentBuilder<CommandSourceStack> run = admin("run").executes(ctx -> c.run(ctx.getSource(), null));
        LiteralArgumentBuilder<CommandSourceStack> preview =
                admin("preview").executes(ctx -> c.preview(ctx.getSource(), null));
        for (String word : CATEGORY_WORDS) {
            run.then(Commands.literal(word).executes(ctx -> c.run(ctx.getSource(), word)));
            preview.then(Commands.literal(word).executes(ctx -> c.preview(ctx.getSource(), word)));
        }
        root.then(run);
        root.then(preview);
        dispatcher.register(root);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> admin(String name) {
        return Commands.literal(name).requires(FabricPermissions::canUse);
    }

    private void send(CommandSourceStack source, Message message, Object... pairs) {
        source.sendSuccess(() -> mod.component(message, pairs), false);
    }

    private int help(CommandSourceStack source) {
        send(source, Message.HELP_HEADER);
        Messages texts = mod.messages();
        String options = String.join(texts.raw(Message.HELP_SEPARATOR), CATEGORY_WORDS);
        Messages.Trusted args = Messages.trusted(texts.format(Message.HELP_ARGS, "options", Messages.trusted(options)));
        boolean admin = FabricPermissions.canUse(source);
        if (admin) {
            for (String name : List.of("run", "preview")) {
                send(source, Message.HELP_LINE_ARGS, "command", name, "args", args);
            }
            for (String name : List.of("status", "tps", "monitor", "reload")) {
                send(source, Message.HELP_LINE, "command", name);
            }
        }
        send(source, Message.HELP_LINE, "command", "version");
        return Command.SINGLE_SUCCESS;
    }

    private int version(CommandSourceStack source) {
        send(source, Message.VERSION_LINE, "version", mod.version(), "platform", mod.platform());
        return Command.SINGLE_SUCCESS;
    }

    private int run(CommandSourceStack source, String word) {
        if (!mod.isRunning()) {
            return 0;
        }
        Set<EntityCategory> categories = categoriesFor(word);
        CleanupService cleanup = mod.cleanup();
        if (cleanup.isSweeping()) {
            send(source, Message.RUN_BUSY);
            return 0;
        }
        List<WorldPlan> plans = cleanup.runNow(categories, false);
        CleanupPlan combined = CleanupPlan.combine(plans.stream().map(WorldPlan::plan).toList());
        if (combined.toRemove().size() > 0) {
            send(source, Message.RUN_STARTED, "count", combined.toRemove().size());
        } else {
            sendKept(source, combined);
        }
        return Command.SINGLE_SUCCESS;
    }

    private int preview(CommandSourceStack source, String word) {
        if (!mod.isRunning()) {
            return 0;
        }
        for (WorldPlan wp : mod.cleanup().preview(categoriesFor(word))) {
            send(source, Message.PREVIEW_HEADER, "world", wp.world());
            CleanupPlan plan = wp.plan();
            if (plan.isEmpty()) {
                send(source, Message.PREVIEW_NOTHING);
            } else {
                List<Map.Entry<String, Integer>> rows = new ArrayList<>(plan.removalsByType().entrySet());
                rows.sort((a, b) -> {
                    int byCount = Integer.compare(b.getValue(), a.getValue());
                    return byCount != 0 ? byCount : a.getKey().compareTo(b.getKey());
                });
                for (int i = 0; i < Math.min(rows.size(), MAX_PREVIEW_ROWS); i++) {
                    send(source, Message.PREVIEW_REMOVE,
                            "count", rows.get(i).getValue(), "type", EntityNames.pretty(rows.get(i).getKey()));
                }
                if (rows.size() > MAX_PREVIEW_ROWS) {
                    send(source, Message.PREVIEW_MORE, "count", rows.size() - MAX_PREVIEW_ROWS);
                }
                send(source, Message.PREVIEW_TOTAL, "count", plan.toRemove().size());
            }
            sendKept(source, plan);
        }
        return Command.SINGLE_SUCCESS;
    }

    private void sendKept(CommandSourceStack source, CleanupPlan plan) {
        for (ProtectionReason reason : ProtectionReason.values()) {
            int count = plan.protectedCounts().getOrDefault(reason, 0);
            if (count > 0) {
                send(source, Message.PREVIEW_KEPT, "count", count, "reason", mod.messages().reason(reason));
            }
        }
        if (plan.tooYoung() > 0) {
            send(source, Message.PREVIEW_YOUNG, "count", plan.tooYoung());
        }
        if (plan.withinLimit() > 0) {
            send(source, Message.PREVIEW_WITHIN_LIMIT, "count", plan.withinLimit());
        }
        if (plan.excludedByType() > 0) {
            send(source, Message.PREVIEW_EXCLUDED, "count", plan.excludedByType());
        }
    }

    private int status(CommandSourceStack source) {
        if (!mod.isRunning()) {
            return 0;
        }
        if (!mod.cleanupEnabled()) {
            send(source, Message.STATUS_DISABLED);
        } else {
            send(source, Message.STATUS_NEXT, "seconds", mod.cleanup().ticksUntilSweep() / 20);
        }
        mod.cleanup().lastSummary().ifPresentOrElse(
                last -> send(source, Message.STATUS_LAST, "removed", last.removed(), "kept", last.kept()),
                () -> send(source, Message.STATUS_NONE_YET));
        return Command.SINGLE_SUCCESS;
    }

    private int tps(CommandSourceStack source) {
        if (!mod.isRunning()) {
            return 0;
        }
        if (!mod.monitoring().isEnabled()) {
            send(source, Message.MONITOR_DISABLED);
            return Command.SINGLE_SUCCESS;
        }
        Optional<TickSample> latest = mod.monitoring().latest();
        if (latest.isEmpty()) {
            send(source, Message.MONITOR_COLLECTING);
            return Command.SINGLE_SUCCESS;
        }
        double tps = latest.get().tps();
        Message line = tps >= 19.0 ? Message.TPS_LINE : tps >= 15.0 ? Message.TPS_LINE_WARN : Message.TPS_LINE_BAD;
        send(source, line,
                "tps", String.format(Locale.ROOT, "%.1f", tps),
                "mspt", String.format(Locale.ROOT, "%.1f", latest.get().mspt()));
        return Command.SINGLE_SUCCESS;
    }

    private int monitor(CommandSourceStack source) {
        if (!mod.isRunning()) {
            return 0;
        }
        if (!mod.monitoring().isEnabled()) {
            send(source, Message.MONITOR_DISABLED);
            return Command.SINGLE_SUCCESS;
        }
        mod.monitoring().assessment(System.currentTimeMillis()).ifPresentOrElse(
                a -> send(source, Message.MONITOR_HEALTH,
                        "health", Messages.trusted(mod.messages().health(a.health())),
                        "driver", mod.messages().driver(a.driver())),
                () -> send(source, Message.MONITOR_COLLECTING));
        return Command.SINGLE_SUCCESS;
    }

    private int reload(CommandSourceStack source) {
        int problems = mod.reloadAll();
        if (problems == 0) {
            send(source, Message.RELOAD_DONE);
        } else {
            send(source, Message.RELOAD_ISSUES, "count", problems);
        }
        return Command.SINGLE_SUCCESS;
    }

    /** @return {@code null} for "use the configured categories" */
    private static Set<EntityCategory> categoriesFor(String word) {
        if (word == null) {
            return null;
        }
        return switch (word) {
            case "items" -> EnumSet.of(EntityCategory.ITEM);
            case "xp" -> EnumSet.of(EntityCategory.XP_ORB);
            case "mobs" -> EnumSet.of(EntityCategory.HOSTILE);
            case "animals" -> EnumSet.of(EntityCategory.PASSIVE);
            default -> EnumSet.allOf(EntityCategory.class);
        };
    }
}
