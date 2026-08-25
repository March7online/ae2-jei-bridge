package com.example.ae2jeibridge.net;

import com.example.ae2jeibridge.client.ClientSnapshotStore;
import com.example.ae2jeibridge.core.AeItemStatus;
import com.example.ae2jeibridge.core.AeNetworkSnapshot;
import com.example.ae2jeibridge.core.ItemIdentity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** Full aggregated snapshot for one dimension, sent server-to-client. */
public record SnapshotFullS2CPacket(long sequence, String dimension, Map<ItemIdentity, AeItemStatus> items) {
    private static final int MAX_ENTRIES = 262144;
    private static final int MAX_ITEM_ID_LENGTH = 512;
    private static final int MAX_NBT_LENGTH = 2097152;

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarLong(sequence);
        buf.writeUtf(dimension, 256);
        buf.writeVarInt(items.size());
        for (Map.Entry<ItemIdentity, AeItemStatus> entry : items.entrySet()) {
            ItemIdentity identity = entry.getKey();
            AeItemStatus status = entry.getValue();
            buf.writeUtf(identity.itemId(), MAX_ITEM_ID_LENGTH);
            String nbt = identity.normalizedNbt();
            buf.writeBoolean(!nbt.isEmpty());
            if (!nbt.isEmpty()) {
                buf.writeUtf(nbt, MAX_NBT_LENGTH);
            }
            buf.writeLong(status.storedAmount());
            buf.writeBoolean(status.craftable());
        }
    }

    public static SnapshotFullS2CPacket decode(FriendlyByteBuf buf) {
        long sequence = buf.readVarLong();
        String dimension = buf.readUtf(256);
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_ENTRIES) {
            throw new IllegalArgumentException("Snapshot entry count out of range: " + count);
        }
        Map<ItemIdentity, AeItemStatus> items = new HashMap<>(count);
        for (int i = 0; i < count; i++) {
            String itemId = buf.readUtf(MAX_ITEM_ID_LENGTH);
            boolean hasNbt = buf.readBoolean();
            String nbt = hasNbt ? buf.readUtf(MAX_NBT_LENGTH) : "";
            long amount = buf.readLong();
            if (amount < 0) {
                throw new IllegalArgumentException("Negative stored amount");
            }
            boolean craftable = buf.readBoolean();
            items.put(new ItemIdentity(itemId, nbt), new AeItemStatus(amount, craftable));
        }
        return new SnapshotFullS2CPacket(sequence, dimension, items);
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientSnapshotStore.get()
                .replaceIfNewer(new AeNetworkSnapshot(UUID.nameUUIDFromBytes(
                        dimension.getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                        dimension,
                        items,
                        sequence)));
        context.setPacketHandled(true);
    }
}
