package com.tzlil.patch;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.lang.reflect.*;
import java.util.*;

public final class PlayerPanel {
  static final Handler H=new Handler(Looper.getMainLooper());
  static Service service; static WindowManager wm; static View floating;
  static boolean enabled=false, minimized=false; static long deadline=0; static int remaining=0; static Object listener, listenerPlayer; static BroadcastReceiver wake;
  static final int BG=0xff182435, FG=0xfff4f7fb;
  static Object call(Object o,String n,Class<?>[] types,Object... args) throws Exception {
    Method m=o instanceof Class ? ((Class<?>)o).getMethod(n,types):o.getClass().getMethod(n,types);
    return m.invoke(o instanceof Class?null:o,args);
  }
  static Object get(Object o,String n) throws Exception {return o.getClass().getField(n).get(o);}
  static Object c() throws Exception {return call(call(Class.forName("T3.e"),"C",new Class[0]),"c",new Class[0]);}
  static Object q() throws Exception {return get(c(),"q");}
  static Object no(Object o,String n)throws Exception{return call(o,n,new Class[0]);}
  static long num(Object o,String n)throws Exception{return ((Number)no(o,n)).longValue();}
  static boolean playing()throws Exception{return (Boolean)no(q(),"O");}
  static void action(String n){try{no(c(),n);}catch(Exception e){android.util.Log.w("TzlilPatch",n,e);}}
  static void seek(String n,long v){try{call(c(),n,new Class[]{long.class},v);}catch(Exception e){android.util.Log.w("TzlilPatch",n,e);}}
  static String title(Object item)throws Exception{
    if(item==null)return "אין פריט פעיל";
    Object id=get(item,"a");
    try{Object map=no(get(c(),"d"),"m"); Object track=((Map)map).get(Long.valueOf(id.toString()));if(track!=null)return String.valueOf(get(track,"b"));}catch(Exception ignored){}
    try{Object t=get(get(item,"d"),"a");if(t!=null)return t.toString();}catch(Exception ignored){}
    return "פריט "+id;
  }
  static String time(long ms){long s=Math.max(0,ms)/1000;return String.format(Locale.US,"%02d:%02d",s/60,s%60);}
  static int dp(Context a,int v){return (int)(v*a.getResources().getDisplayMetrics().density+.5f);}
  static TextView label(Context a,String t){TextView v=new TextView(a);v.setText(t);v.setTextColor(FG);v.setGravity(Gravity.CENTER);v.setTextSize(13);return v;}
  static LinearLayout row(Context a){LinearLayout l=new LinearLayout(a);l.setOrientation(0);l.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);return l;}
  static LinearLayout col(Context a){LinearLayout l=new LinearLayout(a);l.setOrientation(1);l.setPadding(dp(a,6),dp(a,4),dp(a,6),dp(a,4));GradientDrawable d=new GradientDrawable();d.setColor(BG);d.setCornerRadius(dp(a,12));l.setBackground(d);return l;}
  static final int MINT=0xff84ead1, INK=0xff10202d, TILE=0xff273b4c;
  static GradientDrawable surface(Context a,int color,int radius){
    GradientDrawable shape=new GradientDrawable();
    shape.setColor(color);shape.setCornerRadius(dp(a,radius));return shape;
  }
  static void style(Button b,boolean active){
    Context a=b.getContext();
    b.setTextColor(active?INK:FG);
    b.setBackground(new android.graphics.drawable.RippleDrawable(
        android.content.res.ColorStateList.valueOf(0x44ffffff),
        surface(a,active?MINT:TILE,16),null));
  }
  static Button button(Context a,LinearLayout r,String t,Runnable f){
    Button b=new Button(a);
    b.setText(t);b.setTextDirection(View.TEXT_DIRECTION_LTR);b.setTextSize(13);
    b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);
    b.setPadding(0,0,0,0);b.setAllCaps(false);b.setStateListAnimator(null);
    b.setBackgroundTintList(null);style(b,false);b.setOnClickListener(v->f.run());
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(a,42),1);
    int gap=dp(a,2);lp.setMargins(gap,gap,gap,gap);r.addView(b,lp);return b;
  }
  static void transport(Context a,LinearLayout p){
    LinearLayout r=row(a);p.addView(r);
    button(a,r,"|◀",()->action("m0")).setContentDescription("שיר קודם");
    button(a,r,"−10",()->seek("D0",-10000)).setContentDescription("חזרה עשר שניות");
    Button play=button(a,r,"▶",()->action("W0"));
    button(a,r,"+10",()->seek("D0",10000)).setContentDescription("קדימה עשר שניות");
    button(a,r,"▶|",()->action("U")).setContentDescription("שיר הבא");
    style(play,true);play.setTextSize(18);
    play.post(new Runnable(){public void run(){
      if(!play.isAttachedToWindow())return;
      try{
        boolean on=playing();play.setText(on?"Ⅱ":"▶");play.setContentDescription(on?"השהיה":"הפעלה");
      }catch(Exception ignored){}
      play.postDelayed(this,650);
    }});
  }
  static String status(){
    if(deadline>0)return "נותר "+time(deadline-SystemClock.elapsedRealtime()+999);
    return remaining==0?"":remaining==1?"עצירה בסוף השיר":"נותרו "+remaining+" שירים";
  }
  public static void install(Activity a){
    try{
      lock=new java.lang.ref.WeakReference<>(a);
      if(Build.VERSION.SDK_INT>=27)a.setShowWhenLocked(true);
      FrameLayout root=new FrameLayout(a);
      ScrollView scroll=new ScrollView(a);scroll.setFillViewport(true);
      scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
          new int[]{0xff1c3946,0xff0c1624}));
      root.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
      LinearLayout card=col(a);card.setBackground(null);card.setGravity(Gravity.CENTER);
      card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
      int pad=dp(a,10);card.setPadding(pad,pad,pad,pad);
      scroll.addView(card,new FrameLayout.LayoutParams(-1,-2));
      scroll.setOnApplyWindowInsetsListener((v,insets)->{
        v.setPadding(0,insets.getSystemWindowInsetTop(),0,insets.getSystemWindowInsetBottom());
        return insets;
      });
      LinearLayout top=row(a);card.addView(top);
      TextClock clock=new TextClock(a);clock.setTextColor(MINT);clock.setTextSize(23);
      clock.setGravity(Gravity.CENTER);top.addView(clock,new LinearLayout.LayoutParams(0,dp(a,46),1.6f));
      Button restore=new Button(a);restore.setText("פקדים");style(restore,true);
      FrameLayout.LayoutParams pill=new FrameLayout.LayoutParams(dp(a,88),dp(a,42),Gravity.TOP|Gravity.END);
      pill.topMargin=dp(a,32);pill.rightMargin=pad;root.addView(restore,pill);restore.setVisibility(View.GONE);
      button(a,top,"נגן מקורי",()->{scroll.setVisibility(View.GONE);restore.setVisibility(View.VISIBLE);});
      restore.setOnClickListener(v->{scroll.setVisibility(View.VISIBLE);v.setVisibility(View.GONE);});
      TextView name=label(a,"מתנגן כעת");name.setTextSize(20);name.setTypeface(null,1);
      name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
      name.setPadding(0,pad,0,0);card.addView(name);
      TextView artist=label(a,"");artist.setTextColor(0xffbdd4dd);artist.setSingleLine();card.addView(artist);
      SeekBar bar=new SeekBar(a);bar.setMax(1000);bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
      bar.setThumbTintList(android.content.res.ColorStateList.valueOf(MINT));
      bar.setProgressTintList(android.content.res.ColorStateList.valueOf(MINT));
      card.addView(bar,-1,dp(a,40));
      TextView times=label(a,"00:00");times.setTextDirection(View.TEXT_DIRECTION_LTR);
      times.setPadding(0,0,0,pad);card.addView(times);
      transport(a,card);
      LinearLayout options=row(a);card.addView(options);
      button(a,options,"נגן צף",()->toggle(a));
      Button timerKey=button(a,options,"טיימר",()->timer(a));
      button(a,options,"תור",()->queue(a));
      TextView state=label(a,"");state.setTextColor(MINT);state.setPadding(0,pad,0,pad);
      state.setOnClickListener(v->timer(a));card.addView(state);
      TextView help=label(a,"פתיחה אוטומטית • נדרשת הרשאת הצגה מעל אפליקציות");
      help.setTextColor(0xffffdca1);help.setPadding(pad,pad,pad,pad);
      help.setOnClickListener(v->{
        if(!Settings.canDrawOverlays(a))toggle(a);
      });card.addView(help);
      final boolean[] dragging={false};
      bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
        public void onStartTrackingTouch(SeekBar b){dragging[0]=true;}
        public void onProgressChanged(SeekBar b,int n,boolean user){}
        public void onStopTrackingTouch(SeekBar b){try{long duration=num(c(),"A");if(duration>0)seek("E0",duration*b.getProgress()/1000);}catch(Exception ignored){}dragging[0]=false;}
      });
      a.addContentView(root,new FrameLayout.LayoutParams(-1,-1));
      root.post(new Runnable(){public void run(){
        if(a.isFinishing()||a.isDestroyed()||!root.isAttachedToWindow())return;
        if(scroll.isShown()){
          help.setVisibility(Build.VERSION.SDK_INT>=29&&!Settings.canDrawOverlays(a)?View.VISIBLE:View.GONE);
          String text=status();state.setText(text);state.setVisibility(text.isEmpty()?View.GONE:View.VISIBLE);
          timerKey.setTextColor(text.isEmpty()?FG:MINT);
          try{
            Object item=no(q(),"J0");name.setText(title(item));
            Object by=item==null?null:get(get(item,"d"),"b");
            artist.setText(by==null?"":by.toString());
            long pos=num(c(),"k0"),dur=num(c(),"A");bar.setEnabled(dur>0);
            if(!dragging[0])bar.setProgress(dur>0?(int)Math.min(1000,1000*pos/dur):0);
            else if(dur>0)pos=dur*bar.getProgress()/1000;
            times.setText(time(pos)+"   /   "+time(dur)+"      −"+time(dur-pos));
          }catch(Exception ignored){}
        }
        root.postDelayed(this,400);
      }});
    }catch(Exception e){android.util.Log.w("TzlilPatch","install",e);}
  }
  static void queue(Activity a){
    ArrayList<String> rows=new ArrayList<>();
    ArrayList<Object> tracks=new ArrayList<>();
    ArrayAdapter<String> adapter=new ArrayAdapter<String>(a,android.R.layout.simple_list_item_single_choice,rows){
      public View getView(int position,View recycled,ViewGroup parent){
        CheckedTextView item=(CheckedTextView)super.getView(position,recycled,parent);
        item.setTextColor(FG);item.setTextSize(15);item.setSingleLine();
        item.setEllipsize(android.text.TextUtils.TruncateAt.END);
        item.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        item.setCheckMarkTintList(android.content.res.ColorStateList.valueOf(MINT));
        return item;
      }
    };
    AlertDialog dialog=new AlertDialog.Builder(a,android.R.style.Theme_Material_Dialog_Alert).setTitle("תור השמעה")
      .setSingleChoiceItems(adapter,-1,(d,i)->{
        try{
          Object current=call(q(),"U0",new Class[]{int.class},i);
          if(!current.equals(tracks.get(i)))throw new IllegalStateException();
          call(c(),"v0",new Class[]{int.class},i);
          d.dismiss();
        }catch(Exception e){Toast.makeText(a,"התור השתנה, נסו שוב",0).show();}
      }).setNegativeButton("סגור",null).show();
    dialog.getWindow().setBackgroundDrawable(surface(a,BG,20));
    dialog.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setTextColor(MINT);
    dialog.getListView().setDividerHeight(0);
    Runnable update=new Runnable(){
      boolean first=true;
      Object timeline;
      public void run(){
        if(!dialog.isShowing()||a.isDestroyed())return;
        try{
          Object player=q(), next=no(player,"o0");
          int cur=(int)num(player,"Y");
          if(next!=timeline){
            int size=(int)num(player,"Q0");
            rows.clear();tracks.clear();
            for(int i=0;i<size;i++){
              Object item=call(player,"U0",new Class[]{int.class},i);
              rows.add(title(item));tracks.add(item);
            }
            timeline=next;adapter.notifyDataSetChanged();
          }
          ListView list=dialog.getListView();
          list.setItemChecked(cur,true);
          if(first){list.setSelection(cur);first=false;}
          H.postDelayed(this,700);
        }catch(Exception e){dialog.dismiss();Toast.makeText(a,"התור אינו זמין",0).show();}
      }
    };
    update.run();
  }
  static void setTimer(long seconds){removeListener();deadline=SystemClock.elapsedRealtime()+seconds*1000L;H.removeCallbacks(tick);H.post(tick);}
  static final Runnable tick=new Runnable(){public void run(){if(deadline==0)return;if(SystemClock.elapsedRealtime()>=deadline){deadline=0;try{no(q(),"f");}catch(Exception ignored){}return;}H.postDelayed(this,Math.min(1000,Math.max(1,deadline-SystemClock.elapsedRealtime())));}};
  static LinearLayout line(Activity a,LinearLayout parent){
    LinearLayout r=row(a);parent.addView(r);return r;
  }
  static EditText number(Activity a,LinearLayout parent,String title,int value,int length){
    LinearLayout box=col(a);box.setBackground(null);
    parent.addView(box,new LinearLayout.LayoutParams(0,-2,1));
    box.addView(label(a,title));
    EditText e=new EditText(a);e.setTextColor(FG);e.setGravity(Gravity.CENTER);
    e.setBackground(surface(a,INK,12));e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
    e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(length)});
    e.setText(String.format(Locale.US,length==2?"%02d":"%d",value));e.setSelectAllOnFocus(true);
    e.setContentDescription(title);box.addView(e,-1,dp(a,44));return e;
  }
  static void timer(Activity a){
    Dialog dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
    Window win=dialog.getWindow();win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    ScrollView scroll=new ScrollView(a);scroll.setFillViewport(true);
    LinearLayout body=col(a);body.setGravity(Gravity.CENTER);body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    scroll.addView(body);dialog.setContentView(scroll);
    TextView heading=label(a,"טיימר שינה");heading.setTextSize(20);heading.setTypeface(null,1);
    body.addView(heading);
    TextView info=label(a,"");info.setTextColor(MINT);body.addView(info);
    LinearLayout modes=line(a,body);
    LinearLayout byTime=col(a),byCount=col(a);body.addView(byTime);body.addView(byCount);
    LinearLayout presets=line(a,byTime);
    for(int min:new int[]{15,30,60})button(a,presets,min+" דק׳",()->{setTimer(min*60L);dialog.dismiss();});
    long left=deadline>0?Math.max(1,(deadline-SystemClock.elapsedRealtime()+999)/1000):1800;
    LinearLayout fields=line(a,byTime);
    EditText h=number(a,fields,"שעות",(int)(left/3600),3);
    EditText m=number(a,fields,"דקות",(int)(left/60%60),2);
    EditText s=number(a,fields,"שניות",(int)(left%60),2);
    EditText count=number(a,line(a,byCount),"מספר שירים",Math.max(1,remaining),5);
    byCount.addView(label(a,"השיר הנוכחי נכלל בספירה. דילוגים לא נספרים."));
    TextView error=label(a,"");error.setTextColor(0xffffb3ab);body.addView(error);
    Button songs=button(a,modes,"לפי שירים",()->{}),time=button(a,modes,"לפי זמן",()->{});
    View.OnClickListener choose=v->{
      boolean timed=v==time;
      style(time,timed);style(songs,!timed);
      byCount.setVisibility(timed?View.GONE:View.VISIBLE);
      byTime.setVisibility(timed?View.VISIBLE:View.GONE);
      error.setVisibility(View.GONE);
    };
    songs.setOnClickListener(choose);time.setOnClickListener(choose);choose.onClick(remaining>0?songs:time);
    LinearLayout actions=line(a,body);
    button(a,actions,"סגירה",dialog::dismiss);
    Button apply=button(a,actions,"הפעלה",()->{
      boolean timed=byTime.getVisibility()==View.VISIBLE;
      try{
        if(timed)setTimer(TimerRules.seconds(h.getText()+":"+m.getText()+":"+s.getText()));
        else{
          int n=Integer.parseInt(count.getText().toString());
          if(n<1||n>10000)throw new NumberFormatException();
          registerListener();arm(n==1);deadline=0;H.removeCallbacks(tick);remaining=n;
        }
        dialog.dismiss();
      }catch(Exception ex){
        error.setVisibility(View.VISIBLE);
        error.setText(timed?"יש להזין זמן חיובי, עד 59 דקות ושניות":
            ex instanceof NumberFormatException?"יש להזין בין 1 ל־10,000 שירים":"לא ניתן לחבר את הטיימר לנגן");
      }
    });
    style(apply,true);
    LinearLayout cancel=line(a,body);
    button(a,cancel,"ביטול הטיימר הפעיל",()->{
      removeListener();deadline=0;H.removeCallbacks(tick);dialog.dismiss();
    }).setTextColor(0xffffb3ab);
    dialog.show();
    info.post(new Runnable(){public void run(){
      if(!dialog.isShowing())return;
      String text=status();info.setText(text.isEmpty()?"בחירת מועד לעצירת המוזיקה":text);
      cancel.setVisibility(text.isEmpty()?View.GONE:View.VISIBLE);
      info.postDelayed(this,500);
    }});
  }
  static void toggle(Activity a){if(Build.VERSION.SDK_INT<26)return;if(!Settings.canDrawOverlays(a)){KeyguardManager key=(KeyguardManager)a.getSystemService(Context.KEYGUARD_SERVICE);if(key!=null&&key.isDeviceLocked()){Toast.makeText(a,"יש לפתוח את הנעילה כדי לאשר הצגה מעל אפליקציות",0).show();return;}try{a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+a.getPackageName())));}catch(Exception ignored){}return;}enabled=!enabled;if(enabled)show();else hide();}
  public static void attach(Service s){service=s;if(enabled)show();registerWake(s);}
  public static void detach(Service s){if(service==s){hide();if(wake!=null)try{s.unregisterReceiver(wake);}catch(Exception ignored){}wake=null;pendingLock=null;H.removeCallbacks(openOnWake);removeListener();service=null;deadline=0;H.removeCallbacks(tick);}}
  static void hide(){if(floating!=null&&wm!=null)try{wm.removeView(floating);}catch(Exception ignored){}floating=null;}
  static void show(){if(service==null||floating!=null||Build.VERSION.SDK_INT<26||!Settings.canDrawOverlays(service))return;
    try{Context a=service;wm=(WindowManager)a.getSystemService(Context.WINDOW_SERVICE);LinearLayout p=col(a);LinearLayout head=row(a);p.addView(head);TextView drag=label(a,"↕ נגן");head.addView(drag,new LinearLayout.LayoutParams(0,dp(a,38),2));
      LinearLayout body=new LinearLayout(a);body.setOrientation(1);transport(a,body);p.addView(body);body.setVisibility(minimized?View.GONE:View.VISIBLE);
      button(a,head,"−",()->{minimized=!minimized;body.setVisibility(minimized?View.GONE:View.VISIBLE);});button(a,head,"×",()->{enabled=false;hide();});
      WindowManager.LayoutParams w=new WindowManager.LayoutParams(dp(a,230),-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);w.gravity=Gravity.TOP|Gravity.LEFT;w.x=0;w.y=dp(a,80);
      drag.setOnTouchListener(new View.OnTouchListener(){float x,y;int ox,oy;public boolean onTouch(View v,android.view.MotionEvent e){if(e.getAction()==0){x=e.getRawX();y=e.getRawY();ox=w.x;oy=w.y;return true;}if(e.getAction()==2){android.util.DisplayMetrics dm=a.getResources().getDisplayMetrics();w.x=Math.max(0,Math.min(dm.widthPixels-p.getWidth(),ox+(int)(e.getRawX()-x)));w.y=Math.max(0,Math.min(dm.heightPixels-p.getHeight(),oy+(int)(e.getRawY()-y)));try{wm.updateViewLayout(p,w);}catch(Exception ignored){}return true;}return true;}});
      wm.addView(p,w);floating=p;
    }catch(Exception e){android.util.Log.w("TzlilPatch","overlay",e);}
  }

  // 22.45 j2.F.handleMessage case 23 dispatches U(boolean) on the playback thread.
  static boolean armed;
  static void arm(boolean enable)throws Exception{
    if(enable==armed)return;
    Handler engine=(Handler)get(get(get(listenerPlayer,"l"),"t"),"a");
    if(!engine.sendMessage(engine.obtainMessage(23,enable?1:0,0)))throw new IllegalStateException();
    armed=enable;
  }
  static void removeListener(){
    if(listenerPlayer!=null){
      try{arm(false);}catch(Exception e){android.util.Log.w("TzlilPatch","disarm",e);}
      try{call(listenerPlayer,"M0",new Class[]{Class.forName("c2.W")},listener);}
      catch(Exception e){android.util.Log.w("TzlilPatch","unsubscribe",e);}
    }
    armed=false;listener=null;listenerPlayer=null;remaining=0;
  }
  // Called at the native pause boundary, before any following item can play.
  public static void pausedAtEnd(Object engine){
    H.post(()->{
      try{
        if(armed&&remaining==1&&get(listenerPlayer,"l")==engine)removeListener();
      }catch(Exception e){android.util.Log.w("TzlilPatch","boundary",e);}
    });
  }
  static void registerListener()throws Exception{
    Object player=q();
    if(listenerPlayer==player&&listener!=null)return;
    removeListener();
    Class<?> iface=Class.forName("c2.W");
    iface.getMethod("z",int.class,Class.forName("c2.H"));
    listener=Proxy.newProxyInstance(iface.getClassLoader(),new Class[]{iface},(proxy,m,args)->{
      if(m.getName().equals("hashCode"))return System.identityHashCode(proxy);
      if(m.getName().equals("equals"))return proxy==args[0];
      if(m.getName().equals("toString"))return "Tzlil count timer";
      if(proxy!=listener||remaining==0)return null;
      try{
        if(m.getName().equals("z")){
          int reason=(Integer)args[0];
          // REPEAT and AUTO only. SEEK and PLAYLIST_CHANGED never consume a track.
          remaining=TimerRules.transition(remaining,reason);
          if(remaining==1)arm(true);
        }
        if(num(player,"c")==4)H.post(()->{if(listener==proxy)removeListener();});
      }catch(Exception e){android.util.Log.w("TzlilPatch","timer",e);H.post(()->{if(listener==proxy)removeListener();});}
      return null;
    });
    call(player,"h0",new Class[]{iface},listener);
    listenerPlayer=player;
  }
  static Intent pendingLock;
  static java.lang.ref.WeakReference<Activity> lock=new java.lang.ref.WeakReference<>(null);
  static boolean visible(){
    Activity a=lock.get();
    return a!=null&&!a.isFinishing()&&!a.isDestroyed()&&a.getWindow().getDecorView().isShown();
  }
  public static void prepareLock(Service s,Intent intent){
    H.removeCallbacks(openOnWake);
    pendingLock=new Intent(intent);
    if(!Settings.canDrawOverlays(s)||visible())return;
    try{
      // Use the app's own non-exported activity. Never wake or dismiss keyguard.
      s.startActivity(new Intent(intent));
    }catch(RuntimeException e){android.util.Log.w("TzlilPatch","screen off",e);}
  }
  static final Runnable openOnWake=()->{
    Service s=service;
    if(s==null||pendingLock==null||visible())return;
    try{
      KeyguardManager key=s.getSystemService(KeyguardManager.class);
      PowerManager power=s.getSystemService(PowerManager.class);
      if(key!=null&&key.isKeyguardLocked()&&power!=null&&power.isInteractive()
          &&Settings.canDrawOverlays(s)&&playing()){
        s.startActivity(new Intent(pendingLock));
        pendingLock=null;
      }
    }catch(Exception e){android.util.Log.w("TzlilPatch","wake",e);}
  };
  static void registerWake(Service s){
    if(wake!=null||Build.VERSION.SDK_INT<29)return;
    wake=new BroadcastReceiver(){public void onReceive(Context context,Intent intent){
      H.removeCallbacks(openOnWake);
      if(Intent.ACTION_SCREEN_ON.equals(intent.getAction())){
        H.postDelayed(openOnWake,180);
        H.postDelayed(openOnWake,650);
      }else pendingLock=null;
    }};
    IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_ON);
    filter.addAction(Intent.ACTION_USER_PRESENT);
    try{
      if(Build.VERSION.SDK_INT>=33)s.registerReceiver(wake,filter,Context.RECEIVER_NOT_EXPORTED);
      else s.registerReceiver(wake,filter);
    }catch(Exception ex){wake=null;}
  }
}
