package com.instagram.insfav.fetcher;

import android.content.SharedPreferences;
import java.util.UUID;

/** A process restart cannot reuse an old foreground intent or persisted run permission. */
final class ManualRun {
    static final String TOKEN=UUID.randomUUID().toString();
    static void reset(SharedPreferences p){
        boolean resumeAuthorized=p.getBoolean("armed",false)
            && !p.getBoolean("userPaused",true)
            && !p.getBoolean("bulkDisabled",false)
            && (p.getBoolean("background",false)||p.getBoolean("keepAwake",false));
        SharedPreferences.Editor e=p.edit();
        if(resumeAuthorized){
            e.putString("manualRunToken",TOKEN);
        }else{
            boolean previous=p.getBoolean("armed",false)&&!p.getBoolean("userPaused",true);
            e.putBoolean("armed",false).putBoolean("userPaused",true).remove("manualRunToken");
            if(previous)e.putString("state","Paused: select Start Missing or Resume");
        }
        if(!e.commit())throw new IllegalStateException("Manual run authorization could not be restored");
    }
    static boolean authorized(SharedPreferences p){return TOKEN.equals(p.getString("manualRunToken",""));}
    static boolean accepts(String token){return TOKEN.equals(token);}
    static void finish(SharedPreferences p){p.edit().putBoolean("armed",false).putBoolean("userPaused",true).remove("manualRunToken").commit();}
    private ManualRun(){}
}
