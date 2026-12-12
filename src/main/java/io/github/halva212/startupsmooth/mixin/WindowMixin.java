package io.github.halva212.startupsmooth.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.opengl.GlBackend;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.GpuBackend;
import io.github.halva212.startupsmooth.StartupWindow;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Window.class)
abstract class WindowMixin {
    @WrapMethod(method = "createGlfwWindow")
    private static long startupSmooth$createWindow(
            int width, int height, String title, long monitor, GpuBackend backend, Operation<Long> original) {
        if (!(backend instanceof GlBackend) || !StartupWindow.shouldHide(monitor)) {
            return original.call(width, height, title, monitor, backend);
        }

        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        try {
            long handle = original.call(width, height, title, monitor, backend);
            if (handle != 0L) {
                StartupWindow.recordHiddenWindow(handle);
            }
            return handle;
        } finally {
            GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_TRUE);
        }
    }
}
