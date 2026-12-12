package io.github.halva212.startupsmooth.mixin;

import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
    @Shadow @Final private boolean fadeIn;

    @ModifyConstant(method = "extractRenderState", constant = @Constant(floatValue = 1000.0F))
    private float startupSmooth$shortenTransition(float vanillaDuration) {
        return fadeIn || Boolean.getBoolean("startupsmooth.disableFastFade") ? vanillaDuration : 150.0F;
    }
}
