package com.example.ae2jeibridge.server;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Discovers AE2 grids by scanning loaded chunks around players. Anchors are the
 * first grid-host block positions found for each distinct grid; they are
 * re-resolved every refresh cycle so unloaded or destroyed networks drop out.
 */
public final class GridScanner {
    /** Chebyshev chunk radius scanned around each player. */
    private static final int SCAN_RADIUS = 3;

    static UUID uuidFor(String dimensionKey, long packedPos) {
        return UUID.nameUUIDFromBytes((dimensionKey + ":" + packedPos).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public record Anchor(ServerLevel level, BlockPos pos, UUID networkId) {
    }

    /**
     * Re-scans around all players and returns one canonical anchor per distinct
     * live grid, grouped by dimension key.
     */
    public Map<String, Map<UUID, Anchor>> scan(MinecraftServer server) {
        Map<String, Map<Long, Anchor>> found = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerLevel level = player.serverLevel();
            String dimKey = level.dimension().location().toString();
            BlockPos center = player.blockPosition();
            int centerX = center.getX() >> 4;
            int centerZ = center.getZ() >> 4;
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(centerX + dx, centerZ + dz);
                    if (chunk == null) {
                        continue;
                    }
                    Map<Long, Anchor> dimAnchors = found.computeIfAbsent(dimKey, k -> new HashMap<>());
                    for (BlockPos pos : chunk.getBlockEntitiesPos()) {
                        IInWorldGridNodeHost host = GridHelper.getNodeHost(level, pos);
                        if (host == null) {
                            continue;
                        }
                        IGridNode node = host.getGridNode(Direction.UP);
                        IGrid grid = node == null ? null : node.getGrid();
                        if (grid == null) {
                            continue;
                        }
                        long packed = pos.asLong();
                        if (!dimAnchors.containsKey(packed)) {
                            UUID id = uuidFor(dimKey, packed);
                            dimAnchors.put(packed, new Anchor(level, pos.immutable(), id));
                        }
                    }
                }
            }
        }

        // Deduplicate anchors that belong to the same grid: keep the lowest position.
        Map<String, Map<UUID, Anchor>> canonical = new HashMap<>();
        for (Map.Entry<String, Map<Long, Anchor>> dimEntry : found.entrySet()) {
            IdentityHashMap<IGrid, Anchor> byGrid = new IdentityHashMap<>();
            Map<UUID, Anchor> result = new HashMap<>();
            for (Anchor anchor : dimEntry.getValue().values()) {
                IInWorldGridNodeHost host = GridHelper.getNodeHost(anchor.level(), anchor.pos());
                IGridNode node = host == null ? null : host.getGridNode(Direction.UP);
                IGrid grid = node == null ? null : node.getGrid();
                if (grid == null) {
                    continue;
                }
                Anchor existing = byGrid.get(grid);
                if (existing == null || anchor.pos().asLong() < existing.pos().asLong()) {
                    byGrid.put(grid, anchor);
                }
            }
            byGrid.values().forEach(a -> result.put(a.networkId(), a));
            canonical.put(dimEntry.getKey(), result);
        }
        return canonical;
    }
}
