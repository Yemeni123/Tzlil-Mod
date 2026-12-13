package com.tzlil.patch;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import static com.tzlil.patch.PlayerPanel.*;

public final class PlayerTile extends TileService {
    private int last=-1;
    private boolean listening;
    private final Runnable refresh=new Runnable(){
        public void run(){
            if(!listening)return;
            Tile tile=getQsTile();
            if(tile==null)return;
            boolean active=false;
            try{active=playing();}catch(Exception ignored){}
            int state=active?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE;
            if(last!=state){
                tile.setState(state);
                int icon=getResources().getIdentifier("plus_qs","drawable",getPackageName());
                if(icon!=0)tile.setIcon(android.graphics.drawable.Icon.createWithResource(PlayerTile.this,icon));
                tile.setContentDescription(active?"צליל פלוס, השהיה":"צליל פלוס, הפעלה");
                tile.updateTile();
                last=state;
            }
            H.postDelayed(this,700);
        }
    };
    public void onStartListening(){
        super.onStartListening();
        listening=true;
        last=-1;
        H.removeCallbacks(refresh);
        refresh.run();
    }
    public void onStopListening(){
        listening=false;
        H.removeCallbacks(refresh);
        super.onStopListening();
    }
    public void onClick(){
        super.onClick();
        action("W0");
        H.removeCallbacks(refresh);
        H.postDelayed(refresh,120);
    }
}
