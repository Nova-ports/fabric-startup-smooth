package io.github.halva212.startupsmooth;

import org.lwjgl.glfw.GLFW;

public final class StartupWindow {
    private static boolean starting = true;
    private static long hiddenHandle;

    private StartupWindow() {}

    public static boolean shouldHide(long monitor) {
        return starting && monitor == 0L
                && !Boolean.getBoolean("startupsmooth.disableWindowDelay")
                && GLFW.glfwGetPlatform() == GLFW.GLFW_PLATFORM_WIN32;
    }

    public static void recordHiddenWindow(long handle) {
        hiddenHandle = handle;
    }

    public static void showAtRenderLoop(long handle) {
        starting = false;
        if (handle != 0L && hiddenHandle == handle) {
            hiddenHandle = 0L;
            GLFW.glfwShowWindow(handle);
        }
    }
}
