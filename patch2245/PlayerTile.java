package com.tzlil.patch;

import android.app.*;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.*;
import android.widget.*;
import static com.tzlil.patch.PlayerPanel.*;

public final class PlayerTile extends TileService {
    Dialog panel;
    public void onStartListening(){
        super.onStartListening();
        Tile tile=getQsTile();
        if(tile==null)return;
        boolean active=false;
        try{active=playing();}catch(Exception ignored){}
        tile.setState(active?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE);
        tile.updateTile();
    }
    public void onClick(){
        super.onClick();
        if(isLocked())unlockAndRun(this::open);
        else open();
    }
    void open(){
        if(panel!=null&&panel.isShowing())return;
        Dialog d=new Dialog(this,android.R.style.Theme_Material_Dialog_NoActionBar);
        panel=d;
        LinearLayout body=col(d.getContext());
        TextView song=label(body.getContext(),"צליל פלוס");
        song.setMaxLines(2);song.setTextSize(17);
        body.addView(song,-1,dp(this,62));
        transport(body.getContext(),body);
        LinearLayout buttons=row(body.getContext());body.addView(buttons);
        button(body.getContext(),buttons,"סגירה",d::dismiss);
        button(body.getContext(),buttons,"פתיחה בנגן",()->{
            Intent i=getPackageManager().getLaunchIntentForPackage(getPackageName());
            if(i==null)return;
            d.dismiss();
            if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(PendingIntent.getActivity(this,0,i,
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
            else startActivityAndCollapse(i);
        });
        d.setContentView(body);
        showDialog(d);
        song.post(new Runnable(){public void run(){
            if(!song.isAttachedToWindow())return;
            try{
                Object track=get(ui(),"a");
                song.setText(track==null?"צליל פלוס":get(track,"b")+"\n"+get(track,"c"));
            }catch(Exception ignored){song.setText("צליל פלוס");}
            song.postDelayed(this,600);
        }});
    }
    public void onDestroy(){
        if(panel!=null)panel.dismiss();
        super.onDestroy();
    }
}
