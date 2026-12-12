package com.tzlil.patch;
public class Preview extends android.app.Activity {
    public void onCreate(android.os.Bundle saved) {
        super.onCreate(saved);
        PlayerPanel.install(this);
    }
}
