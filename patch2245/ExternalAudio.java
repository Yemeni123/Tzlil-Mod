package com.tzlil.patch;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.SystemClock;
import android.provider.Settings;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import static com.tzlil.patch.PlayerPanel.*;

/** One request per OpenWithActivity delivery. Never armed by the library or lock panel. */
public final class ExternalAudio implements Runnable {
    private static ExternalAudio pending;
    private final WeakReference<Activity> source;
    private final Uri uri;
    private Object song;
    private long until;
    private boolean prompted;
    private ExternalAudio(Activity a,Uri u){source=new WeakReference<>(a);uri=u;}

    static void cancel(){
        if(pending!=null)H.removeCallbacks(pending);
        pending=null;
    }
    public static void received(Activity a,Intent i){
        cancel();
        if(i==null||!Intent.ACTION_VIEW.equals(i.getAction()))return;
        Uri u=i.getData();
        if(u==null||!("file".equals(u.getScheme())||"content".equals(u.getScheme())))return;
        String type=i.getType();
        if(type==null)try{type=i.resolveType(a);}catch(RuntimeException ignored){}
        if(type==null||!type.startsWith("audio/"))return;
        Uri ref=a.getReferrer();
        if(a.getPackageName().equals(a.getCallingPackage())||
            ref!=null&&"android-app".equals(ref.getScheme())&&a.getPackageName().equals(ref.getHost()))return;
        pending=new ExternalAudio(a,u);
    }
    public static void resolved(Activity a,Uri uri,Object song){
        ExternalAudio r=pending;
        if(r==null||a!=r.source.get()||!r.uri.equals(uri)||song==null)return;
        r.song=song;
        r.until=SystemClock.elapsedRealtime()+30000;
        H.postDelayed(r,100);
    }
    public void run(){
        if(this!=pending)return;
        Activity a=source.get();
        if(a==null||a.isDestroyed()||a.isFinishing()||SystemClock.elapsedRealtime()>until){
            cancel();return;
        }
        if(!a.hasWindowFocus()){H.postDelayed(this,250);return;}
        boolean ready=false;
        try{
            Object current=get(ui(),"a");
            ready=service!=null&&current!=null&&get(song,"a").equals(get(current,"a"))
                &&(song==current||song.equals(current)||get(song,"o")!=null&&get(song,"o").equals(get(current,"o")))
                &&no(q(),"J0")!=null;
        }catch(Exception ignored){}
        if(!ready){H.postDelayed(this,200);return;}
        if(!Settings.canDrawOverlays(a)){
            if(prompted||a.getSystemService(KeyguardManager.class).isDeviceLocked()){cancel();return;}
            prompted=true;
            new AlertDialog.Builder(a).setTitle("נגן צף לקובצי שמע")
                .setMessage("כדי לחזור לסייר בזמן ההשמעה, אפשרו לצליל פלוס הצגה מעל אפליקציות אחרות וחזרו לכאן.")
                .setNegativeButton("המשך בחלון הרגיל",(d,i)->cancel())
                .setOnCancelListener(d->cancel())
                .setPositiveButton("להגדרות",(d,i)->{
                    try{
                        a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+a.getPackageName())));
                        until=SystemClock.elapsedRealtime()+120000;
                        H.postDelayed(this,800);
                    }catch(RuntimeException ex){cancel();Toast.makeText(a,"הגדרות ההרשאה אינן זמינות",1).show();}
                }).show();
            return;
        }
        cancel();
        if(showExternal()){
            // Keep the viewer task alive for temporary content grants.
            if(!a.isTaskRoot()||!a.moveTaskToBack(true))a.finish();
        }
    }
}
