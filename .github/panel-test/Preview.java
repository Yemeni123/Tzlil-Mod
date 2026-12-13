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
        check(-6);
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
        if(!v.isShown()||v.getAlpha()==0f) return null;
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
    boolean popup;
    public void plusPopup(){popup=true;}
    void deliver(String type){
        android.net.Uri u=android.net.Uri.parse(T3.e.song.o);
        android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_VIEW);
        intent.setDataAndType(u,type);
        ExternalAudio.received(this,intent);
        if(type.startsWith("audio/")){
            ExternalAudio.route(this);
            if(popup)throw new AssertionError("Stock popup");
        }
        ExternalAudio.resolved(this,u,T3.e.song);
        if(type.startsWith("audio/")){
            T3.e.Item wrong=new T3.e.Item();wrong.a="2";
            if(ExternalAudio.initial(java.util.Collections.singletonList(wrong),0,7000)!=7000)throw new AssertionError("Wrong song");
            T3.e.position=ExternalAudio.initial(java.util.Collections.singletonList(T3.e.q.J0()),0,95000);
        }
    }
    void swipe(int sign){
        long t=android.os.SystemClock.uptimeMillis();
        View root=find("תור השמעה");
        while(!(root instanceof android.widget.ScrollView))root=(View)root.getParent();
        root=(View)root.getParent();
        for(int i=0;i<3;i++){
            android.view.MotionEvent event=android.view.MotionEvent.obtain(t,t+30*i,
                i==0?0:i==1?2:1,200,370+sign*150*Math.min(i,1),0);
            root.dispatchTouchEvent(event);event.recycle();
        }
    }
    void touch(View handle,int action,float x,float y){
        long now=android.os.SystemClock.uptimeMillis();
        android.view.MotionEvent e=android.view.MotionEvent.obtain(now,now,action,x,y,0);
        handle.dispatchTouchEvent(e);e.recycle();
    }
    void check(int step){
        PlayerPanel.H.postDelayed(()->{
            try {
                switch(step){
                    case -6:
                        swipe(-1);break;
                    case -5:
                        find("שיר שני"); if(T3.e.index!=1)
                            throw new AssertionError("Next swipe");
                        swipe(1);break;
                    case -4:
                        if(T3.e.index!=0)throw new AssertionError("Previous swipe");
                        find("שיר לדוגמה");break;
                    case -3: find("תור השמעה").performClick();break;
                    case -2: ((TextView)find("חיפוש בתור")).setText("שני");break;
                    case -1: find("שיר שני").performClick();break;
                    case 0:
                        find("03:45").performClick();
                        find("−02:10").performClick();
                        find("03:45");
                        if(T3.e.selected!=1)throw new AssertionError("Wrong queue action");
                        find("שיר לדוגמה");
                        float last=-1;
                        for(String label:new String[]{"♡","שיר קודם","השהיה","שיר הבא","×"}){
                            float x=find(label).getX();
                            if(x<=last)throw new AssertionError("Wrong order");
                            last=x;
                        }
                        if(find("−10").getX()>=find("+10").getX())throw new AssertionError("Seek order");
                        find("מילים");find("תור השמעה");find("מועדפים");find("האלבום");
                        find("אפשרויות").performClick();break;
                    case 1:
                        for(View root:android.view.inspector.WindowInspector.getGlobalWindowViews())
                            if(match(root,"הצגת הזמן שנותר")!=null)throw new AssertionError("Duplicate setting");
                        find("סגירה לאחר פתיחת המכשיר").performClick();
                        if(PlayerPanel.unlockEnabled(this))throw new AssertionError("Unlock still enabled");
                        find("סגירה לאחר פתיחת המכשיר").performClick();
                        if(!PlayerPanel.unlockEnabled(this))throw new AssertionError("Unlock still disabled");
                        android.widget.Switch auth=(android.widget.Switch)find("אימות מערכת בהדלקת המסך");
                        if(auth.isChecked())throw new AssertionError("Unlock must be opt-in");
                        auth.performClick();
                        if(!getSharedPreferences("plus_lock",0).getBoolean("system_auth",false))throw new AssertionError("Missing preference");
                        auth.performClick();
                        find("טיימר").performClick();break;
                    case 2:
                        find("שעות");find("דקות");find("שניות");find("הפעלה");
                        find("לפי שירים").performClick();break;
                    case 3:
                        find("מספר שירים");find("לפי זמן").performClick();break;
                    case 4:
                        find("15 דק").performClick();break;
                    case 5:
                        find("⋯   נותר");
                        PlayerPanel.mainResumed(this);
                        if(PlayerPanel.overlay!=null)throw new AssertionError("Internal overlay");
                        deliver("text/plain");break;
                    case 6:
                        if(PlayerPanel.overlay!=null)throw new AssertionError("Non-audio overlay");
                        deliver("audio/mpeg");break;
                    case 7:
                        if(T3.e.position!=0)throw new AssertionError("Auto-resumed");
                        find("המשך מ־1:35").performClick();
                        if(T3.e.position!=95000)throw new AssertionError("Resume failed");
                        if(PlayerPanel.overlay.resume!=null)throw new AssertionError("Stale offer");
                        PlayerPanel.overlay.offer(0,"1");
                        if(PlayerPanel.overlay.resume!=null)throw new AssertionError("New song offer");
                        PlayerPanel.overlay.offer(8000,"1");
                        PlayerPanel.overlay.resume.getChildAt(0).performClick();
                        if(T3.e.position!=95000)throw new AssertionError("Dismiss sought");
                        Log.i(TAG,"Resume tests passed");
                        find("פתיחה באפליקציה");find("03:45");
                        find("מזעור הנגן").performClick();break;
                    case 8:
                        FloatingPlayer mini=PlayerPanel.overlay;
                        if(mini.params.x+mini.params.width<mini.width()-mini.px(8)||mini.params.y>mini.height()/6)
                            throw new AssertionError("Bubble not docked");
                        find("הרחבת הנגן הצף").performClick();
                        if(mini.params.x!=mini.expandedX||mini.params.y!=mini.expandedY)
                            throw new AssertionError("Expanded position lost");
                        Log.i(TAG,"Bubble dock and restore OK");break;
                    case 9:
                        find("פתיחה באפליקציה").performClick();break;
                    case 10:
                        if(popup||PlayerPanel.overlay!=null||!returned)throw new AssertionError("Return failed");
                        if(T3.e.paused)throw new AssertionError("Handoff interrupted");
                        if(!PlayerPanel.showExternal())throw new AssertionError("No overlay");
                        break;
                    case 11:
                        find("סגירת הנגן הצף").performClick();
                        if(!T3.e.paused||PlayerPanel.overlay!=null)throw new AssertionError("Close did not pause");
                        T3.e.paused=false;
                        if(!PlayerPanel.showExternal())throw new AssertionError("No overlay");
                        PlayerPanel.overlay.resize(true);
                        break;
                    case 12:
                        if(T3.e.paused)throw new AssertionError("Minimize interrupted");
                        touch(PlayerPanel.overlay.bubble,0,20,20);
                        touch(PlayerPanel.overlay.bubble,2,140,260);
                        break;
                    case 13:
                        FloatingPlayer drag=PlayerPanel.overlay;
                        int[] xy=new int[2];drag.drop.getLocationOnScreen(xy);
                        touch(drag.bubble,1,xy[0]+drag.drop.getWidth()/2,xy[1]+drag.drop.getHeight()/2);
                        if(!T3.e.paused||PlayerPanel.overlay!=null)throw new AssertionError("Drag did not pause");
                        T3.e.paused=false;
                        drag.dismissByUser();
                        if(T3.e.paused)throw new AssertionError("Stale overlay");
                        Log.i(TAG,"Close, drag, minimize and handoff OK");
                        android.net.Uri u=android.net.Uri.parse("content://com.tzlil.patch.fixture/tone.wav");
                        ExternalAudio.received(this,new android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(u,"audio/wav"));
                        ExternalAudio.route(this);
                        if(!ExternalAudio.outsideLibrary(this,u,"tone.wav"))throw new AssertionError("No route");
                        break;
                    case 14:
                        find("tone.wav");find("קובץ מחוץ לספרייה");
                        FloatingPlayer card=PlayerPanel.overlay;
                        if(card.open.isShown()||!card.file.player.isPlaying()||card.file.position()<1)throw new AssertionError("Not playing");
                        card.toggle.performClick();
                        if(card.file.player.isPlaying())throw new AssertionError("Not paused");
                        card.file.seek(10000);break;
                    default:
                        if(PlayerPanel.overlay.file.position()<9000)throw new AssertionError("Seek failed");
                        FloatingPlayer direct=PlayerPanel.overlay;
                        direct.toggle.performClick();
                        FilePlayback file=direct.file;
                        if(!file.player.isPlaying())throw new AssertionError("No direct audio");
                        find("סגירת הנגן הצף").performClick();
                        if(PlayerPanel.overlay!=null||file.player.isPlaying())throw new AssertionError("Direct audio survived close");
                        T3.e.paused=false;
                        Log.i(TAG,"PASSED");return;
                }
                check(step+1);
            } catch(Throwable t){Log.e(TAG,"FAILED",t);}
        },2400);
    }
}
