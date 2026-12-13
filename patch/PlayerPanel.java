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
  static Object c() throws Exception {return call(call(Class.forName("h1.m"),"D",new Class[0]),"c",new Class[0]);}
  static Object q() throws Exception {return get(c(),"q");}
  static Object no(Object o,String n)throws Exception{return call(o,n,new Class[0]);}
  static long num(Object o,String n)throws Exception{return ((Number)no(o,n)).longValue();}
  static boolean playing()throws Exception{return (Boolean)no(q(),"E");}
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
  static Button button(Context a,LinearLayout r,String t,Runnable f){Button b=new Button(a);b.setText(t);b.setTextSize(12);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(0,0,0,0);b.setAllCaps(false);b.setOnClickListener(v->f.run());r.addView(b,new LinearLayout.LayoutParams(0,dp(a,38),1));return b;}
  static void transport(Context a,LinearLayout p){LinearLayout r=row(a);p.addView(r);button(a,r,"|◀",()->action("k0"));button(a,r,"−10",()->seek("z0",-10000));button(a,r,"▶/Ⅱ",()->action("Q0"));button(a,r,"+10",()->seek("z0",10000));button(a,r,"▶|",()->action("S"));}
  public static void install(Activity a){
    try{
      LinearLayout outer=col(a);LinearLayout header=row(a);outer.addView(header);
      TextView name=label(a,"בקרת השמעה");name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);header.addView(name,new LinearLayout.LayoutParams(0,dp(a,34),3));
      LinearLayout body=new LinearLayout(a);body.setOrientation(1);
      button(a,header,"− / +",()->body.setVisibility(body.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));
      outer.addView(body);SeekBar bar=new SeekBar(a);bar.setMax(1000);bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);body.addView(bar);
      TextView times=label(a,"00:00");body.addView(times);transport(a,body);
      LinearLayout options=row(a);body.addView(options);button(a,options,"תור",()->queue(a));button(a,options,"טיימר",()->timer(a));button(a,options,"צף",()->toggle(a));
      final boolean[] dragging={false};
      bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
        public void onStartTrackingTouch(SeekBar b){dragging[0]=true;}
        public void onProgressChanged(SeekBar b,int n,boolean user){}
        public void onStopTrackingTouch(SeekBar b){try{seek("A0",num(c(),"y")*b.getProgress()/1000);}catch(Exception ignored){}dragging[0]=false;}
      });
      FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);a.addContentView(outer,lp);
      Runnable refresh=new Runnable(){public void run(){if(a.isFinishing()||a.isDestroyed()||!outer.isAttachedToWindow())return;
        try{Object player=q();name.setText(title(no(player,"I0")));long pos=num(c(),"i0"),dur=num(c(),"y");if(!dragging[0])bar.setProgress(dur>0?(int)Math.min(1000,1000*pos/dur):0);
        times.setText(time(pos)+" / "+time(dur)+"   −"+time(dur-pos)+(deadline>0?"  |  טיימר "+time(deadline-SystemClock.elapsedRealtime()):remaining>0?"  |  נותרו "+remaining:""));}catch(Exception ignored){}
        H.postDelayed(this,500);}};
      outer.post(refresh);
    }catch(Exception e){android.util.Log.w("TzlilPatch","install",e);}
  }
  static void queue(Activity a){
    try{
      final java.util.ArrayList<String> items=new java.util.ArrayList<>();
      final android.widget.ArrayAdapter<String> adapter=new android.widget.ArrayAdapter<>(a,android.R.layout.simple_list_item_single_choice,items);
      final int[] selected={-1};
      final AlertDialog dialog=new AlertDialog.Builder(a).setTitle("תור השמעה").setSingleChoiceItems(adapter,-1,(d,i)->{
        try{
          Object p=q();int n=(int)num(p,"Q0"),cur=(int)num(p,"U0");
          if(i<0||i>=n||i>=items.size()||!items.get(i).equals((i==cur?"▶ ":"")+title(call(p,"T0",new Class[]{int.class},i))))throw new IllegalStateException();
          call(c(),"s0",new Class[]{int.class},i);d.dismiss();
        }catch(Exception e){Toast.makeText(a,"התור השתנה, נסה שוב",0).show();}
      }).setNegativeButton("סגור",null).create();
      final Runnable refresh=new Runnable(){public void run(){
        if(!dialog.isShowing())return;
        try{
          Object p=q();int n=(int)num(p,"Q0"),cur=(int)num(p,"U0");
          java.util.ArrayList<String> next=new java.util.ArrayList<>();
          for(int i=0;i<n;i++)next.add((i==cur?"▶ ":"")+title(call(p,"T0",new Class[]{int.class},i)));
          if(!items.equals(next)){items.clear();items.addAll(next);adapter.notifyDataSetChanged();}
          if(selected[0]!=cur||dialog.getListView().getCheckedItemPosition()!=cur){
            dialog.getListView().clearChoices();if(cur>=0&&cur<n)dialog.getListView().setItemChecked(cur,true);selected[0]=cur;
          }
        }catch(Exception e){items.clear();adapter.notifyDataSetChanged();selected[0]=-1;}
        H.postDelayed(this,750);
      }};
      dialog.setOnDismissListener(d->H.removeCallbacks(refresh));dialog.show();H.post(refresh);
    }catch(Exception e){Toast.makeText(a,"התור אינו זמין",0).show();}
  }
  static void setTimer(long seconds){remaining=0;deadline=SystemClock.elapsedRealtime()+seconds*1000L;H.removeCallbacks(tick);H.post(tick);}
  static final Runnable tick=new Runnable(){public void run(){if(deadline==0)return;if(SystemClock.elapsedRealtime()>=deadline){deadline=0;try{if(playing())action("Q0");}catch(Exception ignored){}return;}H.postDelayed(this,Math.min(1000,Math.max(1,deadline-SystemClock.elapsedRealtime())));}};
  static void timer(Activity a){String[] choices={"15 דקות","30 דקות","60 דקות","זמן מותאם (שעות:דקות:שניות)","עצירה לאחר מספר פריטים","ביטול טיימר"};
    new AlertDialog.Builder(a).setTitle("טיימר שינה").setItems(choices,(d,i)->{if(i<3)setTimer(new long[]{900,1800,3600}[i]);else if(i==5){remaining=0;deadline=0;H.removeCallbacks(tick);}else if(i==4){countDialog(a);}else{EditText e=new EditText(a);e.setSingleLine(true);e.setHint("00:30:00");e.setInputType(android.text.InputType.TYPE_CLASS_DATETIME|android.text.InputType.TYPE_DATETIME_VARIATION_TIME);
      new AlertDialog.Builder(a).setTitle("זמן מותאם").setView(e).setPositiveButton("הפעל",(x,y)->{try{String[] v=e.getText().toString().split(":");if(v.length!=3)throw new Exception();long h=Long.parseLong(v[0]),m=Long.parseLong(v[1]),s=Long.parseLong(v[2]);if(h<0||h>999||m<0||m>59||s<0||s>59||h+m+s==0)throw new Exception();setTimer(h*3600+m*60+s);}catch(Exception ex){Toast.makeText(a,"זמן לא תקין",0).show();}}).setNegativeButton("ביטול",null).show();}}).show();}
  static void toggle(Activity a){if(Build.VERSION.SDK_INT<26)return;if(!Settings.canDrawOverlays(a)){try{a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+a.getPackageName())));}catch(Exception ignored){}return;}enabled=!enabled;if(enabled)show();else hide();}
  public static void attach(Service s){service=s;if(enabled)show();registerWake(s);}
  public static void detach(Service s){if(service==s){hide();if(wake!=null)try{s.unregisterReceiver(wake);}catch(Exception ignored){}wake=null;removeListener();service=null;remaining=0;deadline=0;H.removeCallbacks(tick);}}
  static void hide(){if(floating!=null&&wm!=null)try{wm.removeView(floating);}catch(Exception ignored){}floating=null;}
  static void show(){if(service==null||floating!=null||Build.VERSION.SDK_INT<26||!Settings.canDrawOverlays(service))return;
    try{Context a=service;wm=(WindowManager)a.getSystemService(Context.WINDOW_SERVICE);LinearLayout p=col(a);LinearLayout head=row(a);p.addView(head);TextView drag=label(a,"↕ נגן");head.addView(drag,new LinearLayout.LayoutParams(0,dp(a,38),2));
      LinearLayout body=new LinearLayout(a);body.setOrientation(1);transport(a,body);p.addView(body);body.setVisibility(minimized?View.GONE:View.VISIBLE);
      button(a,head,"−",()->{minimized=!minimized;body.setVisibility(minimized?View.GONE:View.VISIBLE);});button(a,head,"×",()->{enabled=false;hide();});
      WindowManager.LayoutParams w=new WindowManager.LayoutParams(dp(a,230),-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);w.gravity=Gravity.TOP|Gravity.LEFT;w.x=0;w.y=dp(a,80);
      drag.setOnTouchListener(new View.OnTouchListener(){float x,y;int ox,oy;public boolean onTouch(View v,android.view.MotionEvent e){if(e.getAction()==0){x=e.getRawX();y=e.getRawY();ox=w.x;oy=w.y;return true;}if(e.getAction()==2){w.x=ox+(int)(e.getRawX()-x);w.y=oy+(int)(e.getRawY()-y);try{wm.updateViewLayout(p,w);}catch(Exception ignored){}return true;}return true;}});
      wm.addView(p,w);floating=p;
    }catch(Exception e){android.util.Log.w("TzlilPatch","overlay",e);}
  }

  static void countDialog(Activity a){
    EditText e=new EditText(a);e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);e.setHint("מספר פריטים");if(remaining>0)e.setText(String.valueOf(remaining));
    new AlertDialog.Builder(a).setTitle("עצירה לאחר מספר פריטים").setView(e).setPositiveButton("הפעל",(d,w)->{
      try{int n=Integer.parseInt(e.getText().toString());if(n<1||n>10000)throw new Exception();registerListener();deadline=0;H.removeCallbacks(tick);remaining=n;}catch(Exception ex){Toast.makeText(a,"לא ניתן להפעיל את הטיימר",0).show();}
    }).setNegativeButton("ביטול",null).show();
  }
  static void removeListener(){if(listener!=null&&listenerPlayer!=null)try{call(listenerPlayer,"n",new Class[]{Class.forName("L1.Y")},listener);}catch(Exception ignored){}listener=null;listenerPlayer=null;}
  static void registerListener()throws Exception{
    Object player=q();if(listener!=null&&listenerPlayer==player)return;removeListener();
    Class<?> iface=Class.forName("L1.Y");Class<?> item=Class.forName("L1.J");
    boolean found=false;for(Method m:iface.getMethods()){Class<?>[] p=m.getParameterTypes();if(p.length==2&&p[0]==item&&p[1]==int.class)found=true;}
    if(!found)throw new IllegalStateException("Transition callback unavailable");
    listener=Proxy.newProxyInstance(iface.getClassLoader(),new Class[]{iface},(proxy,m,args)->{
      if(m.getName().equals("hashCode"))return System.identityHashCode(proxy);
      if(m.getName().equals("equals"))return proxy==args[0];
      if(m.getName().equals("toString"))return "Tzlil count timer";
      Class<?>[] p=m.getParameterTypes();
      if(remaining>0&&p.length==2&&p[0]==item&&p[1]==int.class){
        int reason=(Integer)args[1];if(reason==0||reason==1){if(--remaining==0)try{action("a0");}catch(Exception ignored){}}
      }
      if(remaining>0&&p.length==1&&p[0]==int.class)try{if(num(q(),"e")==4)remaining=0;}catch(Exception ignored){}
      return null;
    });
    call(player,"J0",new Class[]{iface},listener);listenerPlayer=player;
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
