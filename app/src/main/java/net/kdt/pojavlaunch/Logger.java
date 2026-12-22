package net.kdt.pojavlaunch;

import androidx.annotation.Keep;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Native log sink matching libpojavexec.so (AngelAuraMC/Amethyst-Android v1.1.7, LGPL-3.0).
 */
@Keep
public class Logger {
    private static final CopyOnWriteArrayList<eventLogListener> logListeners = new CopyOnWriteArrayList<>();

    public static native void appendToLog(String text);
    public static native void begin(String logFilePath);

    public static void addLogListener(eventLogListener listener) {
        boolean wasEmpty = logListeners.isEmpty();
        logListeners.add(listener);
        if (wasEmpty) setLogListener(Logger::onEventLogged);
    }

    public static void removeLogListener(eventLogListener listener) {
        logListeners.remove(listener);
        if (logListeners.isEmpty()) setLogListener(null);
    }

    private static void onEventLogged(String text) {
        for (eventLogListener listener : logListeners) {
            listener.onEventLogged(text);
        }
    }

    @Keep
    public interface eventLogListener {
        void onEventLogged(String text);
    }

    private static native void setLogListener(eventLogListener logListener);
}
