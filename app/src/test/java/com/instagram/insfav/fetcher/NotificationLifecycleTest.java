package com.instagram.insfav.fetcher;
import android.content.*;import android.app.Notification;import android.text.Spanned;import android.text.style.ImageSpan;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.Config;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=28,manifest=Config.NONE)
public class NotificationLifecycleTest {
 Context c;
 @Before public void setup(){c=RuntimeEnvironment.getApplication();c.deleteDatabase("fetcher-queue.db");SessionState.prefs(c).edit().clear().commit();QueueControl.resetAccountActivity();QueueControl.lock.set(false);}
 @Test public void completedNotificationExpiresButFatalErrorRemains(){Notification done=DownloadNotification.create(c,"Completed");assertEquals("completed timeout",6000,done.getTimeoutAfter());SessionState.prefs(c).edit().putString("blocked","PROCESSING_ERROR").commit();Notification failed=DownloadNotification.create(c,"Paused: processing error");assertEquals("fatal timeout",0,failed.getTimeoutAfter());assertTrue(failed.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString().contains("PROCESSING_ERROR"));}
 @Test public void realRateLimitCarriesCooldownAndDoesNotLookLikeUserPause(){SessionState.prefs(c).edit().putString("blocked","RATE_LIMITED").putInt("blockedHttp",429).putLong("retryAt",System.currentTimeMillis()+60000).putBoolean("background",true).putString("manualRunToken",ManualRun.TOKEN).putBoolean("armed",true).putBoolean("userPaused",false).commit();Notification rate=DownloadNotification.create(c,"Rate Limited");assertTrue(rate.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString().contains("HTTP 429"));assertTrue(rate.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString().contains("Automatic resume"));assertEquals(0,rate.getTimeoutAfter());assertTrue(WorkScheduler.enabled(SessionState.prefs(c)));}
 @Test public void keepAwakeNotificationActionIsAvailableAndCanBeDisabled(){
  Notification idle=DownloadNotification.create(c,"Downloading");
  assertNotNull(idle.actions);assertTrue(idle.actions.length>=1);
  SessionState.prefs(c).edit().putBoolean("keepAwake",true).commit();
  Notification active=DownloadNotification.create(c,"Downloading");
  assertEquals("Keep awake: ON",active.extras.getCharSequence(Notification.EXTRA_SUB_TEXT).toString());
  new QueueControlReceiver().onReceive(c,new Intent("keep_awake"));
  assertFalse(KeepAwakeController.enabled(c));
 }
 @Test public void keepAwakeCannotBeRestoredOrEnabledAfterPauseOrDisarm(){
  SessionState.prefs(c).edit().putBoolean("keepAwake",true).putBoolean("armed",true).putBoolean("userPaused",true).putString("manualRunToken",ManualRun.TOKEN).commit();
  KeepAwakeController.restore(c);
  assertFalse(KeepAwakeController.enabled(c));
  SessionState.prefs(c).edit().putBoolean("armed",false).putBoolean("userPaused",false).putBoolean("background",true).putString("manualRunToken",ManualRun.TOKEN).commit();
  KeepAwakeController.setEnabled(c,true,false);
  assertFalse(KeepAwakeController.enabled(c));
 }
 @Test public void completedKeepAwakeNotificationSurvivesWithoutHoldingCpuAwake()throws Exception{
  SessionState.prefs(c).edit().putBoolean("keepAwake",true).putBoolean("armed",false)
   .putBoolean("userPaused",true).putString("state","Completed").remove("manualRunToken").commit();
  KeepAwakeController.restore(c);
  assertTrue(KeepAwakeController.enabled(c));
  java.lang.reflect.Field field=KeepAwakeController.class.getDeclaredField("wakeLock");
  field.setAccessible(true);
  android.os.PowerManager.WakeLock lock=(android.os.PowerManager.WakeLock)field.get(null);
  assertTrue(lock==null||!lock.isHeld());
 }
 @Test public void accountCompletionShowsInlineCheckWithoutChangingQueueControls(){
  QueueControl.accountStarted("active_account");
  Notification active=DownloadNotification.create(c,"Downloading");
  CharSequence activeText=active.extras.getCharSequence(Notification.EXTRA_TEXT);
  assertTrue(activeText.toString().contains("0%"));assertTrue(activeText.toString().contains("@active_account"));
  assertEquals(3,active.actions.length);
  QueueControl.accountFinished("active_account","Downloaded");
  Notification completed=DownloadNotification.create(c,"Downloading");
  CharSequence completedText=completed.extras.getCharSequence(Notification.EXTRA_TEXT);
  assertTrue(completedText instanceof Spanned);
  assertTrue(((Spanned)completedText).getSpans(0,completedText.length(),ImageSpan.class).length>0);
 }
 @Test public void optedInSuccessfulCompletionKeepsItsNotificationVisible(){
  SessionState.prefs(c).edit().putBoolean("keepAwake",true).putBoolean("background",false)
   .putBoolean("armed",true).putBoolean("userPaused",false).putString("manualRunToken",ManualRun.TOKEN).commit();
  Notification done=DownloadNotification.create(c,"Completed");
  assertTrue((done.flags&Notification.FLAG_ONGOING_EVENT)!=0);
  assertFalse((done.flags&Notification.FLAG_AUTO_CANCEL)!=0);
  assertEquals(0,done.getTimeoutAfter());
  assertEquals("Keep awake: ON",done.extras.getCharSequence(Notification.EXTRA_SUB_TEXT).toString());
 }
 @Test public void savedTimeoutsFinishClearlyWithoutDebugCountersOrPermanentWaiting(){
  try(QueueStore q=new QueueStore(c)){q.sync(java.util.Arrays.asList("done","later"));q.mark("done","SUCCESS","VALID_WEBP");q.attempted("later");q.mark("later","RETRY_LATER","WEBVIEW_TIMEOUT");}
  Notification n=DownloadNotification.create(c,"Finished: previous failures saved; use Retry to try again");
  String compact=n.extras.getCharSequence(Notification.EXTRA_TEXT).toString(),detail=n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString();
  assertEquals("terminal percentage", "100%",compact);assertTrue(detail.contains("Remaining 0"));assertTrue(detail.contains("1 saved for manual Retry"));
  assertFalse(detail.contains("WebViews"));assertFalse(detail.contains("accounts/min"));assertFalse(detail.contains("ETA"));assertFalse(detail.contains("later"));
  assertNull(n.extras.getCharSequence(Notification.EXTRA_SUB_TEXT));assertEquals(6000,n.getTimeoutAfter());assertEquals(100,n.extras.getInt(Notification.EXTRA_PROGRESS));assertEquals(100,n.extras.getInt(Notification.EXTRA_PROGRESS_MAX));
 }
}
