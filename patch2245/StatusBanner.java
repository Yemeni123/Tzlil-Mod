package com.tzlil.patch;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import static com.tzlil.patch.PlayerPanel.*;

final class StatusBanner {
    static LinearLayout card;
    static final Runnable clear=StatusBanner::dismiss;
    static void dismiss(){
        H.removeCallbacks(clear);
        LinearLayout old=card;card=null;
        if(old!=null)try{old.getContext().getSystemService(WindowManager.class).removeView(old);}
        catch(RuntimeException ignored){}
    }
    static void show(Service s,Object item)throws Exception{
        dismiss();
        KeyguardManager key=s.getSystemService(KeyguardManager.class);
        if(Build.VERSION.SDK_INT<26||!Settings.canDrawOverlays(s)||key==null||key.isKeyguardLocked()
            ||!s.getSystemService(PowerManager.class).isInteractive()||overlay!=null
            ||!s.getSharedPreferences("plus_lock",0).getBoolean("banner",true))return;
        LinearLayout box=row(s);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(surface(s,0xfa142635,22));
        box.setPadding(dp(s,9),dp(s,5),dp(s,12),dp(s,5));
        TextView note=label(s,"♫");note.setTextSize(19);note.setTextColor(INK);
        note.setBackground(surface(s,MINT,18));
        box.addView(note,dp(s,34),dp(s,34));
        LinearLayout lines=col(s);lines.setBackground(null);
        box.addView(lines,new LinearLayout.LayoutParams(0,-2,1));
        TextView name=caption(lines,title(item));name.setTypeface(null,Typeface.BOLD);
        Object artist=get(get(item,"d"),"b");
        if(artist!=null&&!artist.toString().isEmpty()){
            TextView by=caption(lines,artist.toString());by.setTextSize(11);by.setTextColor(MINT);
        }
        WindowManager.LayoutParams w=new WindowManager.LayoutParams(
            Math.min(dp(s,340),s.getResources().getDisplayMetrics().widthPixels-dp(s,20)),-2,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT);
        w.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;w.y=dp(s,5);
        w.alpha=0.79f;
        try{
            box.setTranslationY(-dp(s,56));box.setAlpha(0);
            s.getSystemService(WindowManager.class).addView(box,w);card=box;
            box.animate().translationY(0).alpha(1).setDuration(200).start();
            H.postDelayed(()->{
                if(card==box)box.animate().translationY(-dp(s,56)).alpha(0).setDuration(190).start();
            },2850);
            H.postDelayed(clear,3050);
        }catch(RuntimeException e){dismiss();}
    }
    static TextView caption(LinearLayout parent,String text){
        TextView v=label(parent.getContext(),text);
        v.setSingleLine();v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        parent.addView(v,-1,-2);return v;
    }
}
