package com.tzlil.patch;
public class TestPlayback extends android.app.Service {
    public android.os.IBinder onBind(android.content.Intent intent){return null;}
    public void onCreate(){super.onCreate();PlayerPanel.attach(this);}
    public void onDestroy(){PlayerPanel.detach(this);super.onDestroy();}
}
