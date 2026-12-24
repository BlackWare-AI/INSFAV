package com.instagram.insfav.fetcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.PowerManager;

/** User-controlled partial wake lock, exposed as a notification action. */
final class KeepAwakeController {
    private static final String PREF = "keepAwake";
    private static final String TAG = "INSFAV:ThumbnailFetcher";
    private static PowerManager.WakeLock wakeLock;

    static boolean enabled(Context context) {
        return SessionState.prefs(context).getBoolean(PREF, false);
    }

    static synchronized void restore(Context context) {
        SharedPreferences prefs = SessionState.prefs(context);
        if (prefs.getBoolean(PREF, false) && WorkScheduler.enabled(prefs)) {
            acquire(context);
        } else if (prefs.getBoolean(PREF, false)
                && !BulkControl.disabled(context)
                && "Completed".equals(prefs.getString("state", ""))) {
            // Keep the completed notification actionable, but never hold a wake lock after work ends.
            release();
        } else {
            prefs.edit().putBoolean(PREF, false).commit();
            release();
        }
    }

    static synchronized void toggle(Context context) {
        setEnabled(context, !enabled(context), true);
    }

    static synchronized void setEnabled(Context context, boolean enabled, boolean refresh) {
        if (enabled && (BulkControl.disabled(context) || !ManualRun.authorized(SessionState.prefs(context))
                || !SessionState.prefs(context).getBoolean("armed", false)
                || SessionState.prefs(context).getBoolean("userPaused", true))) enabled = false;
        SharedPreferences prefs = SessionState.prefs(context);
        if (!prefs.edit().putBoolean(PREF, enabled).commit())
            throw new IllegalStateException("Keep-awake preference could not be saved");
        if (enabled) {
            acquire(context);
            WorkScheduler.recovery(context);
            if (!QueueControl.lock.get() && ManualRun.authorized(prefs) && !prefs.getBoolean("userPaused", true))
                WorkScheduler.plan(context, false);
        } else {
            release();
            if (!prefs.getBoolean("background", false) && !QueueControl.lock.get())
                WorkScheduler.cancel(context);
        }
        if (refresh) DownloadNotification.refresh(context);
    }

    private static void acquire(Context context) {
        PowerManager manager = context.getSystemService(PowerManager.class);
        if (manager == null) return;
        if (wakeLock == null || !wakeLock.isHeld()) {
            wakeLock = manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG);
            wakeLock.setReferenceCounted(false);
        }
        if (!wakeLock.isHeld()) wakeLock.acquire();
    }

    private static void release() {
        if (wakeLock != null) {
            if (wakeLock.isHeld()) wakeLock.release();
            wakeLock = null;
        }
    }

    private KeepAwakeController() {}
}
