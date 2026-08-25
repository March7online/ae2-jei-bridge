package com.example.ae2jeibridge.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Optional;

/**
 * Renders the cached badges at the very end of the screen render pass, after
 * JEI has drawn its item icons, so badges are never covered by textures.
 */
@Mod.EventBusSubscriber(modid = "ae2_jei_bridge", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class JeiBadgeLateRenderer {
    private JeiBadgeLateRenderer() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenRender(ScreenEvent.Render event) {
        List<JeiBadgeRenderCache.Entry> entries = JeiBadgeRenderCache.snapshot(event.getScreen());
        if (entries.isEmpty()) {
            return;
        }
        GuiGraphics guiGraphics = event.getGuiGraphics();
        for (JeiBadgeRenderCache.Entry entry : entries) {
            AeBadgeDrawer.drawBadge(guiGraphics, entry.stack(), entry.x(), entry.y());
        }
    }

    public static void drawCraftableTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        Minecraft minecraft = Minecraft.getInstance();
        guiGraphics.renderTooltip(minecraft.font,
                List.of(Component.translatable("ae2_jei_bridge.tooltip.craftable")
                        .withStyle(ChatFormatting.GREEN)),
                Optional.<TooltipComponent>empty(),
                mouseX,
                mouseY + 18);
    }
}
