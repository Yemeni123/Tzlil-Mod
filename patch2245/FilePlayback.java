package com.tzlil.patch;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.widget.Toast;
import static com.tzlil.patch.PlayerPanel.*;

/** A file opened by the user, never inserted into the library or its queue. */
public final class FilePlayback extends Service {
    FloatingPlayer card;
    MediaPlayer player;
    AudioManager audio;
    boolean ready;
    android.content.SharedPreferences positions(){return getSharedPreferences("floating_positions",0);}
    String key(){return java.util.UUID.nameUUIDFromBytes(card.uri.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();}
    void remember(){
        if(!ready)return;
        try{
            long ms=position();
            if(ms>=2000&&ms<player.getDuration())positions().edit().putLong(key(),ms).apply();
            else positions().edit().remove(key()).apply();
        }catch(IllegalStateException ignored){}
    }
    final Runnable timeout=()->fail(card);
    final AudioManager.OnAudioFocusChangeListener focus=change->{
        if(change<0&&ready&&player.isPlaying())player.pause();
    };
    public IBinder onBind(Intent i){return null;}
    static void fail(FloatingPlayer target){
        if(target==null||target!=overlay)return;
        Toast.makeText(target.a,"לא ניתן לנגן את הקובץ. בדקו את פורמט השמע והרשאת הקריאה",Toast.LENGTH_LONG).show();
        Activity a=target.host.get();
        hide();
        if(a!=null&&!a.isFinishing())a.finish();
    }
    public int onStartCommand(Intent i,int flags,int id){
        FloatingPlayer target=overlay;
        if(target==null||!target.direct||i==null||!target.uri.equals(i.getData())){
            stopSelf(id);return START_NOT_STICKY;
        }
        release();
        card=target;card.file=this;
        try{
            Notification.Builder b;
            if(Build.VERSION.SDK_INT>=26){
                getSystemService(NotificationManager.class).createNotificationChannel(
                    new NotificationChannel("plus_file","נגן קבצים",NotificationManager.IMPORTANCE_LOW));
                b=new Notification.Builder(this,"plus_file");
            }else b=new Notification.Builder(this);
            int small=getResources().getIdentifier("plus_qs","drawable",getPackageName());
            startForeground(224507,b.setSmallIcon(small!=0?small:android.R.drawable.ic_media_play)
                .setContentTitle("צליל פלוס · נגן צף").setOnlyAlertOnce(true).build());
            audio=getSystemService(AudioManager.class);
            MediaPlayer p=player=new MediaPlayer();
            p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            p.setOnCompletionListener(mp->{if(mp==player)positions().edit().remove(key()).apply();});
            p.setOnErrorListener((mp,what,extra)->{if(mp==player)fail(target);return true;});
            p.setOnPreparedListener(mp->{
                if(mp!=player||overlay!=target)return;
                H.removeCallbacks(timeout);
                try{
                    ready=true;
                    play();
                    target.show();
                    target.offer(positions().getLong(key(),0),null);
                    Activity a=target.host.get();
                    if(a!=null&&!a.isFinishing()&&(!a.isTaskRoot()||!a.moveTaskToBack(true)))a.finish();
                }catch(Exception e){fail(target);}
            });
            H.postDelayed(timeout,20000);
            target.loader.execute(()->{
                try(android.content.res.AssetFileDescriptor fd=getContentResolver().openAssetFileDescriptor(target.uri,"r")){
                    if(fd==null)throw new java.io.IOException();
                    synchronized(p){
                        if(target.closed)return;
                        p.setDataSource(fd);
                        p.prepareAsync();
                    }
                }catch(Exception e){H.post(()->fail(target));}
            });
        }catch(Exception e){fail(target);}
        return START_NOT_STICKY;
    }
    void play()throws Exception{
        if(audio.requestAudioFocus(focus,AudioManager.STREAM_MUSIC,AudioManager.AUDIOFOCUS_GAIN)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
            throw new IllegalStateException();
        try{if(playing())no(q(),"f");}catch(Exception ignored){}
        player.start();
    }
    long position(){return player.getCurrentPosition();}
    void seek(long ms){if(ready)player.seekTo((int)Math.max(0,Math.min(player.getDuration(),ms)));}
    void toggle(){
        if(!ready)return;
        try{if(player.isPlaying()){player.pause();remember();}else play();}catch(Exception e){fail(card);}
    }
    void release(){
        H.removeCallbacks(timeout);
        remember();
        ready=false;
        if(player!=null){synchronized(player){player.release();}player=null;}
        if(audio!=null)audio.abandonAudioFocus(focus);
        if(card!=null)card.file=null;
    }
    public void onDestroy(){
        release();
        if(overlay==card)hide();
        super.onDestroy();
    }
}
