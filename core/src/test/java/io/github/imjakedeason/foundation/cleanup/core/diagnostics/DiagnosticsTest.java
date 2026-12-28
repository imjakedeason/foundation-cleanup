package io.github.imjakedeason.foundation.cleanup.core.diagnostics;

import io.github.imjakedeason.foundation.cleanup.core.diagnostics.DiagnosticReport.ChunkCount;
import io.github.imjakedeason.foundation.cleanup.core.entity.ChunkPos;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;
import io.github.imjakedeason.foundation.cleanup.core.entity.Traits;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagnosticsTest {

    private static EntitySnapshot entity(String type, EntityCategory category, int chunkX, int chunkZ) {
        return new EntitySnapshot(UUID.randomUUID(), type, category, "world", chunkX, chunkZ, 0, Traits.NONE);
    }

    private static List<EntitySnapshot> many(int n, String type, EntityCategory category, int chunkX, int chunkZ) {
        List<EntitySnapshot> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(entity(type, category, chunkX, chunkZ));
        }
        return list;
    }

    @Test
    void emptyWorldGivesAnEmptyReport() {
        DiagnosticReport report = Diagnostics.analyze("world", List.of(), Map.of(), 5);

        assertTrue(report.isEmpty());
        assertEquals(0, report.count(EntityCategory.ITEM));
    }

    @Test
    void countsPerCategoryAndRanksTypes() {
        List<EntitySnapshot> all = new ArrayList<>();
        all.addAll(many(5, "minecraft:cow", EntityCategory.PASSIVE, 0, 0));
        all.addAll(many(3, "minecraft:item", EntityCategory.ITEM, 0, 0));
        all.addAll(many(1, "minecraft:zombie", EntityCategory.HOSTILE, 1, 1));

        DiagnosticReport report = Diagnostics.analyze("world", all, Map.of(), 2);

        assertEquals(9, report.totalEntities());
        assertEquals(5, report.count(EntityCategory.PASSIVE));
        assertEquals(3, report.count(EntityCategory.ITEM));
        assertEquals(2, report.topTypes().size());
        assertEquals("minecraft:cow", report.topTypes().get(0).typeKey());
        assertEquals("minecraft:item", report.topTypes().get(1).typeKey());
    }

    @Test
    void busiestChunksNameTheirDominantType() {
        List<EntitySnapshot> all = new ArrayList<>();
        all.addAll(many(6, "minecraft:chicken", EntityCategory.PASSIVE, 2, -3));
        all.addAll(many(1, "minecraft:cow", EntityCategory.PASSIVE, 2, -3));
        all.addAll(many(2, "minecraft:pig", EntityCategory.PASSIVE, 9, 9));

        DiagnosticReport report = Diagnostics.analyze("world", all, Map.of(), 5);

        assertEquals(2, report.busiestChunks().size());
        assertEquals(new ChunkPos(2, -3), report.busiestChunks().get(0).pos());
        assertEquals(7, report.busiestChunks().get(0).count());
        assertEquals("minecraft:chicken", report.busiestChunks().get(0).topType());
    }

    @Test
    void hoppersAreTotalledAndRanked() {
        Map<ChunkPos, Integer> hoppers = Map.of(
                new ChunkPos(0, 0), 4,
                new ChunkPos(1, 0), 20,
                new ChunkPos(5, 5), 0);

        DiagnosticReport report = Diagnostics.analyze("world", List.of(), hoppers, 5);

        assertEquals(24, report.totalHoppers());
        assertEquals(List.of(new ChunkCount(new ChunkPos(1, 0), 20), new ChunkCount(new ChunkPos(0, 0), 4)),
                report.hopperChunks());
        assertTrue(!report.isEmpty());
    }

    @Test
    void listsAreCappedAtTopN() {
        List<EntitySnapshot> all = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            all.addAll(many(i + 1, "minecraft:type" + i, EntityCategory.OTHER, i, 0));
        }

        DiagnosticReport report = Diagnostics.analyze("world", all, Map.of(), 3);

        assertEquals(3, report.topTypes().size());
        assertEquals(3, report.busiestChunks().size());
        assertEquals(8, report.topTypes().get(0).count());
    }

    @Test
    void chunkCentreIsInBlockCoordinates() {
        assertEquals(40, new ChunkPos(2, -3).centerBlockX());
        assertEquals(-40, new ChunkPos(2, -3).centerBlockZ());
    }
}
