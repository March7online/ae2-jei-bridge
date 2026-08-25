package com.example.ae2jeibridge;

import com.example.ae2jeibridge.net.SyncChannel;
import com.example.ae2jeibridge.server.ServerBridge;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.network.NetworkConstants;

@Mod(Ae2JeiBridge.MOD_ID)
public final class Ae2JeiBridge {
    public static final String MOD_ID = "ae2_jei_bridge";

    public Ae2JeiBridge() {
        ModLoadingContext.get().registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(
                        () -> NetworkConstants.IGNORESERVERONLY,
                        (remoteVersion, isServer) -> true));
        SyncChannel.register();
        MinecraftForge.EVENT_BUS.register(ServerBridge.get());
    }
}
