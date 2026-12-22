package org.lwjgl.glfw;

import androidx.annotation.Keep;

/**
 * Minimal CallbackBridge JNI anchor for libpojavexec.so (Amethyst-Android v1.1.7, LGPL-3.0).
 * Coordinates window/input state between Android SurfaceView and native GLFW bridge.
 */
@Keep
public final class CallbackBridge {
    public static volatile int windowWidth = 1280;
    public static volatile int windowHeight = 720;
    public static volatile int physicalWidth = 1280;
    public static volatile int physicalHeight = 720;
    public static volatile boolean isGrabbing = false;

    private CallbackBridge() {
    }

    public static native boolean nativeSetInputReady(boolean inputReady);
    public static native void nativeSetGrabbing(boolean grab);
    public static native void nativeSetWindowAttrib(int attrib, int value);
    public static native void nativeNotifyLauncher(int type, String data);
    public static native float nativeGetAndroidDPI();
}
