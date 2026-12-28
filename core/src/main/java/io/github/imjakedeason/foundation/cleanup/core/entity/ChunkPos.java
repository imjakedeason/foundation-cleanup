package io.github.imjakedeason.foundation.cleanup.core.entity;

/** A chunk column, in chunk coordinates. */
public record ChunkPos(int x, int z) {

    /** Block x of the chunk's centre, handy for teleporting to a hotspot. */
    public int centerBlockX() {
        return x * 16 + 8;
    }

    /** Block z of the chunk's centre. */
    public int centerBlockZ() {
        return z * 16 + 8;
    }
}
