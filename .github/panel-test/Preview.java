package com.tzlil.patch;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.util.Log;

public class Preview extends android.app.Activity {
    private static final String TAG="PanelTest";
    public void onCreate(android.os.Bundle saved) {
        super.onCreate(saved);
        startService(new android.content.Intent(this,TestPlayback.class));
        PlayerPanel.install(this);
        check(0);
    }
    boolean returned;
    protected void onNewIntent(android.content.Intent i){super.onNewIntent(i);returned=true;}
    View find(String label) {
        for (View root:android.view.inspector.WindowInspector.getGlobalWindowViews()) {
            View v=match(root,label);
            if(v!=null) return v;
        }
        throw new AssertionError("Missing "+label);
    }
    View match(View v,String label){
        if(!v.isShown()) return null;
        if(label.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()) || v instanceof TextView && ((TextView)v).getText().toString().startsWith(label)){
            int[] xy=new int[2];v.getLocationOnScreen(xy);
            Log.i(TAG,label+" @ "+xy[0]+","+xy[1]+" size="+v.getWidth()+"x"+v.getHeight());
            if(xy[0]<0||xy[1]<0||xy[0]+v.getWidth()>480||xy[1]+v.getHeight()>854)
                throw new AssertionError("Outside display "+label);
            return v;
        }
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                View child=match(g.getChildAt(i),label);
                if(child!=null)return child;
            }
        }
        return null;
    }
    void check(int step){
        getWindow().getDecorView().postDelayed(()->{
            try {
                switch(step){
                    case 0:
                        find("שיר לדוגמה");
                        float last=-1;
                        for(String label:new String[]{"|◀","−10","Ⅱ","+10","▶|"}){
                            float x=find(label).getX();
                            if(x<=last)throw new AssertionError("Wrong order");
                            last=x;
                        }
                        find("טיימר").performClick();break;
                    case 1:
                        find("שעות");find("דקות");find("שניות");find("הפעלה");
                        find("לפי שירים").performClick();break;
                    case 2:
                        find("מספר שירים");find("לפי זמן").performClick();break;
                    case 3:
                        find("15 דק").performClick();break;
                    case 4:
                        find("נותר ");
                        PlayerPanel.mainResumed(this);break;
                    case 5:
                        find("♫  נגן צף").performClick();break;
                    case 6:
                        find("פתיחה באפליקציה");find("01:35");find("03:45");
                        find("מזעור הנגן").performClick();break;
                    case 7:
                        find("הרחבת הנגן הצף").performClick();break;
                    case 8:
                        find("סגירת הנגן הצף").performClick();break;
                    case 9:
                        if(PlayerPanel.overlay!=null)throw new AssertionError("Close failed");
                        find("♫  נגן צף").performClick();break;
                    case 10:
                        find("פתיחה באפליקציה").performClick();break;
                    default:
                        if(PlayerPanel.overlay!=null||!returned)throw new AssertionError("Return failed");
                        Log.i(TAG,"PASSED");return;
                }
                check(step+1);
            } catch(Throwable t){Log.e(TAG,"FAILED",t);}
        },2400);
    }
}
