package com.example.ae2jeibridge.client;

import com.example.ae2jeibridge.Ae2JeiBridge;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Clears cached snapshots when leaving a server or world. */
@Mod.EventBusSubscriber(modid = Ae2JeiBridge.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientSnapshotStore.get().clear();
        JeiBadgeRenderCache.clear();
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        JeiBadgeRenderCache.clear();
    }
}
