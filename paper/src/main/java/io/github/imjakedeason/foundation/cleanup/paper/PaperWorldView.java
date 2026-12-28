package io.github.imjakedeason.foundation.cleanup.paper;

import io.github.imjakedeason.foundation.cleanup.core.entity.ChunkPos;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;
import io.github.imjakedeason.foundation.cleanup.core.port.WorldView;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.Hopper;
import org.bukkit.entity.Entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A loaded Paper world seen through the {@code core} port. Use on the main server thread only. */
final class PaperWorldView implements WorldView {

    private final World world;

    PaperWorldView(World world) {
        this.world = world;
    }

    @Override
    public String name() {
        return world.getName();
    }

    @Override
    public List<EntitySnapshot> snapshotEntities() {
        List<EntitySnapshot> snapshots = new ArrayList<>();
        for (Entity entity : world.getEntities()) {
            EntityMapper.snapshot(entity).ifPresent(snapshots::add);
        }
        return snapshots;
    }

    @Override
    public Map<ChunkPos, Integer> hopperCounts() {
        Map<ChunkPos, Integer> counts = new HashMap<>();
        for (Chunk chunk : world.getLoadedChunks()) {
            int hoppers = 0;
            for (BlockState state : chunk.getTileEntities(false)) {
                if (state instanceof Hopper) {
                    hoppers++;
                }
            }
            if (hoppers > 0) {
                counts.put(new ChunkPos(chunk.getX(), chunk.getZ()), hoppers);
            }
        }
        return counts;
    }

    @Override
    public int remove(Collection<UUID> ids) {
        int removed = 0;
        for (UUID id : ids) {
            Entity entity = world.getEntity(id);
            if (entity != null && entity.isValid()) {
                entity.remove();
                removed++;
            }
        }
        return removed;
    }
}
