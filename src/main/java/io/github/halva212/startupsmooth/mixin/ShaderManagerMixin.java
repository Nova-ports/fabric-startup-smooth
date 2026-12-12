package io.github.halva212.startupsmooth.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderManager.class)
abstract class ShaderManagerMixin {
    @Unique
    private static final String APPLY = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V";

    @Unique
    private static final Set<String> WORLD_PIPELINES = Set.of(
            "pipeline/solid_terrain", "pipeline/cutout_terrain", "pipeline/translucent_terrain",
            "pipeline/armor_cutout_no_cull", "pipeline/armor_translucent",
            "pipeline/entity_solid", "pipeline/entity_solid_offset_forward",
            "pipeline/entity_cutout_cull", "pipeline/entity_cutout", "pipeline/entity_cutout_z_offset",
            "pipeline/entity_cutout_dissolve", "pipeline/entity_translucent",
            "pipeline/entity_translucent_emissive", "pipeline/entity_translucent_cull",
            "pipeline/entity_shadow", "pipeline/beacon_beam", "pipeline/beacon_beam_translucent",
            "pipeline/translucent_particle", "pipeline/opaque_particle", "pipeline/clouds", "pipeline/flat_clouds");

    @Unique
    private boolean startupSmooth$initialReload = true;

    @Unique
    private boolean startupSmooth$deferWorldShaders;

    @Unique
    private long startupSmooth$shaderStart;

    @Inject(method = APPLY, at = @At("HEAD"))
    private void startupSmooth$checkShaderSources(
            ShaderManager.Configs configs, ResourceManager resources, ProfilerFiller profiler, CallbackInfo callback) {
        startupSmooth$shaderStart = startupSmooth$initialReload && Boolean.getBoolean("startupsmooth.logStartupTimings")
                ? System.nanoTime() : 0L;
        startupSmooth$deferWorldShaders = startupSmooth$initialReload
                && !Boolean.getBoolean("startupsmooth.disableLazyWorldShaders")
                && !FabricLoader.getInstance().isModLoaded("iris")
                && resources.listResources("shaders", id -> "minecraft".equals(id.getNamespace()))
                    .values().stream().allMatch(resource -> "vanilla".equals(resource.sourcePackId()));
        startupSmooth$initialReload = false;
    }

    @Inject(method = APPLY, at = @At("RETURN"))
    private void startupSmooth$logTiming(
            ShaderManager.Configs configs, ResourceManager resources, ProfilerFiller profiler, CallbackInfo callback) {
        if (startupSmooth$shaderStart != 0L) {
            long millis = (System.nanoTime() - startupSmooth$shaderStart) / 1_000_000L;
            LogUtils.getLogger().info("Startup Smooth initial shader application: {} ms", millis);
        }
    }

    @Redirect(method = APPLY, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/RenderPipelines;getStaticPipelines()Ljava/util/List;"))
    private List<RenderPipeline> startupSmooth$menuPipelines() {
        List<RenderPipeline> pipelines = RenderPipelines.getStaticPipelines();
        if (!startupSmooth$deferWorldShaders) {
            return pipelines;
        }

        List<RenderPipeline> eager = pipelines.stream().filter(pipeline -> {
            var id = pipeline.getLocation();
            return !"minecraft".equals(id.getNamespace()) || !WORLD_PIPELINES.contains(id.getPath());
        }).toList();
        LogUtils.getLogger().info("Startup Smooth deferred {} world render pipelines", pipelines.size() - eager.size());
        return eager;
    }
}
