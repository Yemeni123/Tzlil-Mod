package com.tzlil.patch;
public class TestPlayback extends android.app.Service {
    public android.os.IBinder onBind(android.content.Intent intent){return null;}
    public TestPlayback k(){return this;}
    public TestPlayback b(){return this;}
    public boolean m1(){return true;}
    public int onStartCommand(android.content.Intent i,int flags,int id){
        if(i!=null&&"locktest".equals(i.getAction())){
            T3.e.paused=true;T3.e.q.observer.changed();
            PlayerPanel.H.postDelayed(()->{android.util.Log.i("PanelTest","locked="+getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()+" overlay="+android.provider.Settings.canDrawOverlays(this));T3.e.paused=false;},5500);
        }
        return START_NOT_STICKY;
    }
    public void onCreate(){super.onCreate();PlayerPanel.attach(this);}
    public void onDestroy(){PlayerPanel.detach(this);super.onDestroy();}
}
