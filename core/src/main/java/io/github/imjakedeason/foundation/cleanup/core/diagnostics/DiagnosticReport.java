package io.github.imjakedeason.foundation.cleanup.core.diagnostics;

import io.github.imjakedeason.foundation.cleanup.core.entity.ChunkPos;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;

import java.util.List;
import java.util.Map;

/**
 * Read-only lag-source figures for one world.
 *
 * @param world           world name
 * @param totalEntities   items, XP orbs and mobs currently loaded
 * @param byCategory      count per entity group
 * @param topTypes        most common entity types, biggest first
 * @param busiestChunks   chunks with the most entities, biggest first
 * @param totalHoppers    hoppers in loaded chunks
 * @param hopperChunks    chunks with the most hoppers, biggest first
 */
public record DiagnosticReport(
        String world,
        int totalEntities,
        Map<EntityCategory, Integer> byCategory,
        List<TypeCount> topTypes,
        List<ChunkHotspot> busiestChunks,
        int totalHoppers,
        List<ChunkCount> hopperChunks) {

    public DiagnosticReport {
        byCategory = Map.copyOf(byCategory);
        topTypes = List.copyOf(topTypes);
        busiestChunks = List.copyOf(busiestChunks);
        hopperChunks = List.copyOf(hopperChunks);
    }

    public int count(EntityCategory category) {
        return byCategory.getOrDefault(category, 0);
    }

    public boolean isEmpty() {
        return totalEntities == 0 && totalHoppers == 0;
    }

    /** How many entities of one type. */
    public record TypeCount(String typeKey, int count) { }

    /** A chunk crowded with entities, and what mostly fills it. */
    public record ChunkHotspot(ChunkPos pos, int count, String topType) { }

    /** Any per-chunk count, used for hoppers. */
    public record ChunkCount(ChunkPos pos, int count) { }
}
