package io.github.halva212.startupsmooth.mixin;

import io.github.halva212.startupsmooth.ZipResourceIndex;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FilePackResources.class)
abstract class FilePackResourcesMixin {
    @Shadow
    private String addPrefix(String path) {
        throw new AssertionError();
    }

    @Unique
    private ZipResourceIndex startupSmooth$index;

    @Redirect(method = "listResources", at = @At(value = "INVOKE",
            target = "Ljava/util/zip/ZipFile;entries()Ljava/util/Enumeration;"))
    private Enumeration<? extends ZipEntry> startupSmooth$indexEntries(
            ZipFile archive, PackType type, String namespace, String path, PackResources.ResourceOutput output) {
        if (path.isEmpty() || path.startsWith("/") || namespace.contains("/") || archive.size() < 256
                || Boolean.getBoolean("startupsmooth.disableZipIndex")) {
            return archive.entries();
        }

        int separator = path.indexOf('/');
        String baseFolder = separator < 0 ? path : path.substring(0, separator);
        String folder = addPrefix(type.getDirectory() + "/" + namespace + "/" + baseFolder + "/");
        return startupSmooth$getIndex(archive).entries(folder);
    }

    @Unique
    private synchronized ZipResourceIndex startupSmooth$getIndex(ZipFile archive) {
        if (startupSmooth$index == null || !startupSmooth$index.matches(archive)) {
            startupSmooth$index = new ZipResourceIndex(archive, addPrefix(""));
        }
        return startupSmooth$index;
    }

    @Inject(method = "close", at = @At("RETURN"))
    private synchronized void startupSmooth$clearIndex(CallbackInfo callback) {
        startupSmooth$index = null;
    }
}
