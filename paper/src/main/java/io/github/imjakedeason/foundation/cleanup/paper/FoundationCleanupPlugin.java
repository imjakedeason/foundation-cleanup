package io.github.imjakedeason.foundation.cleanup.paper;

import io.github.imjakedeason.foundation.cleanup.core.config.ConfigIssue;
import io.github.imjakedeason.foundation.cleanup.core.config.ConfigLoader;
import io.github.imjakedeason.foundation.cleanup.core.config.FoundationConfig;
import io.github.imjakedeason.foundation.cleanup.core.message.Message;
import io.github.imjakedeason.foundation.cleanup.core.message.Messages;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.AlertChange;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.TickSample;
import io.github.imjakedeason.foundation.cleanup.core.port.Clock;
import io.github.imjakedeason.foundation.cleanup.core.port.Messenger;
import io.github.imjakedeason.foundation.cleanup.core.service.CleanupService;
import io.github.imjakedeason.foundation.cleanup.core.service.DiagnosticsService;
import io.github.imjakedeason.foundation.cleanup.core.service.MonitoringService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Paper entry point: wires {@code core} to the server and drives it once per tick. */
public final class FoundationCleanupPlugin extends JavaPlugin {

    private static final int SAMPLE_EVERY_TICKS = 20;

    private final Messenger messenger = new PaperMessenger(this);
    private Messages messages = Messages.defaults();
    private CleanupService cleanup;
    private boolean cleanupEnabled = true;
    private boolean diagnosticsEnabled = true;
    private DiagnosticsService diagnostics;
    private MonitoringService monitoring;
    private BukkitTask tickTask;
    private long tickCounter;
    private long lastSampleNanos;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!new File(getDataFolder(), "messages.yml").exists()) {
            saveResource("messages.yml", false);
        }

        FoundationConfig config = loadAll();
        cleanup = new CleanupService(
                () -> Bukkit.getWorlds().stream().map(PaperWorldView::new).toList(),
                messenger, Clock.system(), config, messages);
        monitoring = new MonitoringService(config.monitoring());
        diagnostics = new DiagnosticsService(() -> Bukkit.getWorlds().stream().map(PaperWorldView::new).toList());

        PluginCommand command = Objects.requireNonNull(getCommand("cleanup"), "cleanup command missing from plugin.yml");
        CleanupCommand handler = new CleanupCommand(this);
        command.setExecutor(handler);
        command.setTabCompleter(handler);

        tickTask = getServer().getScheduler().runTaskTimer(this, this::onTick, 1L, 1L);
    }

    @Override
    public void onDisable() {
        if (tickTask != null) {
            tickTask.cancel();
        }
    }

    /** Reloads config.yml and messages.yml. @return how many problems were found */
    int reloadAll() {
        FoundationConfig config = loadAll();
        cleanup.reload(config, messages);
        monitoring = new MonitoringService(config.monitoring());
        return lastIssueCount;
    }

    private int lastIssueCount;

    private FoundationConfig loadAll() {
        List<ConfigIssue> problems = new ArrayList<>();

        ConfigLoader.LoadResult config = ConfigLoader.load(YamlTrees.load(new File(getDataFolder(), "config.yml")));
        problems.addAll(config.issues());

        Messages.LoadResult loaded = Messages.load(YamlTrees.load(new File(getDataFolder(), "messages.yml")));
        problems.addAll(loaded.issues());
        messages = loaded.messages();

        for (ConfigIssue issue : problems) {
            getLogger().warning("Config problem at " + issue);
        }
        lastIssueCount = problems.size();
        cleanupEnabled = config.config().cleanup().enabled();
        diagnosticsEnabled = config.config().diagnosticsEnabled();
        return config.config();
    }

    boolean configEnabled() {
        return cleanupEnabled;
    }

    boolean diagnosticsEnabled() {
        return diagnosticsEnabled;
    }

    DiagnosticsService diagnostics() {
        return diagnostics;
    }

    CleanupService cleanup() {
        return cleanup;
    }

    MonitoringService monitoring() {
        return monitoring;
    }

    Messages messages() {
        return messages;
    }

    /** Sends a formatted message, with the prefix, to one recipient. */
    void send(CommandSender to, Message message, Object... pairs) {
        to.sendMessage(component(message, pairs));
    }

    private Component component(Message message, Object... pairs) {
        return MiniMessage.miniMessage().deserialize(messages.format(Message.PREFIX) + messages.format(message, pairs));
    }

    private void onTick() {
        cleanup.tick();
        tickCounter++;
        if (tickCounter % SAMPLE_EVERY_TICKS == 0) {
            sample();
        }
    }

    private void sample() {
        long now = System.nanoTime();
        double tps = 20.0;
        if (lastSampleNanos != 0) {
            double seconds = (now - lastSampleNanos) / 1_000_000_000.0;
            tps = Math.min(20.0, SAMPLE_EVERY_TICKS / seconds);
        }
        lastSampleNanos = now;

        Runtime runtime = Runtime.getRuntime();
        TickSample sample = new TickSample(
                System.currentTimeMillis(),
                tps,
                Math.max(0.0, getServer().getAverageTickTime()),
                runtime.totalMemory() - runtime.freeMemory(),
                runtime.maxMemory());
        monitoring.onSample(sample).ifPresent(this::alertAdmins);
    }

    private void alertAdmins(AlertChange change) {
        Message message = change.isRecovery() ? Message.ALERT_RECOVERED : Message.ALERT_WORSE;
        Component text = change.isRecovery()
                ? component(message)
                : component(message, "health", Messages.trusted(messages.health(change.to())));

        getServer().getConsoleSender().sendMessage(text);
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.hasPermission("foundation.cleanup.monitor")) {
                player.sendMessage(text);
            }
        }
    }
}
