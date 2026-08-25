package com.example.ae2jeibridge.net;

import appeng.api.stacks.AEItemKey;
import com.example.ae2jeibridge.server.ServerBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public record FillBackpackC2SPacket(String itemId, String nbt) {
    private static final Logger LOGGER = LoggerFactory.getLogger("ae2-jei-bridge-fill");
    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(itemId, 512);
        buf.writeUtf(nbt == null ? "" : nbt, 2_000_000);
    }

    public static FillBackpackC2SPacket decode(FriendlyByteBuf buf) {
        return new FillBackpackC2SPacket(buf.readUtf(512), buf.readUtf(2_000_000));
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) {
                LOGGER.info("Received fill request: player={} item={}", context.getSender().getGameProfile().getName(), itemId);
                ServerBridge.get().fillBackpack(context.getSender(), itemId, nbt);
            }
        });
        context.setPacketHandled(true);
    }
}
