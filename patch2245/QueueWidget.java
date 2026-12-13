package com.tzlil.patch;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.View;
import android.widget.*;
import java.util.*;
import java.util.concurrent.Executors;
import static com.tzlil.patch.PlayerPanel.*;

public final class QueueWidget extends AppWidgetProvider {
    static final String ID=AppWidgetManager.EXTRA_APPWIDGET_ID;
    static final int FLAGS=PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE;
    static SharedPreferences prefs(Context a,int id){return a.getSharedPreferences("plus_queue_"+id,0);}
    static int res(Context a,String type,String key){
        // apktool changes the manifest ID only. Resolve against the installed resource table.
        android.content.res.Resources r=a.getResources();
        int icon=a.getApplicationInfo().icon;
        String owner=icon!=0?r.getResourcePackageName(icon):a.getPackageName();
        int value=r.getIdentifier(key,type,owner);
        if(value==0)value=r.getIdentifier(key,type,"com.tzlil.player");
        return value;
    }
    static int id(Context a,String key){return res(a,"id","pq_"+key);}
    static int[] widgets(Context a){return AppWidgetManager.getInstance(a).getAppWidgetIds(new ComponentName(a,QueueWidget.class));}
    static Object track(int index)throws Exception{return call(q(),"U0",new Class[]{int.class},index);}
    static Object song(Object item)throws Exception{
        return ((Map<?,?>)no(get(c(),"d"),"m")).get(Long.valueOf(get(item,"a").toString()));
    }
    static String artist(Object item){
        try{Object by=get(get(item,"d"),"b");return by==null?"":by.toString();}catch(Exception e){return "";}
    }
    static Object timeline;
    static int index=-1; static volatile int count;
    static boolean active,liked;
    static volatile Bitmap art;
    static String artKey;
    static final java.util.concurrent.ExecutorService loader=Executors.newSingleThreadExecutor();
    static void load(Context a,Object item,String key){
        if(Objects.equals(key,artKey))return;
        artKey=key;art=null;
        if(item==null)return;
        try{
            Object meta=get(item,"d");
            Uri image=(Uri)get(meta,"m");
            byte[] raw=(byte[])get(meta,"k");
            if(image==null||!"content".equals(image.getScheme())){
                long album=(Long)get(song(item),"e");
                image=album>0?ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"),album):null;
            }
            final Uri uri=image;
            if(uri!=null||raw!=null)loader.execute(()->{
                try{
                    Bitmap b=FloatingPlayer.artwork(a,uri,raw,128);
                    if(b!=null)H.post(()->{if(key.equals(artKey)){art=b;refresh(a,true);}});
                }catch(Exception ignored){}
            });
        }catch(Exception ignored){}
    }
    static int background(Context a,int mode){
        if(mode==2)mode=(a.getResources().getConfiguration().uiMode&48)==32?1:0;
        if(mode==0)return 0xfff1f5f9;
        if(mode==3&&art!=null)try{return Color.rgb(Color.red(art.getPixel(art.getWidth()/2,art.getHeight()/2))/2,
                Color.green(art.getPixel(art.getWidth()/2,art.getHeight()/2))/2,Color.blue(art.getPixel(art.getWidth()/2,art.getHeight()/2))/2);}catch(Exception ignored){}
        if(mode==4&&Build.VERSION.SDK_INT>=27)try{
            WallpaperColors colors=WallpaperManager.getInstance(a).getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
            if(colors!=null)return colors.getPrimaryColor().toArgb();
        }catch(Exception ignored){}
        return BG;
    }
    static int ink(int bg){return Color.red(bg)*299+Color.green(bg)*587+Color.blue(bg)*114>150000?INK:FG;}
    static PendingIntent button(Context a,int widget,String op){
        Intent i=new Intent(a,QueueWidget.class).setAction("plus."+op).putExtra(ID,widget);
        return PendingIntent.getBroadcast(a,widget,i,op.equals("row")?
            PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0):FLAGS);
    }
    static final Map<Integer,Integer> pages=new HashMap<>();
    static Runnable retry;
    static int attempts;
    static void refresh(Context context,boolean force){
        try{
            Context a=context.getApplicationContext();
            int[] ids=widgets(a);
            if(ids.length==0)return;
            Object t=null,item=null;
            int n=0,pos=-1;
            boolean on=false,fav=false;
            try{
                Object p=q();
                t=no(p,"o0");n=(int)num(p,"Q0");pos=(int)num(p,"Y");on=playing();
                if(pos>=0&&pos<n){
                    item=track(pos);
                    fav=((Set<?>)no(get(c(),"J0"),"getValue")).contains(Long.valueOf(get(item,"a").toString()));
                }
            }catch(Exception ignored){}
            if(retry!=null){H.removeCallbacks(retry);retry=null;}
            if(n==0&&attempts<5){
                // The launcher can request the widget before the library restores its queue.
                retry=()->refresh(a,false);
                H.postDelayed(retry,500L<<attempts++);
            }else if(n>0)attempts=0;
            if(pos!=index||count!=n)pages.clear();
            if(!force&&timeline==t&&count==n&&pos==index&&on==active&&fav==liked)return;
            timeline=t;index=pos;count=n;active=on;liked=fav;
            load(a,item,item==null?null:String.valueOf(get(item,"a")));
            for(int widget:ids){
                try{render(a,widget,item);}
                catch(Exception e){android.util.Log.w("TzlilPatch","Widget render failed",e);}
            }
        }catch(Exception e){android.util.Log.w("TzlilPatch","Queue widget",e);}
    }
    static Bitmap control(boolean gear,boolean pause,int color,int ink){
        Bitmap b=Bitmap.createBitmap(144,144,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);c.scale(3,3);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);
        if(gear){
            c.drawCircle(24,24,17,p);
            for(int i=0;i<8;i++){
                c.drawRoundRect(20,2,28,11,2,2,p);
                c.rotate(45,24,24);
            }
            p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            c.drawCircle(24,24,8,p);
        }else{
            c.drawCircle(24,24,23,p);p.setColor(ink);
            if(pause){
                c.drawRoundRect(15,13,21,35,1.6f,1.6f,p);
                c.drawRoundRect(27,13,33,35,1.6f,1.6f,p);
            }else{
                Path t=new Path();t.moveTo(18,12);t.lineTo(36,24);t.lineTo(18,36);t.close();c.drawPath(t,p);
            }
        }
        return b;
    }
    static void render(Context a,int widget,Object item)throws Exception{
        SharedPreferences p=prefs(a,widget);
        int bg=background(a,p.getInt("theme",1)),fg=ink(bg),accent=fg==INK?0xff006753:MINT;
        int style=p.getInt("style",2);
        AppWidgetManager m=AppWidgetManager.getInstance(a);
        RemoteViews v=new RemoteViews(a.getPackageName(),res(a,"layout","plus_queue"));
        v.setInt(id(a,"root"),"setBackgroundColor",(bg&0xffffff)|((255-p.getInt("alpha",8)*255/100)<<24));
        v.setTextViewText(id(a,"title"),item==null?"צליל פלוס":title(item));
        v.setTextViewText(id(a,"artist"),item==null?"פתיחת הנגן":artist(item));
        v.setImageViewBitmap(id(a,"play"),control(false,active,accent,ink(accent)));
        v.setImageViewBitmap(id(a,"edit"),control(true,false,fg,0));
        v.setContentDescription(id(a,"play"),active?"השהיה":"הפעלה");
        v.setTextViewText(id(a,"fav"),liked?"♥":"♡");
        v.setTextViewText(id(a,"count"),count==0?"פתיחת הנגן לבחירת שיר":"התור הנוכחי  ·  "+(index+1)+" / "+count);
        for(String key:new String[]{"title","artist","fav","back","prev","next","forward","add","count"})
            v.setTextColor(id(a,key),key.equals("count")||key.equals("play")||key.equals("fav")&&liked?accent:fg);
        for(String key:new String[]{"fav","back","prev","play","next","forward"})
            v.setOnClickPendingIntent(id(a,key),button(a,widget,key));
        for(String key:new String[]{"art","add","fav","back","forward"}){
            boolean jump=key.equals("back")||key.equals("forward");
            boolean show=jump?style!=0&&p.getBoolean(style+"jump",true):p.getBoolean(style+key,true);
            v.setViewVisibility(id(a,key),show?View.VISIBLE:View.GONE);
        }
        if(art!=null)v.setImageViewBitmap(id(a,"art"),art);
        else v.setImageViewResource(id(a,"art"),res(a,"drawable","ic_launcher_fg"));
        Intent launch=a.getPackageManager().getLaunchIntentForPackage(a.getPackageName());
        if(launch!=null)for(String key:new String[]{"open","art","count"})
            v.setOnClickPendingIntent(id(a,key),PendingIntent.getActivity(a,widget,launch,FLAGS));
        v.setOnClickPendingIntent(id(a,"edit"),PendingIntent.getActivity(a,widget,new Intent(a,QueueSettings.class).putExtra(ID,widget),FLAGS));
        v.setOnClickPendingIntent(id(a,"add"),PendingIntent.getActivity(a,widget,new Intent(a,QueueWidget.Add.class),FLAGS));
        v.setViewVisibility(id(a,"count"),style==2?View.VISIBLE:View.GONE);
        v.setViewVisibility(id(a,"list"),style==2&&count>0?View.VISIBLE:View.GONE);
        if(style==2&&count>0){
            if(Build.VERSION.SDK_INT>=31){
                int start=pages.containsKey(widget)?pages.get(widget):Math.max(0,index)/QueueRows.PAGE*QueueRows.PAGE;
                QueueRows.bind(a,v,start,fg);
            }else{
                Intent adapter=new Intent(a,QueueRows.class).setData(Uri.parse("plusqueue://widget/"+widget)).putExtra(ID,widget);
                v.setRemoteAdapter(id(a,"list"),adapter);
                v.setScrollPosition(id(a,"list"),Math.max(0,index-1));
            }
            v.setPendingIntentTemplate(id(a,"list"),button(a,widget,"row"));
        }
        m.updateAppWidget(widget,v);
        if(style==2&&Build.VERSION.SDK_INT<31)m.notifyAppWidgetViewDataChanged(widget,id(a,"list"));
    }
    public void onUpdate(Context a,AppWidgetManager m,int[] ids){attempts=0;refresh(a,true);}
    public void onDeleted(Context a,int[] ids){for(int i:ids){pages.remove(i);prefs(a,i).edit().clear().apply();}}
    public void onAppWidgetOptionsChanged(Context a,AppWidgetManager m,int i,Bundle b){refresh(a,true);}
    public void onReceive(Context a,Intent i){
        String op=i.getAction();
        if(op==null||!op.startsWith("plus.")){super.onReceive(a,i);return;}
        try{
            switch(op.substring(5)){
                case "row":
                    if(i.hasExtra("page")){
                        int start=i.getIntExtra("page",-1);
                        if(start>=0&&start<count&&start%QueueRows.PAGE==0){
                            pages.put(i.getIntExtra(ID,-1),start);
                            refresh(a,true);
                        }
                        return;
                    }
                    int pos=i.getIntExtra("pos",-1);
                    if(pos<0||!String.valueOf(get(track(pos),"a")).equals(i.getStringExtra("song")))throw new IllegalStateException();
                    call(c(),"f0",new Class[]{int.class},pos);break;
                case "play":action("W0");break;
                case "prev":action("m0");break;
                case "next":action("U");break;
                case "back":seek("D0",-10000);break;
                case "forward":seek("D0",10000);break;
                case "fav":no(service,"plusFavorite");break;
            }
        }catch(Exception e){Toast.makeText(a,"יש לפתוח את הנגן ולבדוק את התור",0).show();}
        H.postDelayed(()->refresh(a,true),250);
    }
    public static final class Add extends Activity {
        protected void onCreate(Bundle b){
            super.onCreate(b);
            try{
                Object model=get(getApplication(),"n"),selected=song(track((int)num(q(),"Y")));
                if(selected==null||model==null)throw new IllegalStateException();
                call(model,"r0",new Class[]{List.class},Collections.singletonList(selected));
                startActivity(getPackageManager().getLaunchIntentForPackage(getPackageName()));
            }catch(Exception e){Toast.makeText(this,"פתחו שיר מהספרייה בנגן",0).show();}
            finish();
        }
    }
}
