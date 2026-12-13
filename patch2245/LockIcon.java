package com.tzlil.patch;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Normalized geometry keeps the symbols independent of the installed font. */
final class LockIcon extends Drawable {
    enum Kind { QUEUE, PREVIOUS, PLAY, NEXT }
    private final Kind kind;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path triangle=new Path();
    private final Shader mint=new LinearGradient(-22,-30,20,31,0xffbbfbe6,0xff56d7c6,Shader.TileMode.CLAMP);
    private boolean playing;
    private float scale;
    LockIcon(Kind k){
        kind=k;
        triangle.moveTo(-7,-11);triangle.lineTo(10,0);triangle.lineTo(-7,11);triangle.close();
        p.setStrokeJoin(Paint.Join.ROUND);
    }
    void playing(boolean on){if(playing!=on){playing=on;invalidateSelf();}}
    protected void onBoundsChange(Rect b){scale=Math.min(b.width(),b.height())/(kind==Kind.PLAY?76f:60f);}
    private void arrow(Canvas c,float x,float y,float size){
        c.save();c.translate(x,y);c.scale(size,size);
        p.setStyle(Paint.Style.FILL_AND_STROKE);p.setStrokeWidth(3);
        c.drawPath(triangle,p);p.setStyle(Paint.Style.FILL);c.restore();
    }
    public void draw(Canvas c){
        Rect b=getBounds();c.save();c.translate(b.exactCenterX(),b.exactCenterY());c.scale(scale,scale);
        boolean main=kind==Kind.PLAY,queue=kind==Kind.QUEUE;
        float r=main?32:queue?22:23,corner=queue?15:r;
        p.setColor(0xb51c3042);
        if(main)p.setShader(mint);
        c.drawRoundRect(-r,-r,r,r,corner,corner,p);
        p.setShader(null);p.setColor(main?0x99ffffff:0x44c2e8f3);
        p.setStrokeWidth(1);p.setStyle(Paint.Style.STROKE);
        c.drawRoundRect(-r,-r,r,r,corner,corner,p);
        p.setStyle(Paint.Style.FILL);p.setColor(main?0xff103039:0xfff5fbff);
        if(main){
            if(playing){
                c.drawRoundRect(-9,-11,-3,11,2,2,p);
                c.drawRoundRect(3,-11,9,11,2,2,p);
            }else arrow(c,1,0,1);
        }else if(queue){
            for(int y=-8;y<=8;y+=8)c.drawRoundRect(-10,y-1.4f,y<0?10:1,y+1.4f,1.4f,1.4f,p);
            p.setColor(PlayerPanel.MINT);arrow(c,8,4,.44f);
        }else{
            if(kind==Kind.PREVIOUS)c.scale(-1,1);
            arrow(c,-2,0,.7f);c.drawRoundRect(7,-8.5f,10,8.5f,1.5f,1.5f,p);
        }
        c.restore();
    }
    public void setAlpha(int alpha){p.setAlpha(alpha);invalidateSelf();}
    public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
