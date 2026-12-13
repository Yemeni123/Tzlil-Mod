package com.tzlil.patch;

import android.app.*;
import android.content.ClipData;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import static com.tzlil.patch.PlayerPanel.*;

final class QueuePanel extends BaseAdapter implements Runnable {
    final Activity a;
    final Dialog dialog;
    final EditText query;
    final ListView list;
    final ArrayList<String> titles=new ArrayList<>(), keys=new ArrayList<>();
    final ArrayList<Integer> indices=new ArrayList<>();
    Object timeline;
    int current=-1;
    static final class Drag {
        final int from;
        final Object snapshot;
        Drag(int i,Object t){from=i;snapshot=t;}
    }
    QueuePanel(Activity host){
        a=host;
        dialog=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        LinearLayout body=col(a), header=row(a);
        body.addView(header);
        TextView close=label(a,"סגור");
        close.setTextColor(MINT);
        close.setOnClickListener(v->dialog.dismiss());
        header.addView(close,dp(a,60),dp(a,44));
        TextView shuffle=label(a,"ערבוב");
        shuffle.setTextColor(MINT);
        shuffle.setContentDescription("ערבוב התור");
        shuffle.setOnClickListener(v->action("K0"));
        header.addView(shuffle,dp(a,62),dp(a,44));
        query=new EditText(a);
        query.setSingleLine();query.setHint("חיפוש בתור");
        query.setContentDescription("חיפוש בתור");
        query.setTextColor(FG);query.setHintTextColor(0xffbed1dd);
        query.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        header.addView(query,new LinearLayout.LayoutParams(0,-2,1));
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){filter();list.setSelection(0);}
        });
        list=new ListView(a);
        list.setDividerHeight(0);
        list.setAdapter(this);
        body.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        TextView empty=label(a,"לא נמצאו שירים");
        body.addView(empty,new LinearLayout.LayoutParams(-1,0,1));
        list.setEmptyView(empty);
        dialog.setContentView(body);
        dialog.setOnDismissListener(d->H.removeCallbacks(this));
        Window w=dialog.getWindow();
        w.setBackgroundDrawable(surface(a,BG,18));
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    void open(){
        dialog.show();
        dialog.getWindow().setLayout(-1,-1);
        run();
        list.setSelection(Math.max(0,current));
    }
    void filter(){
        String term=query.getText().toString().trim().toLowerCase(Locale.ROOT);
        indices.clear();
        for(int i=0;i<keys.size();i++)if(keys.get(i).contains(term))indices.add(i);
        notifyDataSetChanged();
    }
    public void run(){
        if(!dialog.isShowing()||a.isDestroyed())return;
        try{
            Object player=q(), next=no(player,"o0");
            int now=(int)num(player,"Y");
            if(next!=timeline){
                int count=(int)num(player,"Q0");
                titles.clear();keys.clear();
                for(int i=0;i<count;i++){
                    Object item=call(player,"U0",new Class[]{int.class},i);
                    String name=title(item);
                    Object by=get(get(item,"d"),"b");
                    titles.add(name);
                    keys.add((name+" "+(by==null?"":by)).toLowerCase(Locale.ROOT));
                }
                timeline=next;filter();
            }
            if(now!=current){current=now;notifyDataSetChanged();}
            H.postDelayed(this,550);
        }catch(Exception e){dialog.dismiss();Toast.makeText(a,"התור אינו זמין",0).show();}
    }
    void apply(String method,Object snapshot,int i,int to){
        try{
            if(snapshot!=no(q(),"o0"))throw new IllegalStateException();
            if(to>=0)call(c(),method,new Class[]{int.class,int.class},i,to);
            else call(c(),method,new Class[]{int.class},i);
            if(method.equals("f0"))dialog.dismiss();
        }catch(Exception e){Toast.makeText(a,"התור השתנה, נסו שוב",0).show();}
    }
    public int getCount(){return indices.size();}
    public Integer getItem(int pos){return indices.get(pos);}
    public long getItemId(int pos){return getItem(pos);}
    public View getView(int pos,View recycled,ViewGroup parent){
        int i=getItem(pos);
        Object snapshot=timeline;
        LinearLayout r=row(a);
        int h=dp(a,48);
        TextView remove=label(a,"×"),name=label(a,titles.get(i)),handle=label(a,"☰");
        remove.setTextSize(21);handle.setTextSize(18);
        name.setSingleLine();name.setEllipsize(TextUtils.TruncateAt.END);
        name.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);name.setTextSize(15);
        r.addView(remove,h,h);
        r.addView(name,new LinearLayout.LayoutParams(0,h,1));
        r.addView(handle,h,h);
        int color=i==current?TILE:BG;
        r.setBackgroundColor(color);
        if(i==current)name.setTextColor(MINT);
        name.setOnClickListener(v->apply("f0",snapshot,i,-1));
        remove.setContentDescription("הסרה מהתור "+titles.get(i));
        remove.setOnClickListener(v->apply("v0",snapshot,i,-1));
        handle.setContentDescription("גרירה לשינוי הסדר "+titles.get(i));
        handle.setOnTouchListener((v,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN)
                v.startDrag(ClipData.newPlainText("queue",""),new View.DragShadowBuilder(r),new Drag(i,snapshot),0);
            return true;
        });
        r.setOnDragListener((v,e)->{
            if(!(e.getLocalState() instanceof Drag))return false;
            Drag d=(Drag)e.getLocalState();
            switch(e.getAction()){
                case DragEvent.ACTION_DRAG_ENTERED:v.setBackgroundColor(0xff35695e);break;
                case DragEvent.ACTION_DRAG_LOCATION:
                    int y=v.getTop()+(int)e.getY();
                    if(y<h/2)list.smoothScrollBy(-h,180);
                    else if(y>list.getHeight()-h/2)list.smoothScrollBy(h,180);
                    break;
                case DragEvent.ACTION_DROP:
                    if(i!=d.from&&snapshot==d.snapshot)apply("Q",snapshot,d.from,i);
                    break;
                case DragEvent.ACTION_DRAG_EXITED:
                case DragEvent.ACTION_DRAG_ENDED:v.setBackgroundColor(color);break;
            }
            return true;
        });
        return r;
    }
}
