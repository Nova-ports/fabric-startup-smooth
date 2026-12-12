package io.github.halva212.startupsmooth.mixin;

import com.mojang.blaze3d.platform.Window;
import io.github.halva212.startupsmooth.StartupWindow;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Shadow
    public abstract Window getWindow();

    @Inject(method = "run", at = @At("HEAD"))
    private void startupSmooth$showWindow(CallbackInfo callback) {
        StartupWindow.showAtRenderLoop(getWindow().handle());
    }
}
