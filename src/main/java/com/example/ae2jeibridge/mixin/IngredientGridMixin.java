package com.example.ae2jeibridge.mixin;

import com.example.ae2jeibridge.client.JeiBadgeRenderCache;
import mezz.jei.gui.overlay.IngredientGridWithNavigation;
import mezz.jei.gui.overlay.IngredientListSlot;
import mezz.jei.gui.overlay.elements.IElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * Captures visible slot badges while JEI renders (too early to draw them here:
 * JEI paints its item icons afterwards in ScreenEvent.Render). The captured
 * badges are drawn by JeiBadgeLateRenderer in the same event at LOWEST
 * priority, which the color-marker experiment proved renders above icons.
 */
@Mixin(IngredientGridWithNavigation.class)
public abstract class IngredientGridMixin {
    private static boolean ae2bridge$loggedFirstDraw;

    @Inject(method = "draw(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            at = @At("TAIL"), remap = false)
    private void ae2bridge$captureBadges(Minecraft minecraft, GuiGraphics guiGraphics, int mouseX, int mouseY,
                                         float partialTick, CallbackInfo ci) {
        try {
            if (!ae2bridge$loggedFirstDraw) {
                ae2bridge$loggedFirstDraw = true;
                System.out.println("[ae2-jei-bridge] badge capture attached; snapshotItems="
                        + com.example.ae2jeibridge.client.ClientSnapshotStore.get().items().size());
            }
            long frameMs = System.currentTimeMillis();
            IngredientGridWithNavigation self = (IngredientGridWithNavigation) (Object) this;
            for (IngredientListSlot slot : self.getSlots().toList()) {
                ItemStack stack = itemStackOf(slot);
                if (stack == null) {
                    continue;
                }
                var area = slot.getRenderArea();
                JeiBadgeRenderCache.add(frameMs, minecraft.screen, area.getX(), area.getY(), stack.copy());
            }
        } catch (Throwable ignored) {
            // Overlay must never break JEI rendering.
        }
    }

    private static ItemStack itemStackOf(IngredientListSlot slot) {
        Optional<IElement<?>> element = slot.getOptionalElement();
        if (element.isEmpty()) {
            return null;
        }
        return element.get().getTypedIngredient().getItemStack().orElse(null);
    }
}
