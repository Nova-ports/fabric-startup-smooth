package io.github.halva212.startupsmooth.mixin;

import com.mojang.blaze3d.platform.Window;
import com.mojang.logging.LogUtils;
import io.github.halva212.startupsmooth.StartupWindow;
import java.lang.management.ManagementFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Shadow
    public Screen screen;

    @Shadow
    public abstract Window getWindow();

    @Shadow
    public abstract Overlay getOverlay();

    @Unique
    private boolean startupSmooth$loggedTitleReady;

    @Inject(method = "run", at = @At("HEAD"))
    private void startupSmooth$showWindow(CallbackInfo callback) {
        StartupWindow.showAtRenderLoop(getWindow().handle());
    }

    @Inject(method = "runTick", at = @At("HEAD"))
    private void startupSmooth$recordTitleReady(boolean renderLevel, CallbackInfo callback) {
        if (!startupSmooth$loggedTitleReady && screen instanceof TitleScreen && getOverlay() == null) {
            startupSmooth$loggedTitleReady = true;
            LogUtils.getLogger().info("Startup Smooth: title screen ready after {} ms JVM uptime",
                    ManagementFactory.getRuntimeMXBean().getUptime());
        }
    }
}
