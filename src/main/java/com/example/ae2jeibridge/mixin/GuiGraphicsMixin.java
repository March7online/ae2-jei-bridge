package com.example.ae2jeibridge.mixin;

import com.example.ae2jeibridge.client.AeBadgeDrawer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the badge immediately after vanilla/AE2 item overlay rendering. */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {
    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At("TAIL"), remap = true, require = 0)
    private void ae2bridge$drawOverlay(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
        AeBadgeDrawer.drawBadge((GuiGraphics) (Object) this, stack, x, y);
    }

    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"), remap = true, require = 0)
    private void ae2bridge$drawOverlayWithText(Font font, ItemStack stack, int x, int y, String text,
                                                CallbackInfo ci) {
        AeBadgeDrawer.drawBadge((GuiGraphics) (Object) this, stack, x, y);
    }
}
