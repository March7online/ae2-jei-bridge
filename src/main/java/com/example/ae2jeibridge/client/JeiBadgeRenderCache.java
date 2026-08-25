package com.example.ae2jeibridge.client;

import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.screens.Screen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Slot badges captured during JEI's tooltip phase and consumed later in
 * ScreenEvent.Render (after JEI draws its icons), so badges always render on
 * top of the item textures.
 */
public final class JeiBadgeRenderCache {
    public record Entry(long frameMs, Screen screen, int x, int y, ItemStack stack) {
    }

    private static final Map<Long, Entry> PENDING = new LinkedHashMap<>();
    private static long lastCaptureMs;
    private static final long STALE_MS = 60;

    private JeiBadgeRenderCache() {
    }

    public static synchronized void add(long frameMs, Screen screen, int x, int y, ItemStack stack) {
        // A gap means JEI started a new render frame; never mix slot geometry
        // from the previous layout pass into the current one.
        if (lastCaptureMs != 0 && frameMs - lastCaptureMs > 10) {
            PENDING.clear();
        }
        long key = (((long) x) << 32) ^ (y & 0xFFFFFFFFL);
        PENDING.put(key, new Entry(frameMs, screen, x, y, stack));
        lastCaptureMs = frameMs;
    }

    public static synchronized List<Entry> snapshot(Screen screen) {
        if (System.currentTimeMillis() - lastCaptureMs > STALE_MS) {
            PENDING.clear();
            return List.of();
        }
        return PENDING.values().stream().filter(entry -> entry.screen() == screen).toList();
    }

    public static synchronized Entry find(Screen screen, double mouseX, double mouseY) {
        if (System.currentTimeMillis() - lastCaptureMs > STALE_MS) {
            PENDING.clear();
            return null;
        }
        for (Entry entry : PENDING.values()) {
            if (entry.screen() == screen && mouseX >= entry.x() && mouseX < entry.x() + 16
                    && mouseY >= entry.y() && mouseY < entry.y() + 16) {
                return entry;
            }
        }
        return null;
    }

    public static synchronized void clear() {
        PENDING.clear();
        lastCaptureMs = 0;
    }
}
