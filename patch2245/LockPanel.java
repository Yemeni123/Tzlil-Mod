package com.tzlil.patch;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import static com.tzlil.patch.PlayerPanel.*;

/** Lock-only controls. All transport, queue and library operations use the host controller. */
final class LockPanel {
    final Activity a;
    final FrameLayout root;
    final ImageView art;
    final LinearLayout column;
    final SeekBar seekBar;
    final SharedPreferences preferences;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    TextView titleView, artist, album, play, heart, elapsed, total, more;
    Object last, draggingItem;
    boolean dragging;
    LinearLayout details;
    ScrollView viewport;
    TextView hint;
    int direction;
    long swipedAt;
    void slide(View view,float y,float alpha,int duration){
        view.animate().cancel();
        view.animate().translationY(y).alpha(alpha).setDuration(duration)
            .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }
    void swipe(int sign){
        direction=sign;
        swipedAt=android.os.SystemClock.uptimeMillis();
        slide(viewport,sign*px(135),0,140);
        slide(art,sign*px(90),0.12f,165);
        action(sign<0?"U":"m0");
        root.removeCallbacks(refresh);
        root.postDelayed(refresh,150);
    }
    void settle(boolean changed){
        if(changed){
            viewport.setTranslationY(-direction*px(96));viewport.setAlpha(0);
            art.setTranslationY(-direction*px(108));art.setAlpha(0);
        }
        direction=0;
        slide(hint,0,0,120);slide(viewport,0,1,245);slide(art,0,1,315);
    }
    long duration,displayedPosition;
    int px(int d){return dp(a,d);}
    LockPanel(Activity activity){
        a=activity;preferences=a.getSharedPreferences("plus_lock",Context.MODE_PRIVATE);
        art=new ImageView(a);seekBar=new SeekBar(a);
        column=new LinearLayout(a);
        root=new FrameLayout(a){
            float x,y;boolean skipped;
            public boolean dispatchTouchEvent(MotionEvent ev){
                int act=ev.getActionMasked();
                if(act==MotionEvent.ACTION_DOWN){
                    x=ev.getRawX();y=ev.getRawY();skipped=false;
                }else if(act==MotionEvent.ACTION_MOVE&&!dragging&&direction==0&&preferences.getBoolean("swipe",true)){
                    float dy=ev.getRawY()-y;
                    if(!skipped&&Math.abs(dy)>px(14)&&Math.abs(dy)>1.6*Math.abs(ev.getRawX()-x)){
                        skipped=true;
                        MotionEvent cancel=MotionEvent.obtain(ev);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();
                        viewport.animate().cancel();art.animate().cancel();hint.animate().cancel();
                    }
                    if(skipped){
                        float offset=Math.max(-px(125),Math.min(px(125),dy));
                        viewport.setTranslationY(offset);viewport.setAlpha(1);
                        art.setTranslationY(offset*.45f);art.setAlpha(1);
                        hint.setGravity(Gravity.CENTER_HORIZONTAL|(dy<0?Gravity.BOTTOM:Gravity.TOP));
                        hint.setText(dy<0?"שיר הבא":"שיר קודם");
                        hint.setAlpha(Math.min(1,Math.abs(offset)/px(72)));
                    }
                }else if(skipped&&(act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_CANCEL)){
                    float dy=ev.getRawY()-y;
                    if(act==MotionEvent.ACTION_UP&&Math.abs(dy)>=px(72))swipe(dy<0?-1:1);
                    else settle(false);
                }
                return skipped||super.dispatchTouchEvent(ev);
            }
        };
    }
    LinearLayout band(int height){
        LinearLayout r=row(a);r.setGravity(Gravity.CENTER);
        column.addView(r,-1,px(height));return r;
    }
    TextView key(LinearLayout r,String text,String desc,int size,float weight,Runnable f){
        TextView v=label(a,text);v.setContentDescription(desc);v.setTextSize(size);
        v.setTextDirection(View.TEXT_DIRECTION_LTR);
        v.setOnClickListener(b->f.run());
        v.setBackground(new android.graphics.drawable.RippleDrawable(
            ColorStateList.valueOf(0x44ffffff),null,surface(a,Color.WHITE,30)));
        r.addView(v,new LinearLayout.LayoutParams(0,-1,weight));
        return v;
    }
    final LockIcon playIcon=new LockIcon(LockIcon.Kind.PLAY);
    TextView icon(LinearLayout parent,LockIcon.Kind kind,String desc,float weight,Runnable click){
        TextView view=key(parent,"",desc,14,weight,click);
        LockIcon glyph=kind==LockIcon.Kind.PLAY?playIcon:new LockIcon(kind);
        view.setBackground(new android.graphics.drawable.RippleDrawable(
            ColorStateList.valueOf(0x55ffffff),glyph,null));
        return view;
    }
    TextView text(LinearLayout r,int size,int color){
        TextView v=label(a,"");v.setTextColor(color);v.setTextSize(size);
        v.setEllipsize(TextUtils.TruncateAt.END);v.setSingleLine();r.addView(v,-1,-2);return v;
    }
    void space(float weight){column.addView(new Space(a),new LinearLayout.LayoutParams(-1,0,weight));}
    void install(){
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xff314351,0xff172731,0xff09151b}));
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);root.addView(art,-1,-1);
        View shade=new View(a);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x92000000,0x73000000,0xb8000000,0xd9000000}));root.addView(shade,-1,-1);
        hint=label(a,"");hint.setAlpha(0);hint.setTypeface(null,Typeface.BOLD);
        hint.setPadding(0,px(36),0,px(36));root.addView(hint,-1,-1);
        viewport=new ScrollView(a);viewport.setFillViewport(true);
        viewport.setVerticalScrollBarEnabled(false);root.addView(viewport,-1,-1);
        viewport.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
        });
        column.setOrientation(LinearLayout.VERTICAL);column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(px(8),px(8),px(8),px(8));viewport.addView(column,-1,-2);
        LinearLayout top=band(58);
        icon(top,LockIcon.Kind.QUEUE,"תור השמעה",1,()->queue(a));
        TextClock clock=new TextClock(a);clock.setTextSize(36);clock.setGravity(Gravity.CENTER);
        clock.setTypeface(Typeface.create("sans-serif-light",0));clock.setTextColor(Color.WHITE);
        clock.setFormat12Hour("h:mm");clock.setFormat24Hour("HH:mm");
        top.addView(clock,new LinearLayout.LayoutParams(0,-1,2.5f));
        key(top,"מילים","מילות השיר",15,1,this::lyrics);
        TextClock date=new TextClock(a);date.setTextColor(0xffe0e7ed);date.setTextSize(14);
        date.setFormat12Hour("EEEE, d MMMM");date.setFormat24Hour("EEEE, d MMMM");
        column.addView(date,-2,-2);
        space(1.8f);
        LinearLayout info=band(110);
        key(info,"−10","חזרה עשר שניות",18,1,()->seek("D0",-10000));
        details=new LinearLayout(a);details.setOrientation(1);details.setGravity(Gravity.CENTER);
        info.addView(details,new LinearLayout.LayoutParams(0,-1,3.4f));
        titleView=text(details,20,FG);titleView.setSingleLine(false);titleView.setMaxLines(2);
        titleView.setTypeface(null,Typeface.BOLD);artist=text(details,15,FG);album=text(details,13,0xffc3d4db);
        key(info,"+10","קדימה עשר שניות",18,1,()->seek("D0",10000));
        LinearLayout progress=band(52);
        elapsed=label(a,"00:00");total=label(a,"00:00");elapsed.setTextSize(12);total.setTextSize(12);
        progress.addView(elapsed,px(50),-1);
        seekBar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);seekBar.setMax(1000);
        seekBar.setThumbTintList(ColorStateList.valueOf(FG));seekBar.setProgressTintList(ColorStateList.valueOf(FG));
        progress.addView(seekBar,new LinearLayout.LayoutParams(0,-1,1));progress.addView(total,px(50),-1);
        total.setOnClickListener(v->{flip("remaining",false);times(displayedPosition);});
        total.setContentDescription("משך השיר או זמן שנותר");
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){dragging=true;draggingItem=last;}
            public void onProgressChanged(SeekBar bar,int n,boolean user){if(user)times(duration*n/1000);}
            public void onStopTrackingTouch(SeekBar bar){
                if(duration>0&&Objects.equals(last,draggingItem))seek("E0",duration*bar.getProgress()/1000);
                dragging=false;
            }
        });
        LinearLayout controls=band(76);
        heart=key(controls,"♡","מועדפים",30,1,()->{
            try{no(service,"plusFavorite");}catch(Exception e){message("המועדפים אינם זמינים");}
        });
        icon(controls,LockIcon.Kind.PREVIOUS,"שיר קודם",1.2f,()->action("m0"));
        play=icon(controls,LockIcon.Kind.PLAY,"הפעלה",1.5f,()->action("W0"));
        icon(controls,LockIcon.Kind.NEXT,"שיר הבא",1.2f,()->action("U"));
        key(controls,"×","סגירת מסך הנגן",32,1,a::finish);
        space(1);
        more=label(a,"⋯   אפשרויות");more.setContentDescription("אפשרויות");
        more.setBackground(surface(a,0x442b424f,23));more.setTextSize(15);
        more.setOnClickListener(v->options());more.setPadding(px(18),0,px(18),0);
        column.addView(more,-2,px(44));
        TextView exit=label(a,"⌃   צליל פלוס");exit.setTextColor(0xffcad6dc);
        exit.setOnClickListener(v->a.finish());column.addView(exit,-1,px(38));
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){}
            public void onViewDetachedFromWindow(View v){worker.shutdownNow();}
        });
        applySettings();
        a.addContentView(root,new FrameLayout.LayoutParams(-1,-1));
        root.post(refresh);
    }
    void message(String s){Toast.makeText(a,s,Toast.LENGTH_SHORT).show();}
    void times(long position){
        displayedPosition=position;
        elapsed.setText(time(position));
        total.setText(preferences.getBoolean("remaining",false)?"−"+time(duration-position):time(duration));
    }
    void applySettings(){
        boolean black=preferences.getBoolean("black",false);
        art.setVisibility(black?View.GONE:View.VISIBLE);
        if(black)root.setBackgroundColor(Color.BLACK);
        else root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xff314351,0xff172731,0xff09151b}));
        root.setKeepScreenOn(preferences.getBoolean("awake",false));
    }
    void flip(String name,boolean def){
        preferences.edit().putBoolean(name,!preferences.getBoolean(name,def)).apply();applySettings();
    }
    static boolean autoClose(Activity a){
        KeyguardManager key=a.getSystemService(KeyguardManager.class);
        return key!=null&&!key.isDeviceLocked()&&!key.isKeyguardLocked()
            &&unlockEnabled(a);
    }
    boolean sawLock,requestedThisWake;
    void offerUnlock(KeyguardManager key){
        android.os.PowerManager power=a.getSystemService(android.os.PowerManager.class);
        if(power==null||!power.isInteractive()){requestedThisWake=false;return;}
        if(requestedThisWake||!preferences.getBoolean("system_auth",false)
                ||!root.isShown()||!a.hasWindowFocus()||android.os.Build.VERSION.SDK_INT<26
                ||key==null||!key.isKeyguardLocked()||!key.isDeviceSecure()||!key.isDeviceLocked())return;
        requestedThisWake=true;
        try{
            key.requestDismissKeyguard(a,new KeyguardManager.KeyguardDismissCallback(){
                @Override public void onDismissSucceeded(){
                    if(!a.isDestroyed()&&!a.isFinishing()&&!key.isDeviceLocked())a.finish();
                }
                // Cancellation leaves the controls visible until the next screen wake.
            });
        }catch(RuntimeException ex){android.util.Log.w("TzlilPatch","System unlock unavailable",ex);}
    }
    void options(){
        Dialog dialog=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        ScrollView scroll=new ScrollView(a);LinearLayout box=col(a);scroll.addView(box);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView heading=label(a,"אפשרויות השמעה");heading.setTextSize(18);box.addView(heading,-1,px(44));
        Runnable close=dialog::dismiss;
        Button sleep=button(a,line(a,box),"טיימר",()->{close.run();timer(a);});style(sleep,true);
        for(String[] setting:new String[][]{{"swipe","החלקה למעלה ולמטה למעבר שיר"},
                {"unlock","סגירה לאחר פתיחת המכשיר"},{"system_auth","אימות מערכת בהדלקת המסך"},{"black","רקע שחור במקום עטיפה"},{"awake","השארת המסך דולק"}}){
            if(setting[0].equals("system_auth")&&android.os.Build.VERSION.SDK_INT<26)continue;
            Switch toggle=new Switch(a);toggle.setText(setting[1]);toggle.setTextColor(FG);toggle.setTextSize(14);
            toggle.setChecked(preferences.getBoolean(setting[0],setting[0].equals("swipe")||setting[0].equals("unlock")));
            toggle.setOnCheckedChangeListener((v,on)->{preferences.edit().putBoolean(setting[0],on).apply();applySettings();});
            box.addView(toggle,-1,px(48));
            if(setting[0].equals("system_auth")){
                TextView hint=label(a,"Android יציע טביעת אצבע או קוד. חזרה תחזיר לנגן.");
                hint.setTextSize(12);box.addView(hint,-1,-2);
            }
        }
        box.addView(label(a,"יעד להעתקה ולהעברה"),-1,px(40));
        Destination.choices(a,box);
        button(a,line(a,box),"סגירה",close);
        dialog.setContentView(scroll);dialog.show();
        dialog.getWindow().setLayout(Math.min(px(360),a.getResources().getDisplayMetrics().widthPixels-px(16)),-2);
    }
    void lyrics(){
        try{
            Object data=get(ui(),"q");
            if(data==null||((List<?>)get(data,"a")).isEmpty()){message("אין מילים זמינות לשיר הזה");return;}
            List<?> rows=(List<?>)get(data,"a");boolean synced=(Boolean)get(data,"b");
            String[] lines=new String[rows.size()];long[] starts=new long[lines.length];
            for(int i=0;i<lines.length;i++){
                lines[i]=String.valueOf(get(rows.get(i),"b"));starts[i]=((Number)get(rows.get(i),"a")).longValue();
            }
            Object current=last;
            AlertDialog dialog=new AlertDialog.Builder(a,android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(titleView.getText()).setSingleChoiceItems(lines,-1,(d,i)->{
                    if(synced&&Objects.equals(last,current))seek("E0",Math.max(0,starts[i]));
                }).setNegativeButton("סגירה",null).show();
            H.post(new Runnable(){int index=-1;
                public void run(){
                    if(!dialog.isShowing())return;
                    if(!Objects.equals(last,current)||a.isDestroyed()){dialog.dismiss();return;}
                    if(synced)try{
                        long pos=num(c(),"k0");int i=Arrays.binarySearch(starts,pos);
                        if(i<0)i=-i-2;
                        if(i>=0&&index!=i){
                            index=i;dialog.getListView().setItemChecked(i,true);
                            dialog.getListView().smoothScrollToPositionFromTop(i,px(72));
                        }
                    }catch(Exception ignored){}
                    H.postDelayed(this,450);
                }
            });
        }catch(Exception e){message("לא ניתן להציג מילים");}
    }
    final Runnable refresh=new Runnable(){
        public void run(){
            if(a.isDestroyed()||a.isFinishing()||!root.isAttachedToWindow())return;
            KeyguardManager key=a.getSystemService(KeyguardManager.class);
            offerUnlock(key);
            if(key!=null&&key.isKeyguardLocked())sawLock=true;
            else if(sawLock&&autoClose(a)){a.finish();return;}
            else sawLock=false;
            if(root.isShown())try{
                Object current=get(ui(),"a");
                if(current!=null&&!current.equals(last)){
                    last=current;titleView.setText(String.valueOf(get(current,"b")));
                    artist.setText(String.valueOf(get(current,"c")));album.setText(String.valueOf(get(current,"d")));
                    background(current);
                    if(direction!=0)settle(true);
                }
                boolean on=playing();
                playIcon.playing(on);play.setContentDescription(on?"השהיה":"הפעלה");
                duration=Math.max(0,num(c(),"A"));seekBar.setEnabled(duration>0);
                if(!dragging){
                    long pos=Math.max(0,num(c(),"k0"));times(pos);
                    seekBar.setProgress(duration>0?(int)Math.min(1000,pos*1000/duration):0);
                }
                String state=status();more.setText(state.isEmpty()?"⋯   אפשרויות":"⋯   "+state);
                boolean fav=current!=null&&((Set<?>)no(get(c(),"J0"),"getValue")).contains(get(current,"a"));
                heart.setText(fav?"♥":"♡");heart.setTextColor(fav?0xffff8096:FG);
            }catch(Exception ignored){}
            if(direction!=0&&android.os.SystemClock.uptimeMillis()-swipedAt>550)settle(false);
            root.postDelayed(this,direction==0?450:50);
        }
    };
    void background(Object current){
        art.setImageDrawable(null);
        try{
            long id=(Long)get(current,"e");
            Uri uri=id>0?ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"),id):null;
            Object media=no(q(),"J0");
            Object meta=media==null?null:get(media,"d");
            Uri embedded=meta==null?null:(Uri)get(meta,"m");
            Uri source=embedded!=null&&"content".equals(embedded.getScheme())?embedded:uri;
            byte[] raw=meta==null?null:(byte[])get(meta,"k");
            if(source==null&&raw==null)return;
            worker.execute(()->{
                try{
                    Bitmap bmp=FloatingPlayer.artwork(a,source,raw,1024);
                    H.post(()->{if(last==current&&root.isAttachedToWindow())art.setImageBitmap(bmp);});
                }catch(Exception ignored){}
            });
        }catch(Exception ignored){}
    }
}
