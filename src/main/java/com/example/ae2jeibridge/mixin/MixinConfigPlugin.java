package com.example.ae2jeibridge.mixin;

import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Loads mixins only when JEI is installed, so the mod stays functional without it. */
public class MixinConfigPlugin implements IMixinConfigPlugin {
    private static final String TARGET_CLASS = "mezz.jei.gui.overlay.IngredientGrid";
    private static boolean decided;

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        // ModList is not reliably initialized during mixin evaluation; detect JEI by
        // attempting to resolve its class instead.
        boolean present = isJeiPresent();
        if (!decided) {
            decided = true;
            System.out.println("[ae2-jei-bridge] JEI target class present: " + present);
        }
        return present;
    }

    private static boolean isJeiPresent() {
        try {
            Class.forName(TARGET_CLASS, false, MixinConfigPlugin.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return List.of();
    }

    @Override
    public void preApply(String targetClassName, org.objectweb.asm.tree.ClassNode targetClass,
                         String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, org.objectweb.asm.tree.ClassNode targetClass,
                          String mixinClassName, IMixinInfo mixinInfo) {
    }
}
