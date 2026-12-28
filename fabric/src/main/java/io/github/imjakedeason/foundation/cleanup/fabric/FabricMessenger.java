package io.github.imjakedeason.foundation.cleanup.fabric;

import io.github.imjakedeason.foundation.cleanup.core.port.Messenger;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;

/** Chat and log output for one running server. */
final class FabricMessenger implements Messenger {

    private final MinecraftServer server;
    private final Logger log;

    FabricMessenger(MinecraftServer server, Logger log) {
        this.server = server;
        this.log = log;
    }

    @Override
    public void broadcast(String message) {
        Component text = Texts.toComponent(message);
        server.getPlayerList().broadcastSystemMessage(text, false);
    }

    @Override
    public void log(LogLevel level, String message) {
        switch (level) {
            case WARN -> log.warn(message);
            case ERROR -> log.error(message);
            default -> log.info(message);
        }
    }
}
