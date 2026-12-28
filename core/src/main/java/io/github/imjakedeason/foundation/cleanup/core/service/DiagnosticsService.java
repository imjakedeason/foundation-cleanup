package io.github.imjakedeason.foundation.cleanup.core.service;

import io.github.imjakedeason.foundation.cleanup.core.diagnostics.DiagnosticReport;
import io.github.imjakedeason.foundation.cleanup.core.diagnostics.Diagnostics;
import io.github.imjakedeason.foundation.cleanup.core.port.WorldView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Builds read-only reports for the loaded worlds. Call on the main server thread. */
public final class DiagnosticsService {

    /** Rows kept in each ranked list; views show fewer or all of them. */
    public static final int TOP_N = 10;

    private final Supplier<List<? extends WorldView>> worlds;

    public DiagnosticsService(Supplier<List<? extends WorldView>> worlds) {
        this.worlds = worlds;
    }

    public List<String> worldNames() {
        return worlds.get().stream().map(WorldView::name).toList();
    }

    /**
     * @param worldName a world to report on, matched ignoring case, or {@code null} for all worlds
     * @return one report per matching world; empty if the name matches none
     */
    public List<DiagnosticReport> reports(String worldName) {
        List<DiagnosticReport> reports = new ArrayList<>();
        for (WorldView world : worlds.get()) {
            if (worldName == null || world.name().equalsIgnoreCase(worldName)) {
                reports.add(Diagnostics.analyze(world.name(), world.snapshotEntities(), world.hopperCounts(), TOP_N));
            }
        }
        return reports;
    }
}
