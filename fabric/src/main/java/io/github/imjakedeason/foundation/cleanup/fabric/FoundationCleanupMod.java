package io.github.imjakedeason.foundation.cleanup.fabric;

import io.github.imjakedeason.foundation.cleanup.core.config.ConfigIssue;
import io.github.imjakedeason.foundation.cleanup.core.config.ConfigLoader;
import io.github.imjakedeason.foundation.cleanup.core.config.FoundationConfig;
import io.github.imjakedeason.foundation.cleanup.core.message.Message;
import io.github.imjakedeason.foundation.cleanup.core.message.Messages;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.AlertChange;
import io.github.imjakedeason.foundation.cleanup.core.monitoring.TickSample;
import io.github.imjakedeason.foundation.cleanup.core.port.Clock;
import io.github.imjakedeason.foundation.cleanup.core.port.WorldView;
import io.github.imjakedeason.foundation.cleanup.core.service.CleanupService;
import io.github.imjakedeason.foundation.cleanup.core.service.MonitoringService;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Fabric entry point. It works in singleplayer (the integrated server) and on dedicated
 * servers: everything starts when a server starts and ends when it stops.
 */
public final class FoundationCleanupMod implements ModInitializer {

    static final String MOD_ID = "foundation-cleanup";
    static final Logger LOG = LoggerFactory.getLogger("FoundationCleanup");

    private static final int SAMPLE_EVERY_TICKS = 20;
    private static final double NANOS_PER_MILLI = 1_000_000.0;

    /** Everything that exists only while a server is running. */
    private static final class Session {
        final MinecraftServer server;
        final CleanupService cleanup;
        MonitoringService monitoring;
        long tickStartNanos;
        long busyNanos;
        int ticks;

        Session(MinecraftServer server, CleanupService cleanup, MonitoringService monitoring) {
            this.server = server;
            this.cleanup = cleanup;
            this.monitoring = monitoring;
        }
    }

    private final Path configDir = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
    private Messages messages = Messages.defaults();
    private boolean cleanupEnabled = true;
    private int lastIssueCount;
    private Session session;

    @Override
    public void onInitialize() {
        loadAll();
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
                CleanupCommand.register(dispatcher, this));
        ServerLifecycleEvents.SERVER_STARTED.register(this::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> session = null);
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            if (session != null) {
                session.tickStartNanos = System.nanoTime();
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(this::endTick);
    }

    private void start(MinecraftServer server) {
        // Read the files again on every world start, so edits made between sessions apply.
        FoundationConfig config = loadAll();
        CleanupService cleanup = new CleanupService(
                () -> worldViews(server),
                new FabricMessenger(server, LOG), Clock.system(), config, messages);
        session = new Session(server, cleanup, new MonitoringService(config.monitoring()));
    }

    private static List<WorldView> worldViews(MinecraftServer server) {
        List<WorldView> views = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            views.add(new FabricWorldView(level));
        }
        return views;
    }

    private void endTick(MinecraftServer server) {
        Session s = session;
        if (s == null) {
            return;
        }
        s.busyNanos += System.nanoTime() - s.tickStartNanos;
        s.ticks++;
        s.cleanup.tick();
        if (s.ticks >= SAMPLE_EVERY_TICKS) {
            sample(s);
        }
    }

    private void sample(Session s) {
        double mspt = s.busyNanos / (double) s.ticks / NANOS_PER_MILLI;
        // Derived from tick time rather than wall-clock time, so a paused singleplayer world
        // (which stops ticking) is never mistaken for a slow server.
        double tps = mspt <= 50.0 ? 20.0 : 1000.0 / mspt;
        s.busyNanos = 0;
        s.ticks = 0;

        Runtime runtime = Runtime.getRuntime();
        TickSample sample = new TickSample(
                System.currentTimeMillis(), tps, mspt,
                runtime.totalMemory() - runtime.freeMemory(), runtime.maxMemory());
        s.monitoring.onSample(sample).ifPresent(change -> alertAdmins(s, change));
    }

    private void alertAdmins(Session s, AlertChange change) {
        Component text = change.isRecovery()
                ? component(Message.ALERT_RECOVERED)
                : component(Message.ALERT_WORSE, "health", Messages.trusted(messages.health(change.to())));
        s.server.sendSystemMessage(text);
        for (ServerPlayer player : s.server.getPlayerList().getPlayers()) {
            if (FabricPermissions.canUse(player.createCommandSourceStack())) {
                player.sendSystemMessage(text);
            }
        }
    }

    /** Reads config.yml and messages.yml, copying the defaults in first if they are missing. */
    private FoundationConfig loadAll() {
        Path configFile = configDir.resolve("config.yml");
        Path messagesFile = configDir.resolve("messages.yml");
        YamlFiles.copyDefault("/foundation-cleanup/config.yml", configFile, LOG);
        YamlFiles.copyDefault("/foundation-cleanup/messages.yml", messagesFile, LOG);

        List<ConfigIssue> problems = new ArrayList<>();
        ConfigLoader.LoadResult loadedConfig = ConfigLoader.load(YamlFiles.load(configFile, LOG));
        problems.addAll(loadedConfig.issues());
        Messages.LoadResult loadedMessages = Messages.load(YamlFiles.load(messagesFile, LOG));
        problems.addAll(loadedMessages.issues());
        messages = loadedMessages.messages();

        for (ConfigIssue issue : problems) {
            LOG.warn("Config problem at {}", issue);
        }
        lastIssueCount = problems.size();
        cleanupEnabled = loadedConfig.config().cleanup().enabled();
        return loadedConfig.config();
    }

    /** Reloads both files into the running server. @return how many problems were found */
    int reloadAll() {
        FoundationConfig config = loadAll();
        if (session != null) {
            session.cleanup.reload(config, messages);
            session.monitoring = new MonitoringService(config.monitoring());
        }
        return lastIssueCount;
    }

    boolean isRunning() {
        return session != null;
    }

    boolean cleanupEnabled() {
        return cleanupEnabled;
    }

    CleanupService cleanup() {
        return session.cleanup;
    }

    MonitoringService monitoring() {
        return session.monitoring;
    }

    Messages messages() {
        return messages;
    }

    String version() {
        return FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    String platform() {
        return session == null ? "Fabric" : "Fabric " + session.server.getServerVersion();
    }

    /** A message with the prefix, ready to send. */
    Component component(Message message, Object... pairs) {
        return Texts.toComponent(messages.format(Message.PREFIX) + messages.format(message, pairs));
    }
}
