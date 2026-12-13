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
    Object player,listener,lastId;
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
            run();
        }catch(Exception e){
            if(retries++<5)H.postDelayed(this::connect,400);
            else android.util.Log.w("TzlilPatch","Playback events",e);
        }
    }
    void close(){
        H.removeCallbacks(this);
        try{if(listener!=null)call(player,"M0",new Class[]{type},listener);}catch(Exception ignored){}
        listener=null;
        StatusBanner.dismiss();
    }
    public void run(){
        posted=false;
        if(service!=host||listener==null)return;
        try{
            boolean wants=(Boolean)no(player,"E");
            if(!wants||num(player,"c")==4){started=false;StatusBanner.dismiss();return;}
            if(!playing())return;
            Object item=no(player,"J0");
            if(item==null)return;
            Object id=get(item,"a");
            boolean changed=!id.equals(lastId);
            lastId=id;
            if(!started){started=true;
                resumeLocked();
            }
            if(changed)StatusBanner.show(host,item);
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
            H.removeCallbacks(openOnWake);
            H.postDelayed(openOnWake,150);
            H.postDelayed(openOnWake,650);
        }
    }
}
