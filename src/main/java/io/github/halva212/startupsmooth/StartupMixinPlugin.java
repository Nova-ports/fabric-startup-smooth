package io.github.halva212.startupsmooth;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class StartupMixinPlugin implements IMixinConfigPlugin {
    private static final String FADE_MIXIN = "io.github.halva212.startupsmooth.mixin.LoadingOverlayMixin";

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return !FADE_MIXIN.equals(mixinClassName)
                || !(FabricLoader.getInstance().isModLoaded("dark-loading-screen")
                    || Boolean.getBoolean("startupsmooth.disableFastFade"));
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
