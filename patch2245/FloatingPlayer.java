package com.tzlil.patch;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static com.tzlil.patch.PlayerPanel.*;

/** One overlay per playback service. The controller remains the only audio source. */
final class FloatingPlayer {
    final Context a;
    final WindowManager wm;
    final WindowManager.LayoutParams params;
    final LinearLayout card, expanded;
    final FrameLayout bubble;
    final ImageView big, small;
    final TextView name, artist, elapsed, total, drop;
    final SeekBar progress;
    final ExecutorService loader=Executors.newSingleThreadExecutor();
    boolean direct;
    java.lang.ref.WeakReference<Activity> host;
    Uri uri;
    FilePlayback file;
    Button toggle;
    final LinearLayout normal,solo;
    final TextView open;
    boolean compact, seeking; volatile boolean closed;
    Object item;
    long duration;
    int generation;

    int px(int n){return dp(a,n);}
    WindowManager.LayoutParams window(int width,int height){
        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:
                WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams w=new WindowManager.LayoutParams(width,height,type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        w.gravity=Gravity.TOP|Gravity.LEFT;
        return w;
    }
    int width(){return a.getResources().getDisplayMetrics().widthPixels;}
    int height(){return a.getResources().getDisplayMetrics().heightPixels;}
    int cardWidth(){return compact?px(62):Math.min(width()-px(12),px(306));}

    FloatingPlayer(Context context){
        a=context;wm=a.getSystemService(WindowManager.class);
        params=window(cardWidth(),-2);params.x=(width()-params.width)/2;params.y=px(100);
        card=col(a);card.setPadding(0,0,0,0);
        GradientDrawable shell=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xda204454,0xda101d30,0xda162538});
        shell.setCornerRadius(px(24));shell.setStroke(px(1),0xff456575);card.setBackground(shell);
        bubble=new FrameLayout(a);card.addView(bubble,px(62),px(62));
        small=cover(bubble,54);bubble.setVisibility(View.GONE);
        bubble.setContentDescription("הרחבת הנגן הצף");
        drag(bubble,()->resize(false));
        expanded=col(a);expanded.setBackground(null);card.addView(expanded);
        LinearLayout header=lineRow(expanded);header.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout album=new FrameLayout(a);header.addView(album,px(50),px(56));
        big=cover(album,48);album.setContentDescription("מזעור הנגן");
        drag(album,()->resize(true));
        LinearLayout titles=col(a);titles.setBackground(null);
        header.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
        name=caption(titles,15,FG);name.setTypeface(null,Typeface.BOLD);
        artist=caption(titles,12,0xffbdd7e2);
        drag(titles,this::launch);
        mini(header,"−","מזעור",()->resize(true));
        mini(header,"×","סגירת הנגן הצף",this::dismissByUser);
        LinearLayout timeline=lineRow(expanded);timeline.setGravity(Gravity.CENTER_VERTICAL);
        elapsed=stamp(timeline);progress=new SeekBar(a);
        progress.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);progress.setMax(1000);
        progress.setThumbTintList(ColorStateList.valueOf(MINT));
        progress.setProgressTintList(ColorStateList.valueOf(MINT));
        timeline.addView(progress,new LinearLayout.LayoutParams(0,px(38),1));total=stamp(timeline);
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){dismissOffer();seeking=true;}
            public void onProgressChanged(SeekBar b,int n,boolean user){
                if(user)elapsed.setText(time(duration*n/1000));
            }
            public void onStopTrackingTouch(SeekBar b){
                try{if(direct){file.seek(duration*b.getProgress()/1000);return;}if(duration>0&&item!=null&&item.equals(no(q(),"J0")))
                    seek("E0",duration*b.getProgress()/1000);
                }catch(Exception ignored){}finally{seeking=false;}
            }
        });
        transport(a,expanded);
        normal=(LinearLayout)expanded.getChildAt(expanded.getChildCount()-1);
        solo=lineRow(expanded);solo.setVisibility(View.GONE);
        button(a,solo,"−10",()->file.seek(file.position()-10000));
        toggle=button(a,solo,"Ⅱ",()->file.toggle());style(toggle,true);
        button(a,solo,"+10",()->file.seek(file.position()+10000));
        open=label(a,"פתיחה באפליקציה  ↗");
        open.setTextColor(MINT);open.setTypeface(null,1);expanded.addView(open,-1,px(37));
        drag(open,this::launch);
        drop=label(a,"×  הסרה");drop.setBackground(surface(a,0xff953547,25));
    }
    LinearLayout lineRow(LinearLayout p){LinearLayout v=row(a);p.addView(v);return v;}
    TextView stamp(LinearLayout p){
        TextView t=label(a,"00:00");t.setTextSize(11);t.setTextDirection(View.TEXT_DIRECTION_LTR);
        p.addView(t,px(45),-2);return t;
    }
    TextView caption(LinearLayout p,int size,int color){
        TextView t=label(a,"");t.setTextSize(size);t.setTextColor(color);t.setSingleLine();
        t.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);p.addView(t,-1,px(22));return t;
    }
    void mini(LinearLayout p,String text,String description,Runnable action){
        TextView b=label(a,text);b.setContentDescription(description);b.setTextSize(22);
        b.setOnClickListener(v->action.run());p.addView(b,px(36),px(44));
    }
    ImageView cover(FrameLayout frame,int size){
        ImageView image=new ImageView(a);image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImageResource(a.getApplicationInfo().icon);
        image.setBackground(surface(a,INK,size==54?27:14));image.setClipToOutline(true);
        frame.addView(image,new FrameLayout.LayoutParams(px(size),px(size),Gravity.CENTER));
        return image;
    }
    void launch(){
        if(direct)return;
        KeyguardManager key=a.getSystemService(KeyguardManager.class);
        if(key!=null&&key.isDeviceLocked()){
            Toast.makeText(a,"פתחו את הנעילה תחילה",0).show();return;
        }
        try{
            Intent i=a.getPackageManager().getLaunchIntentForPackage(a.getPackageName());
            if(i==null)throw new IllegalStateException();
            a.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
            hide();
        }catch(RuntimeException e){Toast.makeText(a,"לא ניתן לפתוח את האפליקציה",0).show();}
    }
    LinearLayout resume;
    String resumeId;
    final Runnable expire=this::dismissOffer;
    void dismissOffer(){
        card.removeCallbacks(expire);
        if(resume!=null)remove(resume);
        resume=null;
    }
    boolean matches(String id){
        try{return direct?file!=null&&file.ready:id.equals(String.valueOf(get(no(q(),"J0"),"a")));}
        catch(Exception ignored){return false;}
    }
    void offer(long ms,String id){
        dismissOffer();
        if(ms<2000||closed||compact||!matches(id))return;
        try{
            long length=direct?file.player.getDuration():num(c(),"A");
            if(length>0&&ms>=length)return;
            resumeId=id;
            resume=row(a);
            resume.setBackground(surface(a,0xff193348,24));
            resume.setElevation(px(4));
            TextView close=label(a,"×");
            close.setContentDescription("סגירת הצעת המשך");
            close.setTextSize(18);
            close.setOnClickListener(v->dismissOffer());
            resume.addView(close,px(36),-1);
            TextView jump=label(a,"המשך מ־"+time(ms).replaceFirst("^0(?=[0-9]:)",""));
            jump.setTextDirection(View.TEXT_DIRECTION_RTL);
            jump.setSingleLine();jump.setTypeface(null,Typeface.BOLD);jump.setTextSize(15);
            jump.setTextColor(MINT);
            android.graphics.drawable.Drawable history=a.getDrawable(android.R.drawable.ic_menu_recent_history).mutate();
            history.setTint(MINT);history.setBounds(0,0,px(18),px(18));
            jump.setCompoundDrawables(null,null,history,null);jump.setCompoundDrawablePadding(px(7));
            jump.setPadding(0,0,px(12),0);
            jump.setOnClickListener(v->{
                dismissOffer();
                if(!closed&&overlay==this&&matches(id)){
                    if(direct)file.seek(ms);else seek("E0",ms);
                }
            });
            resume.addView(jump,-2,-1);
            WindowManager.LayoutParams w=window(-2,px(36));
            w.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;
            w.y=Math.max(0,params.y-px(44));
            if(params.y<px(44))w.y=params.y+px(196);
            wm.addView(resume,w);
            card.postDelayed(expire,4000);
        }catch(Exception ex){dismissOffer();}
    }
    int expandedX,expandedY;
    void resize(boolean value){
        dismissOffer();
        boolean changing=compact!=value;
        if(changing&&value){expandedX=params.x;expandedY=params.y;}
        compact=value;bubble.setVisibility(value?View.VISIBLE:View.GONE);
        expanded.setVisibility(value?View.GONE:View.VISIBLE);
        params.width=cardWidth();
        if(changing&&value)move(width()-params.width-px(6),Math.min(px(64),height()/8));
        else if(changing)move(expandedX,expandedY);
        else move(params.x,params.y);
    }
    void move(int x,int y){
        dismissOffer();
        params.x=Math.max(0,Math.min(x,width()-params.width));
        params.y=Math.max(0,Math.min(y,height()-(compact?px(62):px(188))));
        try{wm.updateViewLayout(card,params);}catch(RuntimeException ex){hide();}
    }
    void startDrop(){
        if(drop.getParent()!=null)return;
        WindowManager.LayoutParams w=window(px(114),px(50));
        w.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        w.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;w.y=px(18);
        try{wm.addView(drop,w);}catch(RuntimeException ignored){}
    }
    boolean hit(MotionEvent e){
        if(!drop.isAttachedToWindow())return false;
        int[] xy=new int[2];drop.getLocationOnScreen(xy);
        return e.getRawX()>=xy[0]&&e.getRawX()<=xy[0]+drop.getWidth()
            &&e.getRawY()>=xy[1]&&e.getRawY()<=xy[1]+drop.getHeight();
    }
    void remove(View v){if(v.getParent()!=null)try{wm.removeView(v);}catch(RuntimeException ignored){}}
    void drag(View handle,Runnable tap){
        handle.setOnClickListener(v->tap.run());
        handle.setOnTouchListener(new View.OnTouchListener(){
            float x,y;int ox,oy;boolean moving;
            public boolean onTouch(View v,MotionEvent e){
                int action=e.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN){
                    x=e.getRawX();y=e.getRawY();ox=params.x;oy=params.y;moving=false;return true;
                }
                int dx=Math.round(e.getRawX()-x),dy=Math.round(e.getRawY()-y);
                if(action==MotionEvent.ACTION_MOVE){
                    if(!moving&&Math.hypot(dx,dy)>ViewConfiguration.get(a).getScaledTouchSlop()){
                        moving=true;startDrop();
                    }
                    if(moving){
                        move(ox+dx,oy+dy);
                        drop.setBackground(surface(a,hit(e)?0xffdd334b:0xff953547,25));
                    }
                }else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                    boolean dismiss=moving&&hit(e);remove(drop);
                    if(action==MotionEvent.ACTION_UP){
                        if(dismiss)dismissByUser();else if(!moving)v.performClick();
                    }
                }
                return true;
            }
        });
    }
    TextView loading;
    void showPending(){
        expanded.setVisibility(View.GONE);
        loading=label(a,"טוען קובץ שמע…");
        card.addView(loading,-1,px(60));
        wm.addView(card,params);
    }
    void show(){
        if(direct){
            normal.setVisibility(View.GONE);open.setVisibility(View.GONE);solo.setVisibility(View.VISIBLE);
        }
        if(loading==null)wm.addView(card,params);
        else{
            card.removeView(loading);
            loading=null;
            expanded.setVisibility(View.VISIBLE);
        }
        card.post(refresh);
    }
    // Only deliberate dismissal owns playback. Handoff and lifecycle cleanup use hide().
    void dismissByUser(){
        if(closed||overlay!=this)return;
        try{
            if(direct){
                if(file!=null&&file.card==this&&file.ready)file.player.pause();
            }else{
                // Idempotent pause also clears playWhenReady during buffering.
                no(q(),"f");
            }
        }catch(Exception e){
            android.util.Log.w("TzlilPatch","Could not pause floating playback",e);
            if(!direct){
                Toast.makeText(a,"לא ניתן להשהות את השיר",Toast.LENGTH_SHORT).show();
                return;
            }
        }
        if(overlay==this)hide();
    }
    void close(){closed=true;dismissOffer();if(file!=null)file.stopSelf();card.removeCallbacks(refresh);loader.shutdownNow();remove(drop);remove(card);}
    final Runnable refresh=new Runnable(){public void run(){
        if(closed)return;
        if(!Settings.canDrawOverlays(a)){hide();return;}
        try{
            if(resume!=null&&!matches(resumeId))dismissOffer();
            Object current=direct?null:no(q(),"J0");
            if(direct)toggle.setText(file.player.isPlaying()?"Ⅱ":"▶");
            if(current!=null&&!current.equals(item)){metadata(current);item=current;}
            if(!compact&&!seeking){
                duration=direct?file.player.getDuration():Math.max(0,num(c(),"A"));
                long pos=direct?file.position():Math.max(0,num(c(),"k0"));
                elapsed.setText(time(pos));total.setText(time(duration));
                progress.setEnabled(duration>0);
                progress.setProgress(duration==0?0:(int)Math.min(1000,pos*1000/duration));
            }
            if(params.width!=cardWidth())resize(compact);
        }catch(Exception ignored){}
        card.postDelayed(this,compact?1200:500);
    }};
    void metadata(Object current)throws Exception{
        name.setText(title(current));
        Object meta=get(current,"d"),by=get(meta,"b");
        Uri uri=null;byte[] bytes=null;
        try{
            Object track=((Map<?,?>)no(get(c(),"d"),"m")).get(Long.valueOf(get(current,"a").toString()));
            if(track!=null){
                if(by==null)by=get(track,"c");
                long id=(Long)get(track,"e");
                if(id>0)uri=ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"),id);
            }
        }catch(Exception ignored){}
        artist.setText(by==null?"צליל פלוס":by.toString());
        try{
            bytes=(byte[])get(meta,"k");
            Uri art=(Uri)get(meta,"m");
            if(art!=null&&"content".equals(art.getScheme()))uri=art;
        }catch(Exception ignored){}
        int ticket=++generation;
        small.setImageResource(a.getApplicationInfo().icon);big.setImageResource(a.getApplicationInfo().icon);
        final Uri src=uri;final byte[] raw=bytes;
        if(src==null&&raw==null)return;
        loader.execute(()->{
            try{
                Bitmap bitmap=artwork(a,src,raw,320);
                H.post(()->{if(!closed&&generation==ticket&&bitmap!=null){
                    small.setImageBitmap(bitmap);big.setImageBitmap(bitmap);
                }});
            }catch(Exception ignored){}
        });
    }
    static Bitmap artwork(Context a,Uri src,byte[] raw,int limit)throws Exception{
                BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                decode(a,src,raw,opts);
                if(opts.outWidth<=0||opts.outHeight<=0)return null;
                opts.inJustDecodeBounds=false;opts.inSampleSize=1;
                while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>limit)opts.inSampleSize*=2;
                return decode(a,src,raw,opts);
    }
    static Bitmap decode(Context a,Uri uri,byte[] bytes,BitmapFactory.Options opts)throws Exception{
        if(bytes!=null)return BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
        try(InputStream in=a.getContentResolver().openInputStream(uri)){
            return BitmapFactory.decodeStream(in,null,opts);
        }
    }
}
