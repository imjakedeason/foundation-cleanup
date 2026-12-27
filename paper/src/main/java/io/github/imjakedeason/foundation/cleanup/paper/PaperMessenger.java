package io.github.imjakedeason.foundation.cleanup.paper;

import io.github.imjakedeason.foundation.cleanup.core.port.Messenger;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

/** Sends messages to all players (parsed as MiniMessage) and to the server log. */
final class PaperMessenger implements Messenger {

    private final JavaPlugin plugin;

    PaperMessenger(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void broadcast(String message) {
        plugin.getServer().sendMessage(MiniMessage.miniMessage().deserialize(message));
    }

    @Override
    public void log(LogLevel level, String message) {
        plugin.getLogger().log(switch (level) {
            case INFO -> Level.INFO;
            case WARN -> Level.WARNING;
            case ERROR -> Level.SEVERE;
        }, message);
    }
}
