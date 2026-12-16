package io.github.imjakedeason.foundation.cleanup.core.cleanup;

/** Why an entity was kept. Shown in previews and logs so every decision is explainable. */
public enum ProtectionReason {
    PLAYER_DROP_GRACE("player-drop-grace"),
    NAMED("named"),
    TAMED("tamed"),
    LEASHED("leashed"),
    HAS_PASSENGERS("has-passengers"),
    CARRIES_ITEMS("carries-items");

    private final String key;

    ProtectionReason(String key) {
        this.key = key;
    }

    /** Stable identifier for logs and message files. */
    public String key() {
        return key;
    }
}
