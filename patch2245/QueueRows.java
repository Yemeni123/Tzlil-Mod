package com.tzlil.patch;

import android.content.*;
import android.os.Looper;
import android.widget.*;
import java.util.concurrent.*;
import static com.tzlil.patch.PlayerPanel.*;
import static com.tzlil.patch.QueueWidget.*;

public final class QueueRows extends RemoteViewsService {
    public RemoteViewsFactory onGetViewFactory(Intent intent){
        final Context a=getApplicationContext();
        final int widget=intent.getIntExtra(ID,-1);
        return new RemoteViewsFactory(){
            volatile int size;
            volatile int color;
            public void onCreate(){onDataSetChanged();}
            public void onDestroy(){}
            public void onDataSetChanged(){
                size=count;
                color=ink(background(a,prefs(a,widget).getInt("theme",1)));
            }
            public int getCount(){return size;}
            public RemoteViews getLoadingView(){return null;}
            public int getViewTypeCount(){return 1;}
            public long getItemId(int position){return position;}
            public boolean hasStableIds(){return false;}
            public RemoteViews getViewAt(int pos){
                FutureTask<RemoteViews> task=new FutureTask<>(()->{
                    Object item=track(pos);
                    boolean selected=pos==index;
                    RemoteViews row=new RemoteViews(a.getPackageName(),res(a,"layout","plus_song"));
                    row.setTextViewText(id(a,"num"),selected?"▶":String.valueOf(pos+1));
                    row.setTextViewText(id(a,"song"),title(item));
                    row.setTextViewText(id(a,"by"),artist(item));
                    String duration="";
                    try{duration=time((Long)get(song(item),"f"));}catch(Exception ignored){}
                    row.setTextViewText(id(a,"time"),duration);
                    for(String key:new String[]{"num","song","by","time"})
                        row.setTextColor(id(a,key),selected?(color==INK?0xff006753:MINT):color);
                    row.setInt(id(a,"row"),"setBackgroundColor",selected?0x2466c8ae:0);
                    row.setOnClickFillInIntent(id(a,"row"),new Intent().putExtra("pos",pos).putExtra("song",String.valueOf(get(item,"a"))));
                    return row;
                });
                if(Looper.myLooper()==Looper.getMainLooper())task.run();else H.post(task);
                try{return task.get(2,TimeUnit.SECONDS);}catch(Exception e){task.cancel(false);return null;}
            }
        };
    }
}
