package com.example.ae2jeibridge.client;

import com.example.ae2jeibridge.net.FillBackpackC2SPacket;
import com.example.ae2jeibridge.net.SyncChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod.EventBusSubscriber(modid = "ae2_jei_bridge", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class JeiFillInteraction {
    private static final Logger LOGGER = LoggerFactory.getLogger("ae2-jei-bridge-fill");
    private JeiFillInteraction() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?>)) {
            return;
        }
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean spaceDown = minecraft.options.keyJump.isDown()
                || GLFW.glfwGetKey(minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_SPACE) == GLFW.GLFW_PRESS;
        if (!spaceDown) {
            return;
        }
        JeiBadgeRenderCache.Entry entry = JeiBadgeRenderCache.find(event.getScreen(), event.getMouseX(), event.getMouseY());
        LOGGER.info("Space-click: screen={} x={} y={} cacheHit={} remote={}",
                event.getScreen().getClass().getName(), event.getMouseX(), event.getMouseY(), entry != null,
                minecraft.getConnection() != null && SyncChannel.CHANNEL.isRemotePresent(minecraft.getConnection().getConnection()));
        if (entry == null || entry.stack().isEmpty()) {
            return;
        }
        ItemStack stack = entry.stack();
        var connection = minecraft.getConnection();
        if (connection != null && SyncChannel.CHANNEL.isRemotePresent(connection.getConnection())) {
            String nbt = stack.getTag() == null ? "" : stack.getTag().toString();
            SyncChannel.CHANNEL.sendToServer(new FillBackpackC2SPacket(
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), nbt));
            event.setCanceled(true);
        }
    }
}
