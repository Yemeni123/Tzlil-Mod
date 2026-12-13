package com.tzlil.patch;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.widget.*;
import android.view.*;
import android.util.Log;

public class WidgetHost extends Activity {
    AppWidgetHost host;
    int widget;
    public void onCreate(Bundle b){
        super.onCreate(b);
        try{
            IntentFilter files=new IntentFilter(Intent.ACTION_GET_CONTENT);
            files.addDataType("*/*");
            if(Destination.directoryFilter(files,"inode/directory"))throw new AssertionError("File picker accepted");
            IntentFilter dirs=new IntentFilter(Intent.ACTION_GET_CONTENT);
            dirs.addDataType("inode/directory");
            if(!Destination.directoryFilter(dirs,"inode/directory"))throw new AssertionError("Folder picker missing");
            Log.i("WidgetCheck","Folder filters OK");
        }catch(IntentFilter.MalformedMimeTypeException e){throw new AssertionError(e);}
        host=new AppWidgetHost(this,1701);
        host.startListening();
        widget=host.allocateAppWidgetId();
        AppWidgetManager m=AppWidgetManager.getInstance(this);
        if(!m.bindAppWidgetIdIfAllowed(widget,new ComponentName(this,QueueWidget.class)))
            throw new AssertionError("Host not bound");
        AppWidgetHostView view=host.createView(this,widget,m.getAppWidgetInfo(widget));
        setContentView(view);
        T3.e.selected=-1;
        T3.e.queueSize=0;
        QueueWidget.attempts=0;
        QueueWidget.refresh(this,true);
        view.postDelayed(()->T3.e.queueSize=2,300);
        view.postDelayed(()->check(view,12),500);
    }
    void check(AppWidgetHostView view,int attempts){
        ListView list=view.findViewById(QueueWidget.id(this,"list"));
        if(list!=null&&list.getChildCount()>=2&&list.getOnItemClickListener()==null)throw new AssertionError("Missing row action template");
        if(list==null||list.getChildCount()<2){
            Log.i("WidgetCheck","Waiting for rows count="+QueueWidget.count+" attempts="+QueueWidget.attempts+" size="+T3.e.queueSize+" list="+(list==null?"missing":list.getCount()+"/"+list.getChildCount()+" height="+list.getHeight()+" visible="+list.isShown()+" focus="+hasWindowFocus()));
            if(attempts==0)throw new AssertionError("No queue rows");
            view.postDelayed(()->check(view,attempts-1),500);return;
        }
        TextView second=list.getChildAt(1).findViewById(QueueWidget.id(this,"song"));
        if(!"שיר שני".contentEquals(second.getText()))throw new AssertionError("Wrong title");
        // Exercise touch dispatch on the rendered row, including nested click targets.
        View row=list.getChildAt(1);
        long now=SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent e=MotionEvent.obtain(now,now+action*60,action,row.getWidth()/2f,row.getTop()+row.getHeight()/2f,0);
            list.dispatchTouchEvent(e);
            e.recycle();
        }
        view.postDelayed(()->{
            if(T3.e.selected!=1)throw new AssertionError("Row did not play");
            Log.i("WidgetCheck","QUEUE OK");
            view.findViewById(QueueWidget.id(this,"edit")).performClick();
        },1200);
    }
    protected void onDestroy(){
        if(widget>0)host.deleteAppWidgetId(widget);
        host.stopListening();super.onDestroy();
    }
}
