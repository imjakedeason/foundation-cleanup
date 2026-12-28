package io.github.imjakedeason.foundation.cleanup.fabric;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;
import io.github.imjakedeason.foundation.cleanup.core.port.WorldView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** A loaded dimension seen through the {@code core} port. Use on the server thread only. */
final class FabricWorldView implements WorldView {

    private final ServerLevel level;
    private final String name;

    FabricWorldView(ServerLevel level) {
        this.level = level;
        this.name = dimensionName(level);
    }

    /** "overworld", "the_nether", "the_end"; other namespaces keep their prefix. */
    private static String dimensionName(ServerLevel level) {
        // ResourceKey prints as "ResourceKey[minecraft:dimension / minecraft:overworld]".
        String text = level.dimension().toString();
        int slash = text.lastIndexOf(" / ");
        String id = slash >= 0 ? text.substring(slash + 3, text.length() - 1) : text;
        return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<EntitySnapshot> snapshotEntities() {
        List<EntitySnapshot> snapshots = new ArrayList<>();
        for (Entity entity : level.getEntities(EntityTypeTest.forClass(Entity.class), e -> true)) {
            EntityMapper.snapshot(entity, name).ifPresent(snapshots::add);
        }
        return snapshots;
    }

    @Override
    public int remove(Collection<UUID> ids) {
        int removed = 0;
        for (UUID id : ids) {
            Entity entity = level.getEntity(id);
            if (entity != null && !entity.isRemoved()) {
                entity.discard();
                removed++;
            }
        }
        return removed;
    }
}
