package io.github.halva212.startupsmooth.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.datafixers.DSL;
import com.mojang.logging.LogUtils;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.main.Main;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Main.class)
abstract class ClientMainMixin {
    @WrapOperation(method = "main", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/datafix/DataFixers;optimize(Ljava/util/Set;)Ljava/util/concurrent/CompletableFuture;"))
    private static CompletableFuture<?> startupSmooth$deferDataFixerWarmup(
            Set<DSL.TypeReference> types, Operation<CompletableFuture<?>> optimize) {
        var loader = FabricLoader.getInstance();
        if (Boolean.getBoolean("startupsmooth.disableLazyDataFixer")
                || loader.isModLoaded("modernfix") || loader.isModLoaded("lazydfu")) {
            return optimize.call(types);
        }
        LogUtils.getLogger().info("Startup Smooth deferred eager DataFixerUpper optimization");
        return CompletableFuture.completedFuture(null);
    }
}
