package com.example.ae2jeibridge.client;

import com.example.ae2jeibridge.core.AeItemStatus;
import com.example.ae2jeibridge.core.AmountFormatter;
import com.example.ae2jeibridge.core.ItemIdentity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * Draws stock badges inside a 16x16 icon area at the given GUI coordinates.
 * Amount is right-aligned at the bottom-right; the craftable hint sits at the
 * bottom-left. The pose is reset to identity first because the coordinates are
 * absolute GUI-space values and the caller's pose may carry transforms.
 */
public final class AeBadgeDrawer {
    private static final float SCALE = 0.5F;

    private AeBadgeDrawer() {
    }

    public static void drawBadge(GuiGraphics guiGraphics, ItemStack stack, int x, int y) {
        AeItemStatus status = lookup(stack);
        if (status == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        var font = minecraft.font;
        var pose = guiGraphics.pose();
        pose.pushPose();
        try {
            pose.setIdentity();
            pose.translate(0.0D, 0.0D, 200.0D);
            pose.scale(SCALE, SCALE, 1.0F);
            int baseY = y * 2 + (int) (16 / SCALE) - font.lineHeight - 1;

            if (status.storedAmount() > 0) {
                String text = AmountFormatter.format(status.storedAmount());
                int rightX = x * 2 + (int) (16 / SCALE) - font.width(text) - 2;
                guiGraphics.fill(rightX - 1, baseY - 1, rightX + font.width(text) + 1, baseY + font.lineHeight, 0x66000000);
                guiGraphics.drawString(font, text, rightX, baseY, 0xFFFFFF, true);
            }
            if (status.storedAmount() == 0 && status.craftable()) {
                guiGraphics.fill(x * 2 + 1, baseY - 1, x * 2 + 1 + font.width("craft") + 1, baseY + font.lineHeight, 0x66000000);
                guiGraphics.drawString(font, "craft", x * 2 + 2, baseY, 0x55FF55, true);
            }
        } finally {
            pose.popPose();
        }
    }

    public static boolean isCraftableOnly(ItemStack stack) {
        AeItemStatus status = lookup(stack);
        return status != null && status.storedAmount() == 0 && status.craftable();
    }

    private static AeItemStatus lookup(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        var tag = stack.getTag();
        String nbt = tag == null ? "" : tag.toString();
        return ClientSnapshotStore.get().items().get(new ItemIdentity(itemId, nbt));
    }
}
