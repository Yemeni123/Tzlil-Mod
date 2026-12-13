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
                    return songRow(a,pos,color);
                });
                if(Looper.myLooper()==Looper.getMainLooper())task.run();else H.post(task);
                try{return task.get(2,TimeUnit.SECONDS);}catch(Exception e){task.cancel(false);return null;}
            }
        };
    }

    static RemoteViews songRow(Context a,int pos,int color)throws Exception{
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
    }

    static RemoteViews pageRow(Context a,String label,int page,int color){
        RemoteViews row=new RemoteViews(a.getPackageName(),res(a,"layout","plus_song"));
        row.setTextViewText(id(a,"song"),label);
        row.setTextColor(id(a,"song"),color);
        row.setOnClickFillInIntent(id(a,"row"),new Intent().putExtra("page",page));
        return row;
    }

    // Keep the parcel well below Binder limits. Navigation rows retain the entire queue.
    static final int PAGE=48;
    @android.annotation.TargetApi(31)
    static void bind(Context a,RemoteViews view,int start,int color){
        RemoteViews.RemoteCollectionItems.Builder rows=new RemoteViews.RemoteCollectionItems.Builder()
            .setViewTypeCount(1).setHasStableIds(false);
        int end=Math.min(count,start+PAGE);
        if(start>0)rows.addItem(-2,pageRow(a,"שירים קודמים",start-PAGE,color));
        for(int pos=start;pos<end;pos++){
            try{rows.addItem(pos,songRow(a,pos,color));}
            catch(Exception e){android.util.Log.w("TzlilPatch","Queue row unavailable",e);}
        }
        if(end<count)rows.addItem(-3,pageRow(a,"שירים נוספים",end,color));
        view.setRemoteAdapter(id(a,"list"),rows.build());
        view.setScrollPosition(id(a,"list"),index>=start&&index<end?Math.max(0,index-start-1+(start>0?1:0)):0);
    }
}
