package net.kdt.pojavlaunch.utils;

import android.content.Context;
import androidx.annotation.Keep;

/**
 * JNI bridge for libpojavexec.so / libexithook.so / libpojavexec_awt.so
 * (AngelAuraMC/Amethyst-Android v1.1.7, LGPL-3.0).
 */
@Keep
public final class JREUtils {
    private static boolean sLoaded = false;

    private JREUtils() {
    }

    public static boolean ensureLoaded() {
        if (sLoaded) return true;
        try {
            System.loadLibrary("bytehook");
            System.loadLibrary("pojavexec");
            System.loadLibrary("exithook");
            System.loadLibrary("pojavexec_awt");
            sLoaded = true;
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static native int chdir(String path);
    public static native boolean dlopen(String libPath);
    public static native void setLdLibraryPath(String ldLibraryPath);
    public static native void setupBridgeWindow(Object surface);
    public static native void releaseBridgeWindow();
    public static native void initializeHooks();
    public static native void setupExitMethod(Context context);
    public static native int[] renderAWTScreenFrame();
}
