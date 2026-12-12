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
  static Button button(Context a,LinearLayout r,String t,Runnable f){Button b=new Button(a);b.setText(t);b.setTextDirection(View.TEXT_DIRECTION_LTR);b.setTextSize(12);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(0,0,0,0);b.setAllCaps(false);b.setOnClickListener(v->f.run());r.addView(b,new LinearLayout.LayoutParams(0,dp(a,38),1));return b;}
  static void transport(Context a,LinearLayout p){LinearLayout r=row(a);p.addView(r);button(a,r,"|◀",()->action("m0"));button(a,r,"−10",()->seek("D0",-10000));button(a,r,"▶/Ⅱ",()->action("W0"));button(a,r,"+10",()->seek("D0",10000));button(a,r,"▶|",()->action("U"));}
  public static void install(Activity a){
    try{
      LinearLayout outer=col(a);LinearLayout header=row(a);outer.addView(header);
      TextView name=label(a,"בקרת השמעה");name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);header.addView(name,new LinearLayout.LayoutParams(0,dp(a,34),3));
      LinearLayout body=new LinearLayout(a);body.setOrientation(1);
      button(a,header,"− / +",()->body.setVisibility(body.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));
      outer.addView(body);SeekBar bar=new SeekBar(a);bar.setMax(1000);bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);body.addView(bar);
      TextView times=label(a,"00:00");times.setTextDirection(View.TEXT_DIRECTION_LTR);body.addView(times);transport(a,body);
      LinearLayout options=row(a);body.addView(options);button(a,options,"תור",()->queue(a));button(a,options,"טיימר",()->timer(a));button(a,options,"צף",()->toggle(a));
      final boolean[] dragging={false};
      bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
        public void onStartTrackingTouch(SeekBar b){dragging[0]=true;}
        public void onProgressChanged(SeekBar b,int n,boolean user){}
        public void onStopTrackingTouch(SeekBar b){try{long duration=num(c(),"A");if(duration>0)seek("E0",duration*b.getProgress()/1000);}catch(Exception ignored){}dragging[0]=false;}
      });
      FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);a.addContentView(outer,lp);
      Runnable refresh=new Runnable(){public void run(){if(a.isFinishing()||a.isDestroyed()||!outer.isAttachedToWindow())return;
        try{Object player=q();name.setText(title(no(player,"J0")));long pos=num(c(),"k0"),dur=num(c(),"A");bar.setEnabled(dur>0);if(!dragging[0])bar.setProgress(dur>0?(int)Math.min(1000,1000*pos/dur):0);
        times.setText(time(pos)+" / "+time(dur)+"   −"+time(dur-pos)+(deadline>0?"  |  טיימר "+time(deadline-SystemClock.elapsedRealtime()):remaining>0?"  |  נותרו "+remaining:""));}catch(Exception ignored){}
        H.postDelayed(this,500);}};
      outer.post(refresh);
    }catch(Exception e){android.util.Log.w("TzlilPatch","install",e);}
  }
  static void queue(Activity a){
    ArrayList<String> rows=new ArrayList<>();
    ArrayList<Object> tracks=new ArrayList<>();
    ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_list_item_single_choice,rows);
    AlertDialog dialog=new AlertDialog.Builder(a).setTitle("תור השמעה")
      .setSingleChoiceItems(adapter,-1,(d,i)->{
        try{
          Object current=call(q(),"U0",new Class[]{int.class},i);
          if(!current.equals(tracks.get(i)))throw new IllegalStateException();
          call(c(),"v0",new Class[]{int.class},i);
          d.dismiss();
        }catch(Exception e){Toast.makeText(a,"התור השתנה, נסו שוב",0).show();}
      }).setNegativeButton("סגור",null).show();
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
  static void timer(Activity a){String[] choices={"15 דקות","30 דקות","60 דקות","זמן מותאם (שעות:דקות:שניות)","עצירה לאחר מספר פריטים","ביטול טיימר"};
    new AlertDialog.Builder(a).setTitle("טיימר שינה").setItems(choices,(d,i)->{if(i<3)setTimer(new long[]{900,1800,3600}[i]);else if(i==5){removeListener();deadline=0;H.removeCallbacks(tick);}else if(i==4){countDialog(a);}else{EditText e=new EditText(a);e.setSingleLine(true);e.setHint("00:30:00");e.setInputType(android.text.InputType.TYPE_CLASS_DATETIME|android.text.InputType.TYPE_DATETIME_VARIATION_TIME);
      new AlertDialog.Builder(a).setTitle("זמן מותאם").setView(e).setPositiveButton("הפעל",(x,y)->{try{setTimer(TimerRules.seconds(e.getText().toString()));}catch(Exception ex){Toast.makeText(a,"זמן לא תקין",0).show();}}).setNegativeButton("ביטול",null).show();}}).show();}
  static void toggle(Activity a){if(Build.VERSION.SDK_INT<26)return;if(!Settings.canDrawOverlays(a)){KeyguardManager key=(KeyguardManager)a.getSystemService(Context.KEYGUARD_SERVICE);if(key!=null&&key.isDeviceLocked()){Toast.makeText(a,"יש לפתוח את הנעילה כדי לאשר הצגה מעל אפליקציות",0).show();return;}try{a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+a.getPackageName())));}catch(Exception ignored){}return;}enabled=!enabled;if(enabled)show();else hide();}
  public static void attach(Service s){service=s;if(enabled)show();registerWake(s);}
  public static void detach(Service s){if(service==s){hide();if(wake!=null)try{s.unregisterReceiver(wake);}catch(Exception ignored){}wake=null;removeListener();service=null;deadline=0;H.removeCallbacks(tick);}}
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

  static void countDialog(Activity a){
    EditText e=new EditText(a);e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);e.setHint("מספר פריטים");if(remaining>0)e.setText(String.valueOf(remaining));
    new AlertDialog.Builder(a).setTitle("עצירה לאחר מספר פריטים").setView(e).setPositiveButton("הפעל",(d,w)->{
      try{int n=Integer.parseInt(e.getText().toString());if(n<1||n>10000)throw new Exception();registerListener();arm(n==1);deadline=0;H.removeCallbacks(tick);remaining=n;}catch(Exception ex){Toast.makeText(a,"לא ניתן להפעיל את הטיימר",0).show();}
    }).setNegativeButton("ביטול",null).show();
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
  static void registerWake(Service s){
    if(wake!=null)return;
    wake=new BroadcastReceiver(){public void onReceive(Context context,Intent intent){
      try{if(!Intent.ACTION_SCREEN_ON.equals(intent.getAction())||!playing())return;
        KeyguardManager k=(KeyguardManager)s.getSystemService(Context.KEYGUARD_SERVICE);
        if(k==null||!k.isKeyguardLocked())return;
        if(!Settings.canDrawOverlays(s))return;
        Intent i=new Intent(s,Class.forName("com.tzlil.player.ui.LockScreenActivity"));i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);s.startActivity(i);
      }catch(Exception ex){android.util.Log.w("TzlilPatch","wake",ex);}
    }};
    try{if(Build.VERSION.SDK_INT>=33)s.registerReceiver(wake,new IntentFilter(Intent.ACTION_SCREEN_ON),Context.RECEIVER_NOT_EXPORTED);else s.registerReceiver(wake,new IntentFilter(Intent.ACTION_SCREEN_ON));}catch(Exception ex){wake=null;}
  }
}
