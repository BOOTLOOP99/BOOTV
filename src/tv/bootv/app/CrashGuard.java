package tv.bootv.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Enterprise-grade global crash guard and defensive lifecycle recovery.
 * Intercepts uncaught exceptions from WebView rendering, WindowManager race conditions,
 * and View attachment collisions, safely preventing force-close crashes.
 */
public final class CrashGuard implements Thread.UncaughtExceptionHandler {

    private static final String TAG = "BOOTV_CrashGuard";
    private static volatile boolean sInstalled = false;
    private final Thread.UncaughtExceptionHandler mDefaultHandler;
    private final Context mAppContext;

    private CrashGuard(Context context, Thread.UncaughtExceptionHandler defaultHandler) {
        mAppContext = context.getApplicationContext();
        mDefaultHandler = defaultHandler;
    }

    public static synchronized void install(Context context) {
        if (sInstalled || context == null) return;
        Thread.UncaughtExceptionHandler current = Thread.getDefaultUncaughtExceptionHandler();
        if (!(current instanceof CrashGuard)) {
            Thread.setDefaultUncaughtExceptionHandler(new CrashGuard(context, current));
            sInstalled = true;
            Log.i(TAG, "CrashGuard defense system successfully active.");
        }
    }

    @Override
    public void uncaughtException(Thread thread, Throwable throwable) {
        if (throwable == null) return;

        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        String stackTrace = sw.toString();

        Log.e(TAG, "Intercepted uncaught exception on thread [" + thread.getName() + "]: " + stackTrace);

        // Persistent diagnostic crash dump to disk
        saveCrashDump(thread, stackTrace);

        // Check for common non-fatal WebView / WindowManager / ViewGroup edge-case exceptions
        boolean isHandled = isRecoverableException(throwable, stackTrace);

        if (isHandled) {
            Log.w(TAG, "Safely absorbed recoverable runtime exception to prevent app crash.");
            // Keep main looper alive if exception occurred on UI thread
            if (Looper.myLooper() == Looper.getMainLooper()) {
                while (true) {
                    try {
                        Looper.loop();
                    } catch (Throwable t) {
                        Log.e(TAG, "Subsequent absorbed error in main loop recovery: " + t.getMessage());
                        saveCrashDump(thread, t.toString());
                    }
                }
            }
            return;
        }

        // Delegate fatal unexpected errors to default system handler if not recoverable
        if (mDefaultHandler != null) {
            mDefaultHandler.uncaughtException(thread, throwable);
        }
    }

    private void saveCrashDump(Thread thread, String stackTrace) {
        String content = "=== BOOTV CRASH DUMP ===\n"
                + "Time: " + new java.util.Date() + "\n"
                + "Thread: " + (thread != null ? thread.getName() : "unknown") + "\n\n"
                + stackTrace + "\n========================\n";
        String[] targets = {
            "/data/user/0/com.agy/files/Siska/last_crash.txt",
            "/storage/emulated/0/Download/BOOTV_crash.txt"
        };
        for (String targetPath : targets) {
            try {
                java.io.File file = new java.io.File(targetPath);
                java.io.FileWriter writer = new java.io.FileWriter(file, false);
                writer.write(content);
                writer.flush();
                writer.close();
            } catch (Throwable ignored) {}
        }
        if (mAppContext != null) {
            try {
                java.io.File appFile = new java.io.File(mAppContext.getFilesDir(), "last_crash.txt");
                java.io.FileWriter writer = new java.io.FileWriter(appFile, false);
                writer.write(content);
                writer.flush();
                writer.close();
            } catch (Throwable ignored) {}
        }
    }

    private boolean isRecoverableException(Throwable throwable, String stackTrace) {
        if (stackTrace == null) return false;

        // 1. Android ViewGroup illegal parenting races
        if (stackTrace.contains("The specified child already has a parent")
                || stackTrace.contains("IllegalStateException: The specified child")) {
            return true;
        }

        // 2. Android WindowManager BadTokenException (activity destroyed/finishing while dialog or window operation occurs)
        if (stackTrace.contains("BadTokenException")
                || stackTrace.contains("has leaked window")
                || stackTrace.contains("not attached to window manager")) {
            return true;
        }

        // 3. Chromium / WebView internal render process & dead object exceptions
        if (stackTrace.contains("org.chromium")
                || stackTrace.contains("android.webkit")
                || stackTrace.contains("RenderProcessGone")
                || stackTrace.contains("DeadObjectException")
                || (stackTrace.contains("NullPointerException") && stackTrace.contains("WebView"))) {
            return true;
        }

        // 4. ScaleGestureDetector or touch gesture pointers index out of bounds
        if (stackTrace.contains("pointerIndex out of range")
                || stackTrace.contains("IllegalArgumentException: pointerIndex out of range")) {
            return true;
        }

        // 5. Audio focus or media server died exceptions
        if (stackTrace.contains("MediaPlayer") && stackTrace.contains("DeadObjectException")) {
            return true;
        }

        // 6. View cast or view lookup edge cases
        if (stackTrace.contains("ClassCastException") && stackTrace.contains("findViewById")) {
            return true;
        }

        return false;
    }
}
