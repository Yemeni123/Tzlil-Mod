package com.tzlil.patch;

import android.app.Activity;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;
import static com.tzlil.patch.PlayerPanel.*;
import static com.tzlil.patch.QueueWidget.*;

public final class QueueSettings extends Activity {
    private int widget,style,theme,alpha;
    private LinearLayout body,options,preview;
    private TextView sample,controls,queueLine,percent;
    private final Map<String,Boolean> toggles=new HashMap<>();
    private static final String[] KEYS={"art","fav","add","jump"};
    private static final String[] LABELS={"עטיפת אלבום","הוספה למועדפים","הוספה לרשימת השמעה","דילוג של 10 שניות אחורה וקדימה"};
    private void heading(String text){
        TextView v=label(this,text);
        v.setTextColor(MINT);v.setTextSize(16);v.setGravity(Gravity.RIGHT);
        v.setPadding(0,dp(this,14),0,dp(this,5));body.addView(v);
    }
    private void showPreview(){
        int bg=background(this,theme),fg=ink(bg);
        preview.setBackground(surface(this,(bg&0xffffff)|((255-alpha*255/100)<<24),15));
        String name="צליל פלוס";
        try{name=title(track(index));}catch(Exception ignored){}
        sample.setText((toggles.get(style+"art")?"♫   ":"")+name);
        sample.setSingleLine(true);
        boolean jump=style!=0&&toggles.get(style+"jump");
        controls.setTextDirection(View.TEXT_DIRECTION_LTR);
        controls.setText((toggles.get(style+"fav")?"♡  ":"")+"|◀  "+(jump?"−10  ":"")+"▶"+(jump?"  +10":"")+"  ▶|"+(toggles.get(style+"add")?"  ≡+":""));
        controls.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        queueLine.setVisibility(style==2?View.VISIBLE:View.GONE);
        for(TextView v:new TextView[]{sample,controls,queueLine})v.setTextColor(fg);
        percent.setText("שקיפות    "+alpha+"%");
    }
    private void options(){
        options.removeAllViews();
        for(int k=0;k<(style==0?3:4);k++){
            String key=style+KEYS[k];
            CheckBox b=new CheckBox(this);b.setText(LABELS[k]);b.setChecked(toggles.get(key));
            b.setOnCheckedChangeListener((v,on)->{toggles.put(key,on);showPreview();});
            options.addView(b,-1,dp(this,44));
        }
        showPreview();
    }
    protected void onCreate(Bundle state){
        super.onCreate(state);
        setResult(RESULT_CANCELED);
        widget=getIntent().getIntExtra(ID,-1);
        AppWidgetProviderInfo info=AppWidgetManager.getInstance(this).getAppWidgetInfo(widget);
        if(info==null||!new ComponentName(this,QueueWidget.class).equals(info.provider)){finish();return;}
        SharedPreferences p=prefs(this,widget);
        theme=p.getInt("theme",1);style=p.getInt("style",2);alpha=p.getInt("alpha",8);
        for(int s=0;s<3;s++)for(String key:KEYS)toggles.put(s+key,p.getBoolean(s+key,true));
        ScrollView scroll=new ScrollView(this);
        body=col(this);body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad=dp(this,14);body.setPadding(pad,pad,pad,pad);scroll.addView(body);
        scroll.setBackgroundColor(BG);
        scroll.setOnApplyWindowInsetsListener((v,in)->{v.setPadding(0,in.getSystemWindowInsetTop(),0,in.getSystemWindowInsetBottom());return in;});
        heading("צליל פלוס  ·  הגדרות ווידג׳ט");
        preview=col(this);body.addView(preview);
        sample=label(this,"");controls=label(this,"");controls.setTextSize(17);
        queueLine=label(this,"התור הנוכחי  ·  רשימת שירים לגלילה");
        for(TextView v:new TextView[]{sample,controls,queueLine})preview.addView(v,-1,dp(this,30));
        heading("ערכת צבעים");
        Spinner themes=new Spinner(this);
        themes.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,
            new String[]{"בהירה","כהה","לפי המערכת","לפי עטיפת האלבום","לפי הטפט"}));
        themes.setSelection(theme);body.addView(themes,-1,dp(this,46));
        percent=label(this,"");body.addView(percent);
        SeekBar bar=new SeekBar(this);bar.setMax(100);bar.setProgress(alpha);body.addView(bar,-1,dp(this,40));
        heading("תצוגה וכפתורים");
        RadioGroup tabs=new RadioGroup(this);tabs.setOrientation(LinearLayout.HORIZONTAL);body.addView(tabs);
        String[] titles={"פשוט","מתקדם","תור נוכחי"};
        for(int j=0;j<3;j++){
            RadioButton b=new RadioButton(this);b.setText(titles[j]);b.setTextSize(13);b.setId(100+j);
            tabs.addView(b,new RadioGroup.LayoutParams(0,dp(this,48),1));
        }
        tabs.check(100+style);
        options=new LinearLayout(this);options.setOrientation(LinearLayout.VERTICAL);body.addView(options);options();
        tabs.setOnCheckedChangeListener((g,id)->{style=id-100;options();});
        themes.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> parent,View view,int i,long row){theme=i;showPreview();}
            public void onNothingSelected(AdapterView<?> parent){}
        });
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int value,boolean user){alpha=value;showPreview();}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
        heading("הגדרות כלליות · יעד להעתקה ולהעברה");
        Destination.choices(this,body);
        Button done=new Button(this);done.setText("שמירה");done.setTextColor(INK);done.setBackground(surface(this,MINT,20));
        body.addView(done,-1,dp(this,48));
        done.setOnClickListener(v->{
            SharedPreferences.Editor edit=p.edit().putInt("theme",theme).putInt("style",style).putInt("alpha",alpha);
            for(Map.Entry<String,Boolean> e:toggles.entrySet())edit.putBoolean(e.getKey(),e.getValue());
            edit.apply();refresh(this,true);setResult(RESULT_OK,new Intent().putExtra(ID,widget));finish();
        });
        setContentView(scroll);
    }
}
