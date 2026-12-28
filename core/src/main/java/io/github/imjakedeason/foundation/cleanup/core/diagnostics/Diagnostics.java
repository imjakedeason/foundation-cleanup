package io.github.imjakedeason.foundation.cleanup.core.diagnostics;

import io.github.imjakedeason.foundation.cleanup.core.diagnostics.DiagnosticReport.ChunkCount;
import io.github.imjakedeason.foundation.cleanup.core.diagnostics.DiagnosticReport.ChunkHotspot;
import io.github.imjakedeason.foundation.cleanup.core.diagnostics.DiagnosticReport.TypeCount;
import io.github.imjakedeason.foundation.cleanup.core.entity.ChunkPos;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pure analysis behind {@code /cleanup diagnose}. It reads snapshots and never touches a world. */
public final class Diagnostics {

    private Diagnostics() { }

    /**
     * @param hoppers hopper count per chunk
     * @param topN    how many rows each ranked list keeps
     */
    public static DiagnosticReport analyze(String world, Iterable<EntitySnapshot> entities,
                                           Map<ChunkPos, Integer> hoppers, int topN) {
        Map<EntityCategory, Integer> byCategory = new EnumMap<>(EntityCategory.class);
        Map<String, Integer> byType = new HashMap<>();
        Map<ChunkPos, Map<String, Integer>> byChunk = new HashMap<>();
        int total = 0;

        for (EntitySnapshot e : entities) {
            total++;
            byCategory.merge(e.category(), 1, Integer::sum);
            byType.merge(e.typeKey(), 1, Integer::sum);
            byChunk.computeIfAbsent(new ChunkPos(e.chunkX(), e.chunkZ()), k -> new HashMap<>())
                    .merge(e.typeKey(), 1, Integer::sum);
        }

        List<TypeCount> topTypes = byType.entrySet().stream()
                .map(en -> new TypeCount(en.getKey(), en.getValue()))
                .sorted(Comparator.comparingInt(TypeCount::count).reversed().thenComparing(TypeCount::typeKey))
                .limit(topN)
                .toList();

        List<ChunkHotspot> busiest = byChunk.entrySet().stream()
                .map(en -> hotspot(en.getKey(), en.getValue()))
                .sorted(Comparator.comparingInt(ChunkHotspot::count).reversed().thenComparing(Diagnostics::posOrder))
                .limit(topN)
                .toList();

        int totalHoppers = hoppers.values().stream().mapToInt(Integer::intValue).sum();
        List<ChunkCount> hopperChunks = hoppers.entrySet().stream()
                .filter(en -> en.getValue() > 0)
                .map(en -> new ChunkCount(en.getKey(), en.getValue()))
                .sorted(Comparator.comparingInt(ChunkCount::count).reversed()
                        .thenComparingInt((ChunkCount c) -> c.pos().x()).thenComparingInt(c -> c.pos().z()))
                .limit(topN)
                .toList();

        return new DiagnosticReport(world, total, byCategory, topTypes, busiest, totalHoppers, hopperChunks);
    }

    private static ChunkHotspot hotspot(ChunkPos pos, Map<String, Integer> types) {
        int count = types.values().stream().mapToInt(Integer::intValue).sum();
        String top = types.entrySet().stream()
                .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
                .orElseThrow().getKey();
        return new ChunkHotspot(pos, count, top);
    }

    private static String posOrder(ChunkHotspot h) {
        return String.format("%012d,%012d", h.pos().x() + 1_000_000_000L, h.pos().z() + 1_000_000_000L);
    }
}
