package io.github.halva212.startupsmooth;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NativePreloader implements PreLaunchEntrypoint {
    private static final Logger LOGGER = LoggerFactory.getLogger("Startup Smooth");
    private static final String RESOURCE = "/startup-smooth/native/windows-x64/startup-smooth-preload.exe";

    @Override
    public void onPreLaunch() {
        String system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String architecture = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        if (Boolean.getBoolean("startupsmooth.disableNativePreload") || !system.startsWith("windows")
                || !(architecture.equals("amd64") || architecture.equals("x86_64"))) {
            return;
        }

        Path gameDir = FabricLoader.getInstance().getGameDir();
        Thread.ofPlatform().daemon().name("Startup Smooth preloader").start(() -> preload(gameDir));
    }

    private static void preload(Path gameDir) {
        Path executable = null;
        Process child = null;
        try (var source = NativePreloader.class.getResourceAsStream(RESOURCE)) {
            if (source == null) {
                LOGGER.debug("Native preloader is absent from this build");
                return;
            }
            executable = Files.createTempFile("startup-smooth-preload-", ".exe");
            Files.copy(source, executable, StandardCopyOption.REPLACE_EXISTING);
            child = new ProcessBuilder(executable.toString(), "--during-startup", gameDir.toString())
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            if (child.waitFor(3, TimeUnit.SECONDS) && child.exitValue() == 0) {
                LOGGER.info("Rust startup preloader finished");
            }
        } catch (IOException | SecurityException error) {
            LOGGER.debug("Native preloader unavailable", error);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        } finally {
            if (child != null && child.isAlive()) {
                child.destroyForcibly();
            }
            if (executable != null) {
                try {
                    Files.deleteIfExists(executable);
                } catch (IOException | SecurityException ignored) {
                    try {
                        executable.toFile().deleteOnExit();
                    } catch (SecurityException denied) {
                        LOGGER.debug("Could not schedule preloader cleanup", denied);
                    }
                }
            }
        }
    }
}
