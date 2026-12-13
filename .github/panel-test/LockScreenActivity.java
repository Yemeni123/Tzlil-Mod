package com.tzlil.player.ui;

public class LockScreenActivity extends android.app.Activity {
    public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(focus && getSystemService(android.app.KeyguardManager.class).isKeyguardLocked())
            android.util.Log.i("PanelTest","focused over keyguard");
    }
}
