package com.instagram.insfav.fetcher;

import android.app.*;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;
import com.instagram.insfav.MainActivity;
import com.instagram.insfav.R;
import android.content.*;
import java.util.*;

/** Queue-backed progress. Browser workers never manufacture download successes. */
final class DownloadNotification {
    private static long lastAt;
    private static String lastPhase="";
    static void channel(Context c) { c.getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("downloads", "Thumbnail downloads", NotificationManager.IMPORTANCE_LOW)); }
    static final class Progress {
        final int downloaded,existing,failed,skipped,pending,total,done,percent,held;
        final String status;
        Progress(Map<String,Integer> counts,String phase,String blocked) {this(counts,phase,blocked,0);}
        Progress(Map<String,Integer> counts,String phase,String blocked,int savedRetries) {
            held=Math.max(0,Math.min(savedRetries,counts.getOrDefault("RETRY_LATER",0)));
            downloaded=counts.getOrDefault("SUCCESS",0);existing=counts.getOrDefault("EXISTING",0);failed=counts.getOrDefault("FAILED",0);
            skipped=counts.getOrDefault("SKIPPED_UNAVAILABLE",0)+counts.getOrDefault("SKIPPED_NO_IMAGE",0);
            pending=counts.getOrDefault("PENDING",0)+counts.getOrDefault("RETRY_LATER",0)-held;
            total=downloaded+existing+failed+skipped+pending+held;done=total-pending;percent=total==0?0:(int)(100L*done/total);
            status=phase.equals("Paused")||phase.equals("Stopped")?"Paused":
                blocked.equals("RATE_LIMITED")?"Rate Limited":
                blocked.matches(".*(COOKIE|LOGIN|CHALLENGE|AUTH).*" )?"Authentication Required":
                !blocked.isEmpty()?"Failed":
                phase.startsWith("Starting")||phase.equals("Preparing")?"Starting":
                (phase.equals("Completed")||phase.startsWith("Finished:"))&&pending==0?(held>0?"Completed — Retry available":failed>0?"Completed with failures":"Completed"):
                phase.startsWith("Paused")?"Paused":phase.startsWith("Interrupted")||phase.startsWith("Stopped")?"Interrupted":
                phase.startsWith("Waiting")||phase.equals("Checking existing thumbnails")||QueueControl.activeAccounts==0?"Waiting":"Downloading";
        }
        String summary(){return String.format(Locale.ROOT,"Downloaded %d · Existing %d · Failed %d · Skipped %d · Pending %d",downloaded,existing,failed,skipped,pending);}
    }
    private static String currentAccount(){
        java.util.List<String> active=QueueControl.activeUsernames();
        return active.isEmpty()?QueueControl.lastAccount():active.get(0);
    }
    private static boolean lastAccountCompleted(){
        if(!QueueControl.activeUsernames().isEmpty())return false;
        String result=QueueControl.lastAccountResult();
        return result.equals("Downloaded")||result.equals("Existing");
    }
    private static CharSequence accountLine(Context c,Progress progress){
        SpannableStringBuilder line=new SpannableStringBuilder(progress.percent+"%");
        String username=currentAccount();
        if(!username.isEmpty()){
            line.append("  @").append(username);
            if(lastAccountCompleted()){
                Drawable check=c.getDrawable(R.drawable.ic_account_check);
                if(check!=null){
                    int size=Math.round(18*c.getResources().getDisplayMetrics().density);
                    check.setBounds(0,0,size,size);
                    line.append("  ").append("\uFFFC");
                    line.setSpan(new ImageSpan(check,ImageSpan.ALIGN_CENTER),line.length()-1,line.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }else line.append("  ✓");
            }
        }
        return line;
    }
    static Notification preparing(Context c) {
        channel(c);
        Notification.Builder builder=new Notification.Builder(c,"downloads").setSmallIcon(R.drawable.ic_download_status).setContentTitle(NotificationText.text(c,"INSFAV Thumbnail Fetcher")).setContentText("0%").setStyle(new Notification.BigTextStyle().bigText("0%\nDownloaded 0")).setProgress(100,0,false).setOnlyAlertOnce(true).setOngoing(true);
        addKeepAwakeAction(c,builder);
        return builder.build();
    }
    static Notification create(Context c,String phase) {
        channel(c);Map<String,Integer> counts;int held;
        try(QueueStore queue=new QueueStore(c)){counts=queue.counts();held=queue.held();}
        Progress progress=new Progress(counts,phase,SessionState.prefs(c).getString("blocked",""),held);
        boolean completed=progress.status.startsWith("Completed"),rate=progress.status.equals("Rate Limited"),failed=progress.status.equals("Failed");
        boolean terminal=completed||rate||failed||progress.status.equals("Interrupted")||progress.status.equals("Paused")||progress.status.equals("Authentication Required");
        boolean keepAwake=KeepAwakeController.enabled(c);
        boolean keepAfterCompletion=completed&&progress.status.equals("Completed")&&keepAwake;
        boolean keepForRecovery=keepAwake&&WorkScheduler.enabled(SessionState.prefs(c))
            &&(rate||progress.status.equals("Paused")||progress.status.equals("Interrupted"));
        PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        CharSequence account=accountLine(c,progress);
        String compact=account.toString();
        String detail=account+"\nDownloaded "+progress.downloaded
            +" · Remaining "+progress.pending+"\nExisting "+progress.existing
            +" · Skipped "+progress.skipped+" · Failed "+progress.failed;
        if(progress.held>0)detail+="\n"+progress.held+" saved for manual Retry";
        android.content.SharedPreferences prefs=SessionState.prefs(c);
        if(rate){long until=prefs.getLong("retryAt",0);detail+="\n"+(prefs.getInt("blockedHttp",0)==429?"HTTP 429":"Instagram rate-limit page")+(until>0?" · Cooldown until "+new java.text.SimpleDateFormat("HH:mm:ss",Locale.getDefault()).format(new Date(until)):" · Cooldown duration unknown")+"\n"+(WorkScheduler.enabled(prefs)?"Automatic resume scheduled within working hours; Android may defer":"Resume manually after cooldown");}
        if(progress.status.equals("Paused")&&prefs.getBoolean("userPaused",false))detail+="\nPaused by user; saved progress retained";
        if(failed)detail+="\n"+prefs.getString("blocked","Unknown error")+" · Queue and images preserved";
        int icon=rate||progress.status.equals("Authentication Required")||progress.status.equals("Completed with failures")?R.drawable.ic_download_warning:failed?R.drawable.ic_download_error:completed?R.drawable.ic_download_done:R.drawable.ic_download_status;
        Notification.Builder builder=new Notification.Builder(c,"downloads").setSmallIcon(icon).setContentTitle(NotificationText.text(c,"INSFAV Thumbnail Fetcher")).setContentText(NotificationText.text(c,compact))
            .setStyle(new Notification.BigTextStyle().bigText(NotificationText.text(c,detail))).setContentIntent(open).setOnlyAlertOnce(true)
            .setOngoing(!terminal||keepAfterCompletion||keepForRecovery).setAutoCancel(terminal&&!keepAfterCompletion&&!keepForRecovery)
            .setProgress(100,progress.percent,false);
        if(rate&&prefs.getLong("retryAt",0)>System.currentTimeMillis())builder.setWhen(prefs.getLong("retryAt",0)).setUsesChronometer(true).setChronometerCountDown(true);
        if(keepAwake)builder.setSubText(NotificationText.text(c,"Keep awake: ON"));
        if(completed&&!keepAfterCompletion)builder.setTimeoutAfter(6000);
        if(!terminal)for(String action:new String[]{"pause","stop"}){
            PendingIntent control=PendingIntent.getBroadcast(c,action.equals("pause")?1:2,new Intent(c,QueueControlReceiver.class).setAction(action),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            builder.addAction(new Notification.Action.Builder(null,NotificationText.text(c,action.equals("pause")?"Pause":"Stop"),control).build());
        }
        addKeepAwakeAction(c,builder);
        return builder.build();
    }
    private static void addKeepAwakeAction(Context c,Notification.Builder builder){
        boolean enabled=KeepAwakeController.enabled(c);
        PendingIntent toggle=PendingIntent.getBroadcast(c,3,new Intent(c,QueueControlReceiver.class).setAction("keep_awake"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        builder.addAction(new Notification.Action.Builder(null,NotificationText.text(c,enabled?"Turn keep awake off":"Keep awake"),toggle).build());
    }
    static synchronized void refresh(Context c){
        int id=SessionState.prefs(c).getInt("notificationId",1);
        if(QueueControl.lock.get()){
            try{c.getSystemService(NotificationManager.class).notify(id,create(c,SessionState.prefs(c).getString("state","Downloading")));}catch(RuntimeException ignored){}
        }else finish(c);
    }
    static synchronized void publish(Context c,int id,String phase) {
        if(BulkControl.disabled(c)){
            KeepAwakeController.setEnabled(c,false,false);
            clear(c);
            return;
        }
        boolean terminal=phase.equals("Completed")||phase.startsWith("Finished:")||phase.equals("Rate Limited")
            ||phase.startsWith("Paused")||phase.startsWith("Interrupted")||phase.startsWith("Stopped");
        if(terminal){
            Progress progress;
            try(QueueStore queue=new QueueStore(c)){
                progress=new Progress(queue.counts(),phase,SessionState.prefs(c).getString("blocked",""),queue.held());
            }
            boolean keepAwake=KeepAwakeController.enabled(c);
            boolean keepCompleted=phase.equals("Completed")&&progress.status.equals("Completed")&&keepAwake;
            boolean keepRecoverable=keepAwake&&WorkScheduler.enabled(SessionState.prefs(c))
                &&(phase.equals("Rate Limited")||phase.startsWith("Paused")||phase.startsWith("Interrupted"));
            if(!keepCompleted&&!keepRecoverable){
                KeepAwakeController.setEnabled(c,false,false);
                clear(c);
                return;
            }
            try{c.getSystemService(NotificationManager.class).notify(id,create(c,phase));}catch(RuntimeException ignored){}
            return;
        }
        if(!QueueControl.lock.get()){
            finish(c);
            return;
        }
        long now=android.os.SystemClock.elapsedRealtime();
        if(now-lastAt<1000)return;
        // Account changes are reflected without producing a notification update for every poll.
        lastAt=now;lastPhase=phase;
        try{c.getSystemService(NotificationManager.class).notify(id,create(c,phase));}catch(RuntimeException ignored){}
    }
    static void clear(Context c) {
        android.app.NotificationManager manager = c.getSystemService(android.app.NotificationManager.class);
        manager.cancel(1); manager.cancel(2); manager.cancel(3);
    }
    static synchronized void finish(Context c) {
        if(QueueControl.lock.get())return;
        if(!KeepAwakeController.enabled(c)||BulkControl.disabled(c)){clear(c);return;}
        int id=SessionState.prefs(c).getInt("notificationId",1);
        String phase=SessionState.prefs(c).getString("state","Completed");
        try{c.getSystemService(NotificationManager.class).notify(id,create(c,phase));}catch(RuntimeException ignored){}
        c.getSystemService(NotificationManager.class).cancel(id==1?2:1);
        c.getSystemService(NotificationManager.class).cancel(3);
    }
}
