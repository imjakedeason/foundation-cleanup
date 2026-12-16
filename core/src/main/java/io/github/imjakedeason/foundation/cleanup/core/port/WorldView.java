package io.github.imjakedeason.foundation.cleanup.core.port;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * One loaded world, as the platform exposes it. Implementations must be called
 * on the thread that owns the world (the main server thread).
 */
public interface WorldView {

    String name();

    /** Snapshots of every removable-candidate entity currently loaded. Players are excluded. */
    List<EntitySnapshot> snapshotEntities();

    /**
     * Removes the given entities.
     *
     * @return how many were actually removed (some may already be gone)
     */
    int remove(Collection<UUID> ids);
}
