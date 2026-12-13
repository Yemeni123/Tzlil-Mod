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
    private static volatile ExternalAudio pending;
    private volatile String mediaId;
    private volatile long saved;
    private volatile boolean initialized;
    public static long initial(java.util.List<?> items,int index,long position){
        ExternalAudio r=pending;
        if(r==null||r.mediaId==null||r.initialized||items.size()!=1||index!=0)return position;
        try{
            if(!r.mediaId.equals(String.valueOf(get(items.get(0),"a"))))return position;
            if(position>0)r.saved=position;
            r.initialized=true;
            return 0;
        }catch(Exception ignored){return position;}
    }
    private final WeakReference<Activity> source;
    private final Uri uri;
    private Object song;
    private long until;
    private boolean prompted;
    private ExternalAudio(Activity a,Uri u){source=new WeakReference<>(a);uri=u;}

    private FloatingPlayer loading;
    private static void fallback(Activity a){
        try{no(a,"plusPopup");}catch(Exception e){a.finish();}
    }
    public static void route(Activity a){
        ExternalAudio r=pending;
        if(r==null||r.source.get()!=a){fallback(a);return;}
        hide();
        if(!Settings.canDrawOverlays(a)){fallback(a);return;}
        // A previous singleTask delivery may have installed the fallback UI.
        a.setContentView(new android.view.View(a));
        try{
            r.loading=new FloatingPlayer(a.getApplicationContext());
            r.loading.showPending();
            r.until=SystemClock.elapsedRealtime()+20000;
            H.post(r);
        }catch(RuntimeException ex){cancel();fallback(a);}
    }
    static void cancel(){
        if(pending!=null&&pending.loading!=null)pending.loading.close();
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
    public static boolean directEligible(Context a,Uri uri){
        ExternalAudio r=pending;
        return r!=null&&a==r.source.get()&&r.uri.equals(uri)&&Settings.canDrawOverlays(a);
    }
    public static boolean outsideLibrary(Context context,Uri uri,String title){
        if(!directEligible(context,uri))return false;
        ExternalAudio r=pending;
        H.post(()->{
            if(r!=pending)return;
            Activity a=r.source.get();
            if(a==null||a.isFinishing()||a.isDestroyed()||r.loading==null){cancel();return;}
            FloatingPlayer card=r.loading;
            r.loading=null;cancel();
            overlay=card;
            try{
                card.direct=true;
                card.host=r.source;card.uri=uri;
                card.name.setText(title==null?"קובץ שמע":title);
                card.artist.setText("קובץ מחוץ לספרייה");
                Intent intent=new Intent(a,FilePlayback.class).setData(uri);
                if(android.os.Build.VERSION.SDK_INT>=26)a.startForegroundService(intent);
                else a.startService(intent);
            }catch(RuntimeException e){FilePlayback.fail(card);}
        });
        return true;
    }
    public static void resolved(Activity a,Uri uri,Object song){
        ExternalAudio r=pending;
        if(r==null||a!=r.source.get()||!r.uri.equals(uri)||song==null)return;
        r.song=song;
        if(r.loading!=null){
            try{
                Object id=get(song,"a");
                // Same in-memory per-song bookmark as x2.L(). Never modify it.
                try{
                    Object entry=call(get(c(),"e"),"o",new Class[]{long.class},id);
                    r.saved=((Number)get(get(entry,"a"),"n")).longValue();
                }catch(Exception ignored){}
                try{
                    if(id.toString().equals(get(no(q(),"J0"),"a").toString())&&num(c(),"k0")>=2000)
                        r.saved=num(c(),"k0");
                }catch(Exception ignored){}
                r.mediaId=id.toString();
            }catch(Exception ignored){}
        }
        r.until=SystemClock.elapsedRealtime()+30000;
        H.removeCallbacks(r);H.post(r);
    }
    public void run(){
        if(this!=pending)return;
        Activity a=source.get();
        if(a==null||a.isDestroyed()||a.isFinishing()){
            cancel();return;
        }
        if(SystemClock.elapsedRealtime()>until){
            boolean deferred=loading!=null;
            cancel();
            if(deferred)fallback(a);
            return;
        }
        if(!a.hasWindowFocus()){H.postDelayed(this,250);return;}
        boolean ready=false;
        try{
            Object current=get(ui(),"a");
            ready=song!=null&&service!=null&&current!=null&&get(song,"a").equals(get(current,"a"))
                &&(song==current||song.equals(current)||get(song,"o")!=null&&get(song,"o").equals(get(current,"o")))
                &&get(song,"a").toString().equals(get(no(q(),"J0"),"a").toString());
        }catch(Exception ignored){}
        if(!ready){H.postDelayed(this,80);return;}
        if(!Settings.canDrawOverlays(a)){
            if(loading!=null){cancel();fallback(a);return;}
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
        if(loading!=null){
            try{loading.show();overlay=loading;loading=null;}
            catch(RuntimeException ex){cancel();fallback(a);return;}
        }
        cancel();
        if(showExternal()){
            if(mediaId!=null){
                // The engine can reuse the active item without rebuilding the queue.
                if(!initialized)seek("E0",0);
                overlay.offer(saved,mediaId);
            }
            // Keep the viewer task alive for temporary content grants.
            if(!a.isTaskRoot()||!a.moveTaskToBack(true))a.finish();
        }
    }
}
