package com.instagram.insfav.fetcher;

import android.content.*;
import java.util.concurrent.atomic.AtomicBoolean;

final class QueueControl {
 static volatile int queuedAccounts, runProcessed;
 static volatile String lastResult="";
    static final AtomicBoolean lock = new AtomicBoolean();
    static volatile boolean requested, memoryPressure;
    static volatile int activeViews, effectiveViews = 1, activeAccounts, peakAccounts;
    static volatile double completedPerMinute;
    static volatile String requestedState = "Paused", current = "", phase = "Idle";
    static volatile long etaSeconds = -1;
 private static final java.util.LinkedHashSet<String> activeUsernames = new java.util.LinkedHashSet<>();
 private static String lastAccount="",lastAccountResult="";
 static synchronized void accountStarted(String user){activeUsernames.add(user);current=user;lastAccount="";lastAccountResult="";}
 static synchronized void accountFinished(String user,String result){activeUsernames.remove(user);current=activeUsernames.isEmpty()?"":activeUsernames.iterator().next();lastAccount=user;lastAccountResult=result;}
 static synchronized void clearActiveUsernames(){activeUsernames.clear();current="";}
 static synchronized void resetAccountActivity(){activeUsernames.clear();current="";lastAccount="";lastAccountResult="";}
 static synchronized String accountLabel(){if(!current.isEmpty())return "Downloading @"+current;if(!lastAccount.isEmpty())return (lastAccountResult.equals("Downloaded")||lastAccountResult.equals("Existing")?"✓ ":"")+"@"+lastAccount+" · "+lastAccountResult;return "";}
 static synchronized java.util.List<String> activeUsernames(){return new java.util.ArrayList<>(activeUsernames);}
 static synchronized String lastAccount(){return lastAccount;}
 static synchronized String lastAccountResult(){return lastAccountResult;}
    static void pause(Context context, boolean stop) {
        KeepAwakeController.setEnabled(context, false, false);
        requestedState = stop ? "Stopped" : "Paused"; requested = true;
        SharedPreferences.Editor e = SessionState.prefs(context).edit().putBoolean("userPaused", true).putString("state", requestedState);
        if (stop) e.putBoolean("armed", false); e.commit(); WorkScheduler.cancel(context); FetchBroker.get(context).cancelBulk(); Fetcher.publish(true);
        if(!lock.get())DownloadNotification.publish(context,3,requestedState);
        new Diagnostics(context).log("QUEUE", stop ? "STOP" : "PAUSE", 0);
    }
}
