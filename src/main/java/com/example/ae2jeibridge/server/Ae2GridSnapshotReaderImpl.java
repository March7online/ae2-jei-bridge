package com.example.ae2jeibridge.server;

import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.ICraftingService;
import appeng.api.networking.storage.IStorageService;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import com.example.ae2jeibridge.core.AeItemStatus;
import com.example.ae2jeibridge.core.AeNetworkSnapshot;
import com.example.ae2jeibridge.core.ItemIdentity;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Ae2GridSnapshotReaderImpl implements AeNetworkSnapshotReader {
    @Override
    public AeNetworkSnapshot read(UUID networkId, String dimension, Object gridHandle) {
        IGrid grid = (IGrid) gridHandle;
        IStorageService storage = grid.getService(IStorageService.class);
        ICraftingService crafting = grid.getService(ICraftingService.class);

        KeyCounter available = storage.getInventory().getAvailableStacks();
        Map<ItemIdentity, AeItemStatus> items = new HashMap<>();
        for (Object2LongMap.Entry<AEKey> entry : available) {
            AEKey key = entry.getKey();
            if (!(key instanceof AEItemKey itemKey)) {
                continue;
            }
            Item item = itemKey.getItem();
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
            CompoundTag tag = itemKey.getTag();
            String nbt = tag == null ? "" : tag.toString();
            long amount = entry.getLongValue();
            boolean craftable = crafting != null && crafting.isCraftable(key);
            items.merge(new ItemIdentity(itemId.toString(), nbt),
                    new AeItemStatus(amount, craftable),
                    (a, b) -> a.storedAmount() >= b.storedAmount() ? a : b);
        }

        // Craftable items with zero stock are not in the storage counter; add them
        // so the client can show the craftable hint.
        if (crafting != null) {
            for (AEKey key : crafting.getCraftables(k -> true)) {
                if (!(key instanceof AEItemKey itemKey)) {
                    continue;
                }
                Item item = itemKey.getItem();
                ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
                CompoundTag tag = itemKey.getTag();
                String nbt = tag == null ? "" : tag.toString();
                items.putIfAbsent(new ItemIdentity(itemId.toString(), nbt), new AeItemStatus(0, true));
            }
        }
        return new AeNetworkSnapshot(networkId, dimension, items, 0);
    }
}
