package sa.mosaedi.visits;

import android.app.Activity;
import android.os.Bundle;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import java.util.*;
import org.json.*;

public class MainActivity extends Activity {
    static final int GREEN=0xff006957, INK=0xff123835, MINT=0xffc3ff97, WHITE=0xffffffff;
    final String[] periods={"زيارات اليوم","زيارات الأسبوع","زيارات الشهر"};
    int screen;
    LinearLayout body;
    View menu;

    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable panel(int color,int radius){
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }
    void add(View v,int height,int space){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,height<0?-2:dp(height));
        p.topMargin=dp(space);
        body.addView(v,p);
    }
    TextView text(String s,int size,int color){
        TextView v=new TextView(this);
        v.setText(s); v.setTextSize(size); v.setTextColor(color);
        v.setGravity(Gravity.CENTER); v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }
    Button action(String label,int bg,int fg,View.OnClickListener click){
        Button b=new Button(this);
        b.setText(label); b.setTextSize(18); b.setTextColor(fg);
        b.setBackground(panel(bg,20)); b.setOnClickListener(click);
        b.setPadding(dp(8),0,dp(8),0);
        return b;
    }
    class Symbol extends View {
        int kind;
        Symbol(int k){super(MainActivity.this);kind=k;}
        protected void onDraw(Canvas c){
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2));
            p.setStrokeCap(Paint.Cap.ROUND);
            c.translate(getWidth()/2f,getHeight()/2f);
            c.scale(dp(40)/40f,dp(40)/40f);
            if(kind<0){
                p.setColor(WHITE);
                for(int y=-11;y<=5;y+=8){
                    c.drawLine(-8,y,0,y+5,p); c.drawLine(0,y+5,8,y,p);
                }
            } else {
                p.setColor(GREEN);
                c.drawRoundRect(new RectF(-17,-14,17,16),5,5,p);
                c.drawLine(-17,-5,17,-5,p);
                for(int x=-9;x<=9;x+=18)c.drawLine(x,-18,x,-10,p);
                p.setStyle(Paint.Style.FILL);
                for(int i=0;i<new int[]{1,3,6}[kind];i++)
                    c.drawCircle(kind==0?0:(i%3-1)*9,kind==2?1+i/3*8:5,kind==0?4:2,p);
            }
        }
    }
    public void onCreate(Bundle b){
        super.onCreate(b);
        show(b==null?0:b.getInt("screen"));
        if(screen==2 && b!=null){
            for(int i=0;i<3;i++) fields[i].setText(b.getString("f"+i));
            program.setSelection(b.getInt("program"));
        }
    }
    protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b); b.putInt("screen",screen);
        if(screen==2){
            for(int i=0;i<3;i++) b.putString("f"+i,fields[i].getText().toString());
            b.putInt("program",program.getSelectedItemPosition());
        }
    }
    void show(int page){
        View focus=getCurrentFocus();
        if(focus!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(focus.getWindowToken(),0);
        screen=page; menu=null;
        FrameLayout root=new FrameLayout(this);
        root.setFitsSystemWindows(true); root.setBackgroundColor(0xff003c39);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xffeff6f2);
        root.addView(scroll);
        body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20),dp(22),dp(20),dp(30)); scroll.addView(body);
        setContentView(root);
        if(page<=1){
            body.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff003c39,GREEN}));
            FrameLayout center=new FrameLayout(this);
            if(page==1){
                Symbol toggle=new Symbol(-1); toggle.setContentDescription("القائمة");
                menu=action("مكتبتي",WHITE,INK,v->show(3));
                menu.setVisibility(View.GONE);
                toggle.setOnClickListener(v->{
                    if(menu.getVisibility()==View.VISIBLE)menu.setVisibility(View.GONE);
                    else{
                        menu.setVisibility(View.VISIBLE); menu.setTranslationY(-dp(12)); menu.setAlpha(0);
                        menu.animate().translationY(0).alpha(1).setDuration(180).start();
                    }
                });
                FrameLayout bar=new FrameLayout(this);
                bar.addView(toggle,new FrameLayout.LayoutParams(dp(52),dp(52),Gravity.LEFT));
                add(bar,52,0); add(menu,56,4);
            }
            Button primary=action(page==0?"دخول":"زياراتي",MINT,INK,v->show(page+1));
            center.addView(primary,new FrameLayout.LayoutParams(dp(210),dp(64),Gravity.CENTER));
            body.addView(center,new LinearLayout.LayoutParams(-1,0,1));
            return;
        }
        add(action("رجوع",WHITE,GREEN,v->onBackPressed()),50,0);
        add(text(page==2?"زيارة جديدة":page==3?"مكتبتي":periods[page-4],25,INK),-1,24);
        if(page==2){form();return;}
        if(page==3){
            for(int i=0;i<3;i++){
                final int n=i;
                LinearLayout tile=new LinearLayout(this); tile.setOrientation(LinearLayout.VERTICAL);
                tile.setBackground(panel(WHITE,24)); tile.setGravity(Gravity.CENTER);
                tile.addView(new Symbol(i),dp(52),dp(52));
                tile.addView(text(periods[i],18,GREEN));
                tile.setOnClickListener(v->show(n+4)); add(tile,126,16);
            }
        } else list(page-4);
    }
    EditText[] fields=new EditText[3];
    Spinner program;
    void form(){
        String[] labels={"الاسم","المدينة","رقم الزيارة","البرنامج"};
        for(int i=0;i<4;i++){
            TextView label=text(labels[i],16,INK);
            label.setGravity(Gravity.RIGHT);
            if(i==0)label.setText(android.text.Html.fromHtml("الاسم <font color='#e32645'>*</font>"));
            add(label,-1,14);
            if(i==3)break;
            EditText f=new EditText(this); fields[i]=f;
            f.setSingleLine(true); f.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
            f.setBackground(panel(WHITE,14)); f.setTextColor(INK); f.setHintTextColor(0xff657975);
            f.setHint(i==0?"أدخل الاسم":"اختياري"); f.setPadding(dp(14),0,dp(14),0);
            if(i==2)f.setInputType(InputType.TYPE_CLASS_NUMBER);
            add(f,54,5);
        }
        program=new Spinner(this);
        ArrayAdapter<String> options=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,
            new String[]{"","الضمان الاجتماعي","حساب المواطن"});
        options.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        program.setAdapter(options); add(program,54,5);
        add(action("حفظ الزيارة",GREEN,WHITE,v->save()),58,24);
    }
    JSONArray rows() throws JSONException{
        return new JSONArray(getSharedPreferences("visits",0).getString("rows","[]"));
    }
    void save(){
        if(fields[0].getText().toString().trim().isEmpty()){
            fields[0].setError("الاسم مطلوب"); fields[0].requestFocus(); return;
        }
        try{
            JSONArray all=rows();
            JSONObject row=new JSONObject();
            String[] names={"person","city","num"};
            for(int i=0;i<3;i++)row.put(names[i],fields[i].getText().toString().trim());
            row.put("program",program.getSelectedItem().toString()); row.put("time",System.currentTimeMillis());
            all.put(row);
            if(getSharedPreferences("visits",0).edit().putString("rows",all.toString()).commit()){
                show(1);return;
            }
        }catch(JSONException ignored){}
        Toast.makeText(this,"تعذّر حفظ الزيارة",Toast.LENGTH_LONG).show();
    }
    void list(int period){
        Calendar start=Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY,0);start.set(Calendar.MINUTE,0);
        start.set(Calendar.SECOND,0);start.set(Calendar.MILLISECOND,0);
        if(period==1)start.add(Calendar.DATE,1-start.get(Calendar.DAY_OF_WEEK));
        if(period==2)start.set(Calendar.DAY_OF_MONTH,1);
        try{
            JSONArray all=rows(); int count=0;
            TreeMap<Long,List<String>> sorted=new TreeMap<>(Collections.reverseOrder());
            for(int i=0;i<all.length();i++){
                JSONObject r=all.getJSONObject(i); long time=r.getLong("time");
                if(time<start.getTimeInMillis()||time>System.currentTimeMillis())continue;
                String s=r.optString("person");
                for(String k:new String[]{"city","num","program"})
                    if(!r.optString(k).isEmpty())s+="\n"+(k.equals("num")?"رقم الزيارة ":"")+r.optString(k);
                s+="\n"+java.text.DateFormat.getDateTimeInstance().format(new Date(time));
                if(!sorted.containsKey(time))sorted.put(time,new ArrayList<String>());
                sorted.get(time).add(s);count++;
            }
            add(text(count==0?"لا توجد زيارات":"عدد الزيارات "+count,16,GREEN),-1,12);
            for(List<String> group:sorted.values())for(String s:group){
                TextView card=text(s,16,INK);card.setBackground(panel(WHITE,16));
                card.setGravity(Gravity.RIGHT);card.setPadding(32,32,32,32);add(card,-1,12);
            }
        }catch(JSONException e){add(text("تعذّر قراءة الزيارات",16,INK),-1,16);}
    }
    public void onBackPressed(){
        if(menu!=null&&menu.getVisibility()==View.VISIBLE)menu.setVisibility(View.GONE);
        else if(screen==0)super.onBackPressed();
        else show(screen>=4?3:screen==1?0:1);
    }
}
