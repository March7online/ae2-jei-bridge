package com.example.ae2jeibridge.net;

import com.example.ae2jeibridge.Ae2JeiBridge;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.Connection;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkConstants;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class SyncChannel {
    private static final String PROTOCOL_VERSION = "1";
    private static int messageId;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Ae2JeiBridge.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            SyncChannel::acceptVersion,
            SyncChannel::acceptVersion);

    private SyncChannel() {
    }

    public static void register() {
        CHANNEL.registerMessage(messageId++, SnapshotFullS2CPacket.class,
                SnapshotFullS2CPacket::encode,
                SnapshotFullS2CPacket::decode,
                SnapshotFullS2CPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(messageId++, FillBackpackC2SPacket.class,
                FillBackpackC2SPacket::encode,
                FillBackpackC2SPacket::decode,
                FillBackpackC2SPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    private static boolean acceptVersion(String version) {
        return PROTOCOL_VERSION.equals(version)
                || NetworkConstants.IGNORESERVERONLY.equals(version);
    }

    public static void sendTo(ServerPlayer player, SnapshotFullS2CPacket packet) {
        Connection connection = player.connection.connection;
        if (CHANNEL.isRemotePresent(connection)) {
            CHANNEL.sendTo(packet, connection, NetworkDirection.PLAY_TO_CLIENT);
        }
    }

}
