package com.tzlil.patch;

import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import java.lang.reflect.Proxy;
import static com.tzlil.patch.PlayerPanel.*;

/** Independent of the optional end-of-track timer. */
final class PlaybackEvents implements Runnable {
    final Service host;
    Object player,listener;
    Class<?> type;
    boolean started,posted;
    int retries;
    PlaybackEvents(Service s){host=s;}
    void connect(){
        if(service!=host)return;
        try{
            player=q();
            type=Class.forName("c2.W");
            listener=Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},(proxy,m,args)->{
                switch(m.getName()){
                    case "hashCode":return System.identityHashCode(proxy);
                    case "equals":return proxy==args[0];
                    case "toString":return "Plus playback events";
                }
                if(listener==proxy&&!posted){posted=true;H.post(this);}
                return null;
            });
            call(player,"h0",new Class[]{type},listener);
            run();monitor();
        }catch(Exception e){
            if(retries++<5)H.postDelayed(this::connect,400);
            else android.util.Log.w("TzlilPatch","Playback events",e);
        }
    }
    // Sample only while the keyguard is on screen. Media-session commands
    // can otherwise arrive before the controller observer is registered.
    final Runnable poll=this::monitor;
    void monitor(){
        H.removeCallbacks(poll);
        if(service!=host)return;
        PowerManager power=host.getSystemService(PowerManager.class);
        KeyguardManager key=host.getSystemService(KeyguardManager.class);
        if(power!=null&&power.isInteractive()&&key!=null&&key.isKeyguardLocked()){
            run();
            H.postDelayed(poll,500);
        }
    }
    void close(){
        H.removeCallbacks(poll);
        H.removeCallbacks(this);
        try{if(listener!=null)call(player,"M0",new Class[]{type},listener);}catch(Exception ignored){}
        listener=null;
    }
    public void run(){
        posted=false;
        if(service!=host||listener==null)return;
        try{
            QueueWidget.refresh(host,false);
            boolean wants=(Boolean)no(player,"E");
            if(!wants||num(player,"c")==4){started=false;pendingLock=null;H.removeCallbacks(openOnWake);return;}
            if(!playing())return;
            if(!started){started=true;
                resumeLocked();
            }
        }catch(Exception e){android.util.Log.w("TzlilPatch","Playback update",e);}
    }
    void resumeLocked()throws Exception{
        KeyguardManager key=host.getSystemService(KeyguardManager.class);
        PowerManager power=host.getSystemService(PowerManager.class);
        if(visible()||key==null||!key.isKeyguardLocked()||!Settings.canDrawOverlays(host)
                ||!(Boolean)no(no(no(host,"k"),"b"),"m1"))return;
        pendingLock=new Intent().setClassName(host,"com.tzlil.player.ui.LockScreenActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_USER_ACTION);
        if(power!=null&&power.isInteractive()){
            requestLock();
        }
    }
}
