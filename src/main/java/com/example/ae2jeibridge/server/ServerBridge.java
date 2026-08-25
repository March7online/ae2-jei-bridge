package com.example.ae2jeibridge.server;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.storage.IStorageService;
import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import com.example.ae2jeibridge.core.AeNetworkSnapshot;
import com.example.ae2jeibridge.net.SyncChannel;
import com.example.ae2jeibridge.net.SnapshotFullS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Collection;

/** Server tick orchestrator: scan grids, refresh snapshots, broadcast aggregates. */
public final class ServerBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("ae2-jei-bridge");
    private static final int REFRESH_INTERVAL_TICKS = 20;
    private static final int STALE_LIMIT_TICKS = 600;
    private static final long SUMMARY_LOG_INTERVAL_MS = 30_000;

    private static final ServerBridge INSTANCE = new ServerBridge();

    private final GridScanner scanner = new GridScanner();
    private final Ae2GridSnapshotReaderImpl reader = new Ae2GridSnapshotReaderImpl();
    private final AeNetworkRegistry registry = new AeNetworkRegistry();
    private final Map<UUID, CachedNetwork> cache = new HashMap<>();
    private final Map<String, Integer> lastDigest = new HashMap<>();
    private final Map<String, Long> lastSummaryLogMs = new HashMap<>();
    private final Set<String> forcedDimensions = new HashSet<>();
    private int lastNetworkCount = -1;
    private int tickCounter;
    private long sequence;

    private record CachedNetwork(AeNetworkSnapshot snapshot, long lastSuccessTick) {
    }

    public static ServerBridge get() {
        return INSTANCE;
    }

    public void fillBackpack(ServerPlayer player, String itemId, String nbtText) {
        ResourceLocation location = ResourceLocation.tryParse(itemId);
        if (location == null || !BuiltInRegistries.ITEM.containsKey(location)) {
            return;
        }
        CompoundTag tag = null;
        if (nbtText != null && !nbtText.isEmpty()) {
            try {
                tag = TagParser.parseTag(nbtText);
            } catch (Exception ignored) {
                return;
            }
        }
        AEItemKey requested = AEItemKey.of(BuiltInRegistries.ITEM.get(location), tag);
        long capacity = backpackCapacity(player, requested.toStack());
        LOGGER.info("Fill request item={} capacity={}", itemId, capacity);
        if (capacity <= 0) {
            return;
        }

        long remaining = capacity;
        long totalInserted = 0;
        String dimension = player.serverLevel().dimension().location().toString();
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        for (GridScanner.Anchor anchor : scanner.scan(server).getOrDefault(dimension, Map.of()).values()) {
            IGrid grid = gridOf(anchor);
            if (grid == null) {
                continue;
            }
            IStorageService storage = grid.getService(IStorageService.class);
            if (storage == null) {
                continue;
            }
            long extracted = storage.getInventory().extract(requested, remaining, Actionable.MODULATE, IActionSource.ofPlayer(player));
            if (extracted <= 0) {
                continue;
            }
            ItemStack extractedStack = requested.toStack((int) Math.min(extracted, Integer.MAX_VALUE));
            long inserted = extractedStack.getCount();
            if (!player.getInventory().add(extractedStack)) {
                inserted -= extractedStack.getCount();
                player.drop(extractedStack, false);
            }
            remaining -= inserted;
            totalInserted += inserted;
            if (remaining <= 0) {
                break;
            }
        }
        player.inventoryMenu.broadcastChanges();
        LOGGER.info("Fill completed item={} inserted={}", itemId, totalInserted);
    }

    private static long backpackCapacity(ServerPlayer player, ItemStack template) {
        long capacity = 0;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack existing = player.getInventory().getItem(slot);
            if (existing.isEmpty()) {
                capacity += template.getMaxStackSize();
            } else if (ItemStack.isSameItemSameTags(existing, template)) {
                capacity += Math.max(0, existing.getMaxStackSize() - existing.getCount());
            }
        }
        return capacity;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (++tickCounter % REFRESH_INTERVAL_TICKS != 0) {
            return;
        }
        MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            refresh(server);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            forcedDimensions.add(player.serverLevel().dimension().location().toString());
        }
    }

    private void refresh(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        Map<UUID, AeNetworkSnapshot> current = new HashMap<>();

        for (Map.Entry<String, Map<UUID, GridScanner.Anchor>> dimEntry : scanner.scan(server).entrySet()) {
            String dimensionKey = dimEntry.getKey();
            for (GridScanner.Anchor anchor : dimEntry.getValue().values()) {
                UUID id = anchor.networkId();
                IGrid grid = gridOf(anchor);
                if (grid == null) {
                    continue;
                }
                try {
                    AeNetworkSnapshot snapshot = reader.read(id, dimensionKey, grid);
                    current.put(id, snapshot);
                    cache.put(id, new CachedNetwork(snapshot, now));
                } catch (Exception e) {
                    CachedNetwork cached = cache.get(id);
                    if (cached != null && now - cached.lastSuccessTick() <= STALE_LIMIT_TICKS) {
                        current.put(id, cached.snapshot());
                    }
                }
            }
        }

        registry.clear();
        for (AeNetworkSnapshot snapshot : current.values()) {
            registry.register(snapshot);
        }

        if (current.size() != lastNetworkCount) {
            LOGGER.info("AE2 networks discovered: {} (was {})", current.size(), lastNetworkCount);
            lastNetworkCount = current.size();
        }

        broadcast(server);
    }

    private static IGrid gridOf(GridScanner.Anchor anchor) {
        var host = GridHelper.getNodeHost(anchor.level(), anchor.pos());
        var node = host == null ? null : host.getGridNode(net.minecraft.core.Direction.UP);
        return node == null ? null : node.getGrid();
    }

    private void broadcast(MinecraftServer server) {
        Set<String> playerDims = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            playerDims.add(player.serverLevel().dimension().location().toString());
        }
        for (String dimKey : playerDims) {
            AeNetworkSnapshot aggregated = registry.aggregate(dimKey);
            int digest = aggregated.items().hashCode();
            boolean force = forcedDimensions.remove(dimKey);
            Integer previous = lastDigest.get(dimKey);
            if (!force && previous != null && previous == digest) {
                continue;
            }
            lastDigest.put(dimKey, digest);
            long nowMs = System.currentTimeMillis();
            Long lastLogged = lastSummaryLogMs.get(dimKey);
            if (force || lastLogged == null || nowMs - lastLogged >= SUMMARY_LOG_INTERVAL_MS) {
                lastSummaryLogMs.put(dimKey, nowMs);
                LOGGER.info("Broadcast snapshot: dim={} networks={} items={} players={}",
                        dimKey, registry.size(), aggregated.items().size(),
                        server.getPlayerList().getPlayers().size());
            }
            SnapshotFullS2CPacket packet = new SnapshotFullS2CPacket(++sequence, dimKey, aggregated.items());
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.serverLevel().dimension().location().toString().equals(dimKey)) {
                    SyncChannel.sendTo(player, packet);
                }
            }
        }
    }
}
