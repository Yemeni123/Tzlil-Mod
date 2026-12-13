package com.tzlil.patch;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.util.Log;

public class ReleaseHost extends Activity {
    AppWidgetHost host;
    int widget;
    static final String PKG="com.tzlil.player.plus";
    public void onCreate(Bundle b){
        super.onCreate(b);
        host=new AppWidgetHost(this,1702);
        host.startListening();
        widget=host.allocateAppWidgetId();
        AppWidgetManager m=AppWidgetManager.getInstance(this);
        if(!m.bindAppWidgetIdIfAllowed(widget,new ComponentName(PKG,"com.tzlil.patch.QueueWidget")))
            throw new AssertionError("Host not bound");
        AppWidgetHostView view=host.createView(this,widget,m.getAppWidgetInfo(widget));
        setContentView(view);
        view.postDelayed(()->check(view,20),1500);
    }
    void check(AppWidgetHostView view,int tries){
        try{
            Context provider=createPackageContext(PKG,0);
            for(String key:new String[]{"edit","play"}){
                android.widget.ImageView icon=view.findViewById(QueueWidget.id(provider,key));
                if(icon==null||icon.getDrawable()==null||!icon.hasOnClickListeners())throw new AssertionError(key);
            }
            int x=-1;
            for(String key:new String[]{"prev","back","play","forward","next"}){
                View v=view.findViewById(QueueWidget.id(provider,key));
                if(v==null||!v.isShown()||!v.hasOnClickListeners()||v.getLeft()<=x)throw new AssertionError(key);
                x=v.getLeft();
            }
            Log.i("ReleaseHost","Signed widget OK");
        }catch(Exception|AssertionError e){
            if(tries==0)throw new AssertionError(e);
            view.postDelayed(()->check(view,tries-1),500);
        }
    }
    protected void onDestroy(){
        if(widget>0)host.deleteAppWidgetId(widget);
        host.stopListening();super.onDestroy();
    }
}
