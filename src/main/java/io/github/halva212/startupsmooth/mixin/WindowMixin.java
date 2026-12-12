package io.github.halva212.startupsmooth.mixin;

import com.mojang.blaze3d.platform.Window;
import io.github.halva212.startupsmooth.StartupWindow;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Window.class)
abstract class WindowMixin {
    @Redirect(method = "createGlfwWindow", at = @At(value = "INVOKE",
            target = "Lorg/lwjgl/glfw/GLFW;glfwCreateWindow(IILjava/lang/CharSequence;JJ)J"))
    private static long startupSmooth$createWindow(int width, int height, CharSequence title, long monitor, long share) {
        if (!StartupWindow.shouldHide(monitor)) {
            return GLFW.glfwCreateWindow(width, height, title, monitor, share);
        }

        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        try {
            long handle = GLFW.glfwCreateWindow(width, height, title, monitor, share);
            if (handle != 0L) {
                StartupWindow.recordHiddenWindow(handle);
            }
            return handle;
        } finally {
            GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_TRUE);
        }
    }
}
