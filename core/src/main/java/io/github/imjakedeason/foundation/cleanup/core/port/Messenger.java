package io.github.imjakedeason.foundation.cleanup.core.port;

/** Output channel to players and the server log. */
public interface Messenger {

    enum LogLevel { INFO, WARN, ERROR }

    /** Sends a message to every online player. */
    void broadcast(String message);

    void log(LogLevel level, String message);
}
