package com.oracle.dalvik;

import androidx.annotation.Keep;

/**
 * JNI bridge for libpojavexec.so (AngelAuraMC/Amethyst-Android v1.1.7, LGPL-3.0).
 * Starts an in-process OpenJDK JVM via JLI_Launch on Android.
 */
@Keep
public final class VMLauncher {
    private VMLauncher() {
    }

    public static native int launchJVM(String[] args);
}
