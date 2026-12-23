package sa.mosaedi.visits;

import android.app.Activity;
import android.hardware.Camera;
import java.io.*;
import android.content.*;
import android.net.Uri;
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
    static final int GREEN=0xff006957, INK=0xff123835, MINT=0xffffdb91, WHITE=0xffffffff;
    final String[] periods={"زيارات اليوم","زيارات الأسبوع","زيارات الشهر"};
    int screen;
    int libraryOrigin=2,scanOrigin=1;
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
        b.setText(label); b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextSize(17);b.setMinHeight(dp(48));b.setElevation(dp(2)); b.setTextColor(fg);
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
    final String[] draft={"","",""};
    int choice;
    EditText[] fields=new EditText[3];
    Spinner program;
    static final int NIGHT=0xff032e33, PALE=0xffeef3f2, GOLD=0xffffdc96;

    class Landscape extends View {
        boolean full;
        Landscape(boolean full){super(MainActivity.this);this.full=full;}
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new LinearGradient(0,0,w,h,new int[]{0xff031f2c,0xff06483f,0xff087d66},null,Shader.TileMode.CLAMP));
            c.drawPaint(p);p.setShader(null);
            float x=w*(full?.5f:.25f),y=h*(full?.39f:.94f),r=Math.min(w*.145f,h*.11f);
            p.setShader(new RadialGradient(x,y,w*.65f,0x5559ffa9,0x0059ffa9,Shader.TileMode.CLAMP));
            c.drawPaint(p);p.setShader(null);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));
            for(int i=0;i<22;i++){
                p.setColor(Color.argb(75-i*3,167,247,218));
                float a=r*1.6f+i*w*.042f;
                c.drawOval(new RectF(x-a,y-a*.86f,x+a,y+a*.86f),p);
            }
            p.setStyle(Paint.Style.FILL);
            Random rng=new Random(75);
            for(int i=0;i<(full?65:14);i++){
                float u=rng.nextFloat()*w,v=rng.nextFloat()*h;
                p.setColor(i%4==0?GOLD:0x70ffffff);
                c.drawCircle(u,v,dp(1)*(.5f+rng.nextFloat()),p);
            }
            if(!full)return;
            p.setColor(GOLD);
            Path pin=new Path();pin.moveTo(x,y+r*1.4f);
            pin.cubicTo(x-r*2,y-r*.3f,x-r*.84f,y-r*1.15f,x,y-r*1.15f);
            pin.cubicTo(x+r*.84f,y-r*1.15f,x+r*2,y-r*.3f,x,y+r*1.4f);
            c.drawPath(pin,p);
            p.setColor(NIGHT);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(r*.13f);p.setStrokeCap(Paint.Cap.ROUND);
            Path check=new Path();check.moveTo(x-r*.44f,y-r*.14f);check.lineTo(x-r*.12f,y+r*.15f);check.lineTo(x+r*.43f,y-r*.45f);c.drawPath(check,p);
            p.setStyle(Paint.Style.FILL);
            for(int i=0;i<3;i++){
                float a=h*(.68f+i*.08f);
                Path wave=new Path();wave.moveTo(0,a);wave.cubicTo(w*.4f,a-h*.16f,w*.62f,a+h*.12f,w,a-h*.05f);
                wave.lineTo(w,h);wave.lineTo(0,h);wave.close();
                p.setColor(new int[]{0x8046b89a,0xff056157,0xff043638}[i]);c.drawPath(wave,p);
            }
        }
    }
    void remember(){
        if(screen==7 && upper!=null){blocks[0]=upper.getText().toString();blocks[1]=lower.getText().toString();}
        if(screen==7&&!inputs.isEmpty()){
            drafts.clear();
            for(EditText[] fields:inputs){
                String[] r=new String[4];
                for(int i=0;i<4;i++)r[i]=fields[i].getText().toString().trim();
                drafts.add(r);
            }
        }
        if(screen!=2 || program==null)return;
        for(int i=0;i<3;i++)draft[i]=fields[i].getText().toString();
        choice=program.getSelectedItemPosition();
    }
    public void onCreate(Bundle saved){
        super.onCreate(saved);
        if(saved!=null){
            laptop=saved.getBoolean("laptop",true);if(saved.getStringArray("blocks")!=null)blocks=saved.getStringArray("blocks");
            for(int i=0;i<saved.getInt("count");i++)drafts.add(saved.getStringArray("s"+i));
            for(int i=0;i<3;i++)draft[i]=saved.getString("f"+i,"");
            choice=saved.getInt("choice");
            libraryOrigin=saved.getInt("origin",2);
        }
        show(saved==null?0:saved.getInt("screen"));
    }
    protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state); remember();
        for(int i=0;i<3;i++)state.putString("f"+i,draft[i]);
        state.putBoolean("laptop",laptop);state.putStringArray("blocks",blocks);
        state.putInt("count",drafts.size());for(int i=0;i<drafts.size();i++)state.putStringArray("s"+i,drafts.get(i));
        state.putInt("origin",libraryOrigin);state.putInt("choice",choice);state.putInt("screen",screen);
    }
    void show(int page){
        remember();
        View focus=getCurrentFocus();
        if(focus!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(focus.getWindowToken(),0);
        if(page==7 && (screen==1||screen==2))scanOrigin=screen;
        boolean expanding=screen==1 && page==2;
        if(page==3 && (screen==1 || screen==2))libraryOrigin=screen;
        screen=page; menu=null;
        FrameLayout root=new FrameLayout(this);
        root.setFitsSystemWindows(true);root.setBackgroundColor(NIGHT);
        setContentView(root);
        if(page==0){
            root.addView(new Landscape(true));
            Button enter=action("دخول",GOLD,NIGHT,v->show(2));
            FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(dp(256),dp(66),Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
            pos.bottomMargin=dp(68);root.addView(enter,pos);
            enter.setTranslationY(dp(12));enter.setAlpha(0);
            enter.animate().translationY(0).alpha(1).setDuration(350).start();
            return;
        }
        if(page==1){
            minimized(root);return;
        }
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(PALE);
        root.addView(scroll);
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0,0,0,dp(32));scroll.addView(body);
        body.setFocusableInTouchMode(true);
        FrameLayout header=new FrameLayout(this);
        header.addView(new Landscape(false));
        TextView title=text(page==7?"زياراتي":page==2?"زيارة جديدة":page==3?"مكتبتي":periods[page-4],26,WHITE);
        title.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        FrameLayout.LayoutParams t=new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER_VERTICAL);
        t.rightMargin=dp(25);t.leftMargin=dp(95);t.bottomMargin=dp(45);
        header.addView(title,t);
        View control;
        if(page==2){
            control=new Symbol(-1);control.setContentDescription("عرض القائمة");
            control.setOnClickListener(v->{
                if(menu.getVisibility()==View.VISIBLE)menu.setVisibility(View.GONE);
                else{
                    menu.setVisibility(View.VISIBLE);menu.setTranslationY(-dp(14));menu.setAlpha(0);
                    menu.animate().translationY(0).alpha(1).setDuration(190).start();
                }
            });
        }else control=action("رجوع",0x22ffffff,WHITE,v->onBackPressed());
        control.setBackground(panel(0x28ffffff,18));
        FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(dp(page==2?50:72),dp(50),Gravity.LEFT|Gravity.CENTER_VERTICAL);
        cp.leftMargin=dp(18);cp.bottomMargin=dp(20);header.addView(control,cp);
        TextView date=text(new java.text.SimpleDateFormat("EEEE، d MMMM",new Locale("ar")).format(new Date()),14,GOLD);
        FrameLayout.LayoutParams datePos=new FrameLayout.LayoutParams(-2,-2,Gravity.RIGHT|Gravity.BOTTOM);
        datePos.rightMargin=dp(26);datePos.bottomMargin=dp(42);header.addView(date,datePos);
        add(header,174,0);
        LinearLayout sheet=new LinearLayout(this);sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setElevation(dp(4));sheet.setBackground(panel(WHITE,30));sheet.setPadding(dp(15),dp(20),dp(15),dp(24));
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(-1,-2);
        layout.setMargins(dp(15),-dp(30),dp(15),0);
        body.addView(sheet,layout);body=sheet;
        if(page==2){
            menu=action("مكتبتي",0xffd8f4e8,GREEN,v->show(3));
            menu.setVisibility(View.GONE);add(menu,54,0);
            form();
        }else if(page==3){
            for(int i=0;i<3;i++){
                final int n=i;
                LinearLayout tile=new LinearLayout(this);
                tile.setBackground(panel(new int[]{0xffdef6ed,0xfffff0cf,0xffe6f1ff}[i],20));
                tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(18),0,dp(18),0);
                tile.addView(new Symbol(i),dp(48),dp(52));
                tile.addView(text(periods[i],18,INK),new LinearLayout.LayoutParams(0,-2,1));
                TextView badge=text(String.valueOf(total(i)),22,INK);tile.addView(badge);
                tile.setOnClickListener(v->show(n+4));add(tile,106,12);
            }
        }else if(page==7)scanTable();else list(page-4);
        if(expanding){
            sheet.setPivotX(dp(42));sheet.setPivotY(dp(470));
            sheet.setScaleX(.18f);sheet.setScaleY(.18f);sheet.setAlpha(0);
            sheet.animate().scaleX(1).scaleY(1).alpha(1).setDuration(240).start();
            return;
        }
        body.setAlpha(0);body.setTranslationY(dp(9));
        body.animate().alpha(1).translationY(0).setDuration(200).start();
    }
    void minimized(FrameLayout root){
        FrameLayout home=new FrameLayout(this);
        home.setBackgroundColor(PALE);
        root.addView(home);
        home.addView(new Landscape(false),new FrameLayout.LayoutParams(-1,dp(150)));
        LinearLayout visits=new LinearLayout(this);
        visits.setOrientation(LinearLayout.VERTICAL);
        visits.setGravity(Gravity.CENTER);
        visits.setBackground(panel(WHITE,32));visits.setElevation(dp(5));
        visits.setContentDescription("زياراتي");
        visits.setFocusable(true);
        Symbol calendar=new Symbol(2);
        calendar.setBackground(panel(0xffd8f4e8,26));
        visits.addView(calendar,dp(78),dp(78));
        TextView caption=text("زياراتي",23,INK);
        caption.setPadding(0,dp(8),0,0);visits.addView(caption);
        visits.setOnClickListener(v->show(7));
        FrameLayout.LayoutParams card=new FrameLayout.LayoutParams(dp(252),dp(217),Gravity.CENTER);
        card.bottomMargin=dp(52);home.addView(visits,card);
        Button plus=action("+",GREEN,WHITE,v->show(2));
        plus.setContentDescription("فتح نموذج إضافة زيارة");
        plus.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,42);
        plus.setIncludeFontPadding(false);plus.setGravity(Gravity.CENTER);
        plus.setBackground(panel(GREEN,40));
        FrameLayout.LayoutParams position=new FrameLayout.LayoutParams(dp(78),dp(78),Gravity.BOTTOM|Gravity.LEFT);
        position.leftMargin=dp(22);position.bottomMargin=dp(24);
        home.addView(plus,position);
        Button library=action("مكتبتي",NIGHT,WHITE,v->show(3));
        FrameLayout.LayoutParams lib=new FrameLayout.LayoutParams(dp(152),dp(58),Gravity.BOTTOM|Gravity.RIGHT);
        lib.rightMargin=dp(22);lib.bottomMargin=dp(34);home.addView(library,lib);
        plus.setScaleX(.45f);plus.setScaleY(.45f);
        plus.animate().scaleX(1).scaleY(1).setDuration(200).start();
    }
    void minimizeForm(){
        if(screen!=2)return;
        final LinearLayout sheet=body;
        View focused=getCurrentFocus();
        if(focused!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(focused.getWindowToken(),0);
        sheet.setPivotX(dp(45));sheet.setPivotY(sheet.getHeight());
        sheet.animate().scaleX(.12f).scaleY(.12f).alpha(0).setDuration(175)
            .withEndAction(()->{if(screen==2 && body==sheet)show(1);}).start();
    }
    GradientDrawable fieldBox(boolean focus){
        GradientDrawable box=panel(focus?WHITE:0xfff5f9f7,15);
        box.setStroke(dp(focus?2:1),focus?GREEN:0xffdfeae5);
        return box;
    }
    void form(){
        String[] labels={"الاسم","المدينة","رقم الزيارة","البرنامج"};
        for(int i=0;i<4;i++){
            TextView label=text(labels[i],15,INK);label.setGravity(Gravity.RIGHT);
            if(i==0){
                android.text.SpannableString name=new android.text.SpannableString("الاسم *");
                name.setSpan(new android.text.style.ForegroundColorSpan(0xffd92b47),6,7,33);
                label.setText(name);
            }
            if(i==0){
                FrameLayout first=new FrameLayout(this);
                first.addView(label,new FrameLayout.LayoutParams(-2,-2,Gravity.RIGHT|Gravity.CENTER_VERTICAL));
                Button minimize=action("−  تصغير",0xffdef6ed,GREEN,v->minimizeForm());
                minimize.setTextSize(14);minimize.setContentDescription("تصغير نموذج الزيارة");
                first.addView(minimize,new FrameLayout.LayoutParams(dp(98),dp(46),Gravity.LEFT|Gravity.CENTER_VERTICAL));
                add(first,48,0);
            }else add(label,-1,13);
            if(i==3)break;
            EditText field=new EditText(this);fields[i]=field;
            field.setSingleLine(true);field.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
            field.setTextSize(16);field.setBackground(fieldBox(false));
            field.setOnFocusChangeListener((v,on)->v.setBackground(fieldBox(on)));
            field.setTextColor(INK);field.setHintTextColor(0xff70867f);
            field.setHint(i==0?"أدخل الاسم":"اختياري");
            field.setPadding(dp(14),0,dp(14),0);
            if(i==2)field.setInputType(InputType.TYPE_CLASS_NUMBER);
            field.setText(draft[i]);add(field,53,5);
        }
        program=new Spinner(this);
        String[] options={"","الضمان الاجتماعي","حساب المواطن"};
        program.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,options){
            public View getView(int pos,View reuse,ViewGroup parent){
                TextView current=text(pos==0?"اختياري":getItem(pos),15,pos==0?0xff70867f:INK);
                current.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
                current.setTypeface(Typeface.DEFAULT);return current;
            }
            public View getDropDownView(int pos,View reuse,ViewGroup parent){
                TextView v=text(pos==0?"بدون اختيار":getItem(pos),15,INK);
                v.setPadding(dp(12),dp(14),dp(12),dp(14));v.setBackgroundColor(WHITE);return v;
            }
        });
        program.setSelection(choice);
        FrameLayout pick=new FrameLayout(this);pick.setBackground(fieldBox(false));
        program.setBackground(null);program.setPadding(dp(36),0,dp(14),0);pick.addView(program);
        pick.addView(text("⌄",22,GREEN),new FrameLayout.LayoutParams(dp(42),-1,Gravity.LEFT));
        add(pick,54,5);
        Button submit=action("حفظ الزيارة",GREEN,WHITE,v->save());
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff086258,0xff008568});
        bg.setCornerRadius(dp(17));submit.setBackground(bg);add(submit,60,22);
        add(action("زياراتي   •   تصوير واستيراد",PALE,GREEN,v->show(7)),54,12);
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
                for(EditText f:fields)f.setText("");
                program.setSelection(0);
                show(2);return;
            }
        }catch(JSONException ignored){}
        Toast.makeText(this,"تعذّر حفظ الزيارة",Toast.LENGTH_LONG).show();
    }
    int total(int period){
        Calendar c=Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);
        if(period==1)c.add(Calendar.DATE,1-c.get(Calendar.DAY_OF_WEEK));
        if(period==2)c.set(Calendar.DATE,1);
        int n=0;try{JSONArray all=rows();for(int i=0;i<all.length();i++)if(all.getJSONObject(i).getLong("time")>=c.getTimeInMillis())n++;}catch(JSONException ignored){}
        return n;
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
                for(String k:new String[]{"city","phone","num","program"})
                    if(!r.optString(k).isEmpty())s+="\n"+(k.equals("num")?"رقم الزيارة  ":k.equals("city")?"المدينة  ":k.equals("phone")?"الجوال  ":"البرنامج  ")+r.optString(k);
                s+="\n"+java.text.DateFormat.getDateTimeInstance().format(new Date(time));
                if(!sorted.containsKey(time))sorted.put(time,new ArrayList<String>());
                sorted.get(time).add(s);count++;
            }
            add(text(count==0?"لا توجد زيارات":"عدد الزيارات "+count,16,GREEN),-1,12);
            for(List<String> group:sorted.values())for(String s:group){
                TextView card=text(s,16,INK);card.setBackground(panel(PALE,16));
                card.setGravity(Gravity.RIGHT);card.setPadding(dp(16),dp(16),dp(16),dp(16));add(card,-1,12);
            }
        }catch(JSONException e){add(text("تعذّر قراءة الزيارات",16,INK),-1,16);}
    }
    static class Reader {
        static String[] parse(String raw){
            StringBuilder normalized=new StringBuilder();
            for(char c:raw.toCharArray()){
                int digit=Character.digit(c,10);
                normalized.append(digit>=0?(char)('0'+digit):c);
            }
            String clean=normalized.toString().replaceAll("[\u200e\u200f\u202a-\u202e\u064b-\u065fـ]","");
            String mobile="",name="",city="";
            java.util.regex.Pattern phone=java.util.regex.Pattern.compile("(?<![0-9])(?:(?:[+]?966|00966)[ .()-]*0?|0)?[ .()-]*5(?:[ .()-]*[0-9]){8}(?![0-9])");
            java.util.regex.Matcher match=phone.matcher(clean);
            if(match.find()){
                String n=match.group().replaceAll("[^0-9]","");
                mobile="0"+n.substring(n.length()-9);
            }
            String nameLabel="(?:ال[اأإ]سم|[اإ]سم|name)(?: +(?:المستفيد|الكامل|العميل|الزائر|صاحب الطلب))?";
            String cityLabel="(?:المدين[ةه]|مدين[ةه]|city)";
            String labels="(?iu)("+nameLabel+"|"+cityLabel+"|(?:رقم *)?(?:الجوال|الهاتف|جوال|هاتف|mobile|phone|الزيارة|الهوية))(?=[ :：|\\n-]|$)";
            String[] parts=phone.matcher(clean).replaceAll(" ").replaceAll(labels,"\n$1:").split("\n");
            int pending=0;
            ArrayList<String> plain=new ArrayList<>();
            for(String part:parts){
                String line=part.trim();if(line.isEmpty())continue;
                int colon=line.indexOf(':');
                if(colon>=0){
                    String key=line.substring(0,colon).trim();
                    pending=key.matches("(?iu)"+nameLabel)?1:key.matches("(?iu)"+cityLabel)?2:3;
                    line=line.substring(colon+1);
                }
                line=line.replaceAll("^[ :：|–-]+|[ :：|–-]+$","").trim();
                if(line.isEmpty())continue;
                if(pending==1 && name.isEmpty())name=line;
                if(pending==2 && city.isEmpty())city=line;
                if(pending==0 && line.matches("[\\p{L} .'-]{2,65}"))plain.add(line);
                pending=0;
            }
            if(name.isEmpty() && !plain.isEmpty())name=plain.remove(0);
            if(city.isEmpty() && !plain.isEmpty())city=plain.get(0);
            return new String[]{name,city,mobile};
        }
    }
    static class Detection {
        final ArrayList<int[]> boxes=new ArrayList<>();
        int sharp,small,changes,compared;
        boolean moving;
        static byte[] upright(byte[] src,int width,int height,int angle){
            byte[] out=new byte[width*height];
            for(int y=0;y<height;y++)for(int x=0;x<width;x++){
                int k=y*width+x;
                int pos=angle==90?x*height+height-1-y:angle==270?(width-1-x)*height+y:angle==180?out.length-1-k:k;
                out[pos]=src[k];
            }
            return out;
        }
        Detection(byte[] p,byte[] old,int w,int h){
            int step=Math.max(2,w/260);
            if(old!=null&&old.length==p.length){
                for(int y=step;y<h-step;y+=step)for(int x=step;x<w-step;x+=step){
                    int k=y*w+x;
                    if(Math.abs((p[k]&255)-(old[k]&255))>22)changes++;
                    compared++;
                }
                moving=changes*100>compared*3;
            }
            for(int col=0;col<3;col++){
                int a=w*new int[]{3,31,59}[col]/100;
                int b=w*new int[]{31,59,91}[col]/100;
                int start=-1,last=0,gap=Math.max(2,w/330),d=Math.max(3,w/90);
                for(int y=0;y<=h;y++){
                    int count=0;
                    if(y<h)for(int x=a;x<b;x++){
                        int k=y*w+x,v=p[k]&255;
                        if((p[k-d]&255)-v>15 && (p[k+d]&255)-v>15)count++;
                    }
                    if(count>=Math.max(4,w/165)){
                        if(start<0)start=y;
                        last=y;
                    }else if(start>=0 && (y-last>gap || y==h)){
                        if(last-start>=Math.max(3,w/250) && last-start<w/13){
                            int left=b,right=a,strokes=0,edge=0,n=0;
                            boolean ink=false;
                            for(int x=a;x<b;x++){
                                boolean dark=false;
                                for(int j=start;j<=last;j++){
                                    int k=j*w+x,v=p[k]&255;
                                    if((p[k-d]&255)-v>15 && (p[k+d]&255)-v>15){
                                        dark=true;
                                        edge+=Math.max(Math.abs((p[k+1]&255)-v),Math.abs((p[k-1]&255)-v));n++;
                                    }
                                }
                                if(dark){
                                    left=Math.min(left,x);right=x;
                                    if(!ink)strokes++;
                                }
                                ink=dark;
                            }
                            if(strokes>=3 && right-left>Math.max(w/24,(last-start)*2) && n>0){
                                int margin=Math.max(3,w/180);
                                boxes.add(new int[]{left-margin,start-margin,right+margin,last+margin});
                                if(edge/n>=12)sharp++;
                                if(last-start<w/105)small++;
                            }
                        }
                        start=-1;
                    }
                }
            }
        }
        int quality(){
            if(moving)return 1;
            if(boxes.isEmpty() || small*3>boxes.size()*2)return 2;
            if(sharp*3<boxes.size())return 3;
            return 0;
        }
    }
    @SuppressWarnings("deprecation")
    public static class LiveCamera extends Activity implements TextureView.SurfaceTextureListener {
        Camera cam;
        TextureView preview;
        FrameLayout stage,frame;
        Guide guide;
        TextView hint;
        Button shutter;
        volatile boolean busy,ocrBusy;
        boolean active,shooting,laptop;float split=.5f;
        int generation;
        long last,ocrTime;
        byte[] previous;
        final java.util.concurrent.ExecutorService analysis=java.util.concurrent.Executors.newSingleThreadExecutor();
        final java.util.concurrent.ExecutorService reader=java.util.concurrent.Executors.newSingleThreadExecutor();
        com.googlecode.tesseract.android.TessBaseAPI engine;
        boolean failed;
        int px(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
        class Guide extends View{
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            Detection result;
            int iw=1,ih=1;
            List<Rect> verified=new ArrayList<>();
            long verifiedAt;
            boolean dragging;
            Guide(){super(LiveCamera.this);}
            public boolean onTouchEvent(MotionEvent e){
                if(e.getAction()==MotionEvent.ACTION_DOWN)dragging=laptop&&Math.abs(e.getY()-getHeight()*split)<px(26);
                if(dragging){
                    split=Math.max(.15f,Math.min(.85f,e.getY()/getHeight()));invalidate();
                }else if(e.getAction()==MotionEvent.ACTION_UP)focus();
                return true;
            }
            protected void onDraw(Canvas c){
                float sx=getWidth()/(float)iw,sy=getHeight()/(float)ih;
                if(android.os.SystemClock.elapsedRealtime()-verifiedAt<2600){
                    for(Rect b:verified){
                        RectF box=new RectF(b.left*sx,b.top*sy,b.right*sx,b.bottom*sy);
                        box.inset(-px(2),-px(2));paint.setStyle(Paint.Style.STROKE);
                        paint.setColor(0xff00ec9a);paint.setStrokeWidth(px(1));c.drawRoundRect(box,px(3),px(3),paint);
                    }
                }
                if(laptop){
                    float y=split*getHeight();
                    paint.setColor(GOLD);paint.setStrokeWidth(px(2));paint.setStyle(Paint.Style.FILL);
                    c.drawLine(0,y,getWidth(),y,paint);
                    c.drawRoundRect(new RectF(getWidth()/2f-px(23),y-px(7),getWidth()/2f+px(23),y+px(7)),px(7),px(7),paint);
                    paint.setColor(NIGHT);c.drawLine(getWidth()/2f-px(12),y,getWidth()/2f+px(12),y,paint);
                }
            }
        }
        Button key(String label,int fg,int bg){
            Button button=new Button(this);button.setText(label);button.setTextColor(fg);button.setTextSize(16);
            GradientDrawable d=new GradientDrawable();d.setColor(bg);d.setCornerRadius(px(27));button.setBackground(d);
            return button;
        }
        protected void onCreate(Bundle b){
            super.onCreate(b);laptop=getIntent().getBooleanExtra("laptop",true);
            LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
            root.setFitsSystemWindows(true);root.setBackgroundColor(NIGHT);
            hint=new TextView(this);hint.setGravity(Gravity.CENTER);hint.setTextColor(WHITE);hint.setTextSize(16);
            hint.setText("وجّه الكاميرا نحو قائمة الزيارات");
            root.addView(hint,-1,px(64));
            stage=new FrameLayout(this);stage.setBackgroundColor(Color.BLACK);
            root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
            frame=new FrameLayout(this);stage.addView(frame,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
            preview=new TextureView(this);frame.addView(preview);preview.setSurfaceTextureListener(this);
            guide=new Guide();frame.addView(guide);

            TextView legend=new TextView(this);legend.setText(laptop?"اسحب الخط الذهبي بين النص العلوي والسفلي":"الإطار الأخضر حول الكلمات المقروءة");
            legend.setTextColor(GOLD);legend.setTextSize(13);legend.setGravity(Gravity.CENTER);
            root.addView(legend,-1,px(40));
            LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER);
            Button close=key("رجوع",WHITE,0xff215555);close.setOnClickListener(v->finish());
            bar.addView(close,px(84),px(50));
            shutter=key("◉   التقاط",NIGHT,GOLD);shutter.setEnabled(false);shutter.setOnClickListener(v->take());
            LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(px(166),px(64));sp.setMargins(px(16),0,px(16),0);
            bar.addView(shutter,sp);root.addView(bar,-1,px(88));setContentView(root);
        }
        void focus(){
            if(cam==null||shooting)return;
            try{cam.cancelAutoFocus();cam.autoFocus((ok,c)->{
                if(c==cam&&!shooting)try{c.cancelAutoFocus();}catch(RuntimeException ignored){}
            });}catch(RuntimeException ignored){}
        }
        protected void onResume(){super.onResume();active=true;if(preview.isAvailable())open();}
        protected void onPause(){active=false;release();super.onPause();}
        protected void onDestroy(){
            analysis.shutdownNow();
            reader.execute(()->{if(engine!=null)engine.recycle();});
            reader.shutdown();super.onDestroy();
        }
        public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){open();}
        public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}
        public void onSurfaceTextureUpdated(SurfaceTexture s){}
        public boolean onSurfaceTextureDestroyed(SurfaceTexture s){release();return true;}
        void release(){
            generation++;shutter.setEnabled(false);
            Camera c=cam;cam=null;
            if(c!=null){
                try{c.setPreviewCallbackWithBuffer(null);c.stopPreview();}catch(RuntimeException ignored){}
                c.release();
            }
        }
        Camera.Size choose(List<Camera.Size> sizes,int target,double ratio){
            Camera.Size best=null;double score=Double.MAX_VALUE;
            for(Camera.Size s:sizes){
                double rank=8*Math.abs((double)s.width/s.height-ratio)+Math.abs(Math.log((double)s.width/target));
                if(rank<score){best=s;score=rank;}
            }
            return best;
        }
        void open(){
            if(cam!=null||!active||!preview.isAvailable())return;
            try{
                Camera.CameraInfo info=new Camera.CameraInfo();int id=0;
                for(;id<Camera.getNumberOfCameras();id++){
                    Camera.getCameraInfo(id,info);if(info.facing==Camera.CameraInfo.CAMERA_FACING_BACK)break;
                }
                cam=Camera.open(id);shooting=false;
                int rotation=(info.orientation-getWindowManager().getDefaultDisplay().getRotation()*90+360)%360;
                Camera.Parameters params=cam.getParameters();
                Camera.Size size=choose(params.getSupportedPreviewSizes(),1600,4d/3);
                Camera.Size picture=choose(params.getSupportedPictureSizes(),3200,(double)size.width/size.height);
                params.setPreviewSize(size.width,size.height);params.setPictureSize(picture.width,picture.height);
                params.setPreviewFormat(ImageFormat.NV21);params.setPictureFormat(ImageFormat.JPEG);
                if(params.getSupportedAntibanding()!=null && params.getSupportedAntibanding().contains("auto"))params.setAntibanding("auto");
                params.setJpegQuality(98);params.setRotation(rotation);
                if(params.getSupportedFocusModes().contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))
                    params.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
                cam.setParameters(params);cam.setDisplayOrientation(rotation);
                int w=rotation%180==0?size.width:size.height,h=rotation%180==0?size.height:size.width;
                float fit=Math.min(stage.getWidth()/(float)w,stage.getHeight()/(float)h);
                frame.setLayoutParams(new FrameLayout.LayoutParams(Math.round(w*fit),Math.round(h*fit),Gravity.CENTER));
                cam.setPreviewTexture(preview.getSurfaceTexture());
                int token=++generation;
                cam.setPreviewCallbackWithBuffer((bytes,c)->{
                    if(c!=cam||bytes==null||shooting)return;
                    long now=android.os.SystemClock.elapsedRealtime();
                    if(!busy && now-last>=155){
                        busy=true;last=now;
                        byte[] copy=Arrays.copyOf(bytes,w*h);
                        analysis.execute(()->{
                            try{
                                byte[] gray=Detection.upright(copy,size.width,size.height,rotation);
                                Detection detected=new Detection(gray,previous,w,h);previous=gray;
                                runOnUiThread(()->update(token,detected,gray,w,h));
                            }finally{busy=false;}
                        });
                    }
                    try{c.addCallbackBuffer(bytes);}catch(RuntimeException ignored){}
                });
                for(int i=0;i<3;i++)cam.addCallbackBuffer(new byte[size.width*size.height*3/2]);
                cam.startPreview();shutter.setEnabled(true);
            }catch(Exception e){release();hint.setText("تعذر فتح الكاميرا. ارجع واختر صورة من الجهاز");}
        }
        int movement;
        void update(int token,Detection d,byte[] gray,int w,int h){
            if(token!=generation||shooting||!active)return;
            guide.result=d;guide.iw=w;guide.ih=h;
            if(d.moving){movement++;guide.verified.clear();}
            guide.invalidate();
            int q=d.quality();
            hint.setText(q==1?"ثبّت الجوال حتى تستقر الإطارات":q==2?"قرّب الكاميرا حتى تتضح الكتابة":q==3?"اضغط على المعاينة لضبط التركيز":"حاذِ القائمة داخل الصورة ثم اضغط التقاط");
            long now=android.os.SystemClock.elapsedRealtime();
            if(q==1||ocrBusy||failed||now-ocrTime<500)return;
            int epoch=movement;
            ocrBusy=true;ocrTime=now;
            reader.execute(()->{
                try{
                    if(engine==null){
                        File dir=prepareModels(this);
                        engine=new com.googlecode.tesseract.android.TessBaseAPI();
                        if(!engine.init(dir.getAbsolutePath()+"/","ara+eng"))throw new IOException();
                    }
                    List<Rect> hits=new ArrayList<>();
                    int[] rgb=new int[w*h];
                    for(int i=0;i<rgb.length;i++)rgb[i]=0xff000000|(gray[i]&255)*65793;
                    Bitmap page=Bitmap.createBitmap(rgb,w,h,Bitmap.Config.ARGB_8888);
                    try{
                        engine.setImage(page);engine.setPageSegMode(11);
                        engine.getUTF8Text();
                        com.googlecode.tesseract.android.ResultIterator it=engine.getResultIterator();
                        if(it!=null)try{
                            it.begin();
                            do{
                                String word=it.getUTF8Text(3);
                                if(word==null||it.confidence(3)<76)continue;
                                String letters=word.replaceAll("[^\\p{L}\\p{Nd}]","");
                                if(letters.length()<3||letters.matches("(.)\\1+"))continue;
                                Rect box=it.getBoundingRect(3);
                                if(box!=null&&box.width()>w/65 && box.height()>5 && box.height()<h/7)hits.add(box);
                            }while(it.next(3));
                        }finally{it.delete();}
                    }finally{page.recycle();}
                    runOnUiThread(()->{
                        if(token==generation&&movement==epoch&&!shooting){
                            guide.verified=hits;guide.verifiedAt=android.os.SystemClock.elapsedRealtime();guide.invalidate();
                        }
                    });
                }catch(Exception|LinkageError|OutOfMemoryError e){failed=true;}
                finally{ocrBusy=false;}
            });
        }
        void take(){
            if(cam==null||shooting)return;
            shooting=true;shutter.setEnabled(false);hint.setText("جارٍ التقاط الصورة…");
            final Camera current=cam;
            final boolean[] taken={false};
            Runnable snap=()->{
                if(taken[0]||cam!=current||!active)return;
                taken[0]=true;savePhoto();
            };
            try{cam.cancelAutoFocus();cam.autoFocus((ok,c)->snap.run());shutter.postDelayed(snap,1250);}
            catch(RuntimeException ex){snap.run();}
        }
        void savePhoto(){
            try{
                cam.takePicture(null,null,(data,c)->{
                    if(c!=cam)return;
                    try(FileOutputStream file=new FileOutputStream(new File(getCacheDir(),"visit.jpg"))){
                        file.write(data);setResult(RESULT_OK,new Intent().putExtra("split",split));
                    }catch(Exception e){setResult(RESULT_CANCELED);}
                    finish();
                });
            }catch(RuntimeException e){release();open();}
        }
    }
    LinearLayout draftArea;
    final ArrayList<String[]> drafts=new ArrayList<>();
    final ArrayList<EditText[]> inputs=new ArrayList<>();
    boolean reading;
    TextView note;
    View cameraButton,confirm;
    File photo(){return new File(getCacheDir(),"visit.jpg");}
    void capture(){
        if(reading)return;
        if(checkSelfPermission(android.Manifest.permission.CAMERA)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.CAMERA},73);return;
        }
        photo().delete();
        startActivityForResult(new Intent(this,LiveCamera.class).putExtra("laptop",laptop),71);
    }
    public void onRequestPermissionsResult(int request,String[] names,int[] grants){
        super.onRequestPermissionsResult(request,names,grants);
        if(request==73 && screen==7){
            if(grants.length>0 && grants[0]==0)capture();
            else note.setText("اسمح باستخدام الكاميرا من الإعدادات أو اختر صورة من الجهاز");
        }
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code!=71 && code!=72)return;

        if(result!=RESULT_OK || screen!=7){photo().delete();return;}
        split=code==71&&data!=null?data.getFloatExtra("split",.5f):.5f;
        Uri picked=code==72&&data!=null?data.getData():null;
        reading=true;setBusy(true);
        note.setText(laptop?"جارٍ قراءة أعلى الشاشة وأسفلها…":"جارٍ فصل الزيارات وقراءة البيانات…");
        String[] output={"",""};
        new Thread(()->{
            ArrayList<String[]> found=new ArrayList<>();
            try{
                if(picked!=null){
                    try(InputStream in=getContentResolver().openInputStream(picked);FileOutputStream out=new FileOutputStream(photo())){
                        byte[] buf=new byte[32768];int n;
                        while((n=in.read(buf))!=-1)out.write(buf,0,n);
                    }
                }
                found.addAll(recognize(output));
            }catch(Exception|LinkageError|OutOfMemoryError ex){}
            finally{photo().delete();}
            runOnUiThread(()->{
                reading=false;
                if(isDestroyed()||isFinishing()||screen!=7)return;
                setBusy(false);
                if(laptop){
                    blocks=output;
                    upper.setText(blocks[0]);lower.setText(blocks[1]);review.setVisibility(View.VISIBLE);
                    if(found.isEmpty()){
                        note.setText(blocks[0].isEmpty()&&blocks[1].isEmpty()?"لم يتضح النص. قرّب الكاميرا وأعد المحاولة":"راجع النصين أو انسخهما، ثم اضغط تعبئة الجدول");
                        return;
                    }
                }
                if(found.isEmpty()){note.setText("لم تتضح الزيارات. قرّب الكاميرا وأظهر الجهة اليمنى كاملة.");return;}
                drafts.clear();drafts.addAll(found);renderDraft();
                note.setText("عدد الزيارات المقروءة "+found.size()+" • راجع البيانات قبل الحفظ");
            });
        }).start();
    }
    void setBusy(boolean busy){
        mode.setEnabled(!busy);cameraButton.setEnabled(!busy);confirm.setEnabled(!busy);
        for(EditText[] fields:inputs)for(EditText cell:fields)cell.setEnabled(!busy);
    }
    static synchronized File prepareModels(android.content.Context context) throws IOException{
        File base=new File(context.getFilesDir(),"ocr4"),dir=new File(base,"tessdata");dir.mkdirs();
        for(String lang:new String[]{"ara","eng"}){
            File model=new File(dir,lang+".traineddata");
            if(!model.exists()){
                File temp=new File(dir,lang+".tmp");
                try(InputStream in=context.getAssets().open(model.getName());FileOutputStream out=new FileOutputStream(temp)){
                    byte[] bytes=new byte[32768];int n;
                    while((n=in.read(bytes))!=-1)out.write(bytes,0,n);
                }
                if(!temp.renameTo(model))throw new IOException();
            }
        }
        return base;
    }
    ArrayList<String[]> recognize(String[] output) throws IOException{
        File base=prepareModels(this);
        String path=photo().getAbsolutePath();
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inJustDecodeBounds=true;BitmapFactory.decodeFile(path,opts);
        opts.inSampleSize=1;while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>2700)opts.inSampleSize*=2;
        opts.inJustDecodeBounds=false;opts.inPreferredConfig=Bitmap.Config.ARGB_8888;
        int orientation=new android.media.ExifInterface(path).getAttributeInt("Orientation",1);
        Bitmap bitmap=BitmapFactory.decodeFile(path,opts);
        if(bitmap==null)throw new IOException();
        int degrees=orientation==6?90:orientation==8?270:orientation==3?180:0;
        if(degrees!=0){
            Matrix matrix=new Matrix();matrix.postRotate(degrees);
            Bitmap rotated=Bitmap.createBitmap(bitmap,0,0,bitmap.getWidth(),bitmap.getHeight(),matrix,true);
            bitmap.recycle();bitmap=rotated;
        }
        try{
            if(!laptop)return extract(bitmap,base);
            readScreen(bitmap,base,output);
            if((output[0]+output[1]).contains("تخزين")){
                ArrayList<String[]> rows=extract(bitmap,base);
                if(!rows.isEmpty())return rows;
            }
            return fromBlocks(output[0],output[1]);
        }finally{bitmap.recycle();}
    }
    static class Bands {
        static ArrayList<int[]> find(byte[] pixels,int w,int h){
            ArrayList<int[]> lines=new ArrayList<>();
            int a=w*59/100,b=w*90/100, gap=Math.max(2,w/330), start=-1,last=-1;
            for(int y=0;y<=h;y++){
                int count=0;
                if(y<h)for(int x=a;x<b;x++){
                    int k=y*w+x,d=w/90, value=pixels[k]&255;
                    if((pixels[k-d]&255)-value>16 && (pixels[k+d]&255)-value>16)count++;
                }
                if(count>=Math.max(4,w/150)){
                    if(start<0)start=y;
                    last=y;
                }else if(start>=0 && (y-last>gap || y==h)){
                    if(last-start>=w/230 && last-start<w/23)lines.add(new int[]{start,last});
                    start=-1;
                }
            }
            return lines;
        }
        static int[] bounds(byte[] p,int w,int h,int[] line){
            int l=w*59/100,r=w*90/100,y1=Math.max(0,line[0]-w/110),y2=Math.min(h,line[1]+w/110);
            int first=r,end=l;
            for(int x=r;x>=l;x--){
                boolean ink=false;
                for(int y=line[0];y<=line[1];y++){
                    int k=y*w+x;
                    if((p[k-w/90]&255)-(p[k]&255)>18 && (p[k+w/90]&255)-(p[k]&255)>18){ink=true;break;}
                }
                if(ink){if(first<r && first-x>w/85)break;first=x;end=Math.max(x,end);}
            }
            if(end-first<w/23)first=l;
            return new int[]{Math.max(0,Math.min(first-w/140,w*76/100)),y1,Math.min(w,r+w/200),y2};
        }
        static byte[] crop(byte[] p,int w,int[] box){
            int x0=box[0],y0=box[1],width=box[2]-x0,height=box[3]-y0;
            byte[] out=new byte[width*height];
            for(int x=0;x<width;x++){
                int light=0;
                for(int y=0;y<height;y++)light=Math.max(light,p[(y+y0)*w+x+x0]&255);
                for(int y=0;y<height;y++){
                    int v=p[(y+y0)*w+x+x0]&255;
                    out[y*width+x]=(byte)Math.max(0,Math.min(255,283-4*(light-v)));
                }
            }
            return out;
        }
    }
    static String readBand(com.googlecode.tesseract.android.TessBaseAPI api,byte[] p,int w,int h,int[] line){
        int[] b=Bands.bounds(p,w,h,line);
        byte[] gray=Bands.crop(p,w,b);
        int[] rgb=new int[gray.length];
        for(int i=0;i<rgb.length;i++)rgb[i]=0xff000000|(gray[i]&255)*65793;
        Bitmap small=Bitmap.createBitmap(rgb,b[2]-b[0],b[3]-b[1],Bitmap.Config.ARGB_8888);
        Bitmap large=Bitmap.createScaledBitmap(small,small.getWidth()*3,small.getHeight()*3,true);
        small.recycle();
        try{
            api.setImage(large);api.setPageSegMode(7);
            String raw=api.getUTF8Text();
            return raw==null?"":raw.replaceAll("[\u200e\u200f\u202a-\u202eـ]","").trim();
        }finally{large.recycle();}
    }
    static String digits(String text){
        StringBuilder s=new StringBuilder();
        for(char c:text.toCharArray()){
            int d=Character.digit(c,10);if(d>=0)s.append(d);
        }
        return s.toString();
    }
    static String cleanArabic(String s,boolean city){
        if(s.matches(".*(تخزين|المعلومات|الأهمية|الهاتف|\\bالحي\\b|المملكة|المواقع|خارج).*"))return "";
        if(city)s=s.replaceFirst("^.*?(?:المدين[ةه]|[:：])[:： ]*","");
        if(!city && s.contains("المدين"))return "";
        s=s.replaceAll("[^ء-ي ]"," ").replaceAll(" +"," ").trim();
        return s.length()<2 || s.length()>64?"":s;
    }
    ArrayList<String[]> extract(Bitmap original,File base) throws IOException{
        ArrayList<String[]> result=new ArrayList<>();
        int w=1152,h=Math.max(1,Math.min(3600,Math.round(original.getHeight()*1152f/original.getWidth())));
        Bitmap bmp=Bitmap.createScaledBitmap(original,w,h,true);
        byte[] p=new byte[w*h];int[] row=new int[w];
        for(int y=0;y<h;y++){
            bmp.getPixels(row,0,w,0,y,w,1);
            for(int x=0;x<w;x++){
                int v=row[x];p[y*w+x]=(byte)((54*((v>>16)&255)+183*((v>>8)&255)+19*(v&255))>>8);
            }
        }
        if(bmp!=original)bmp.recycle();
        ArrayList<int[]> lines=Bands.find(p,w,h);
        com.googlecode.tesseract.android.TessBaseAPI api=new com.googlecode.tesseract.android.TessBaseAPI();
        try{
            String dir=base.getAbsolutePath()+"/";
            if(!api.init(dir,"eng"))throw new IOException();
            String[] nums=new String[lines.size()];
            for(int i=0;i<lines.size();i++)nums[i]=digits(readBand(api,p,w,h,lines.get(i)));
            if(!api.init(dir,"ara"))throw new IOException();
            Set<String> seen=new HashSet<>();
            for(int i=1;i+1<lines.size();i++){
                String id=nums[i];
                if(!id.matches("7[0-9]{6}") || seen.contains(id))continue;
                int y=lines.get(i)[0],gap=lines.get(i+1)[0]-y;
                if(gap<12 || gap>110 || y-lines.get(i-1)[0]>100)continue;
                String cityText=readBand(api,p,w,h,lines.get(i+1));
                String mobile="";
                if(i+2<lines.size() && lines.get(i+2)[0]-y<gap*3 && nums[i+2].matches("05[0-9]{8}"))mobile=nums[i+2];
                if(mobile.isEmpty() && !cityText.contains("مدين"))continue;
                String name=cleanArabic(readBand(api,p,w,h,lines.get(i-1)),false);
                result.add(new String[]{name,cleanArabic(cityText,true),id,mobile});
                seen.add(id);
            }
            if(result.isEmpty()){
                api.setImage(original);api.setPageSegMode(6);
                String first=api.getUTF8Text();
                if(first==null || first.contains("تخزين") || first.contains("الأهمية"))return result;
                String[] single=Reader.parse(first);
                if(!single[0].isEmpty() && !single[2].isEmpty()){
                    java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?<![0-9])7[0-9]{6}(?![0-9])").matcher(first);
                    result.add(new String[]{single[0],single[1],m.find()?m.group():"",single[2]});
                }
            }
            return result;
        }finally{api.recycle();}
    }
    boolean laptop=true;
    float split=.5f;
    EditText upper,lower;
    LinearLayout review;
    String[] blocks={"",""};
    CheckBox mode;
    void reviewPanel(){
        review=new LinearLayout(this);review.setOrientation(LinearLayout.VERTICAL);
        add(review,-1,8);
        for(int n=0;n<2;n++){
            review.addView(text(n==0?"النص العلوي":"النص السفلي",15,GREEN));
            EditText area=new EditText(this);
            area.setGravity(Gravity.TOP|Gravity.RIGHT);area.setTextColor(INK);area.setTextSize(16);
            area.setPadding(dp(12),dp(10),dp(12),dp(10));area.setBackground(fieldBox(false));
            area.setMinLines(2);area.setMaxLines(8);area.setText(blocks[n]);
            area.setHint("لم يتضح النص، يمكنك إدخاله هنا");
            review.addView(area,-1,-2);
            if(n==0)upper=area;else lower=area;
        }
        LinearLayout buttons=line();
        buttons.addView(action("نسخ النص",PALE,GREEN,v->{
            android.content.ClipboardManager clip=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            clip.setPrimaryClip(ClipData.newPlainText("نص الشاشة",upper.getText()+"\n"+lower.getText()));
        }),new LinearLayout.LayoutParams(0,dp(54),1));
        buttons.addView(action("تعبئة الجدول",GREEN,WHITE,v->{
            ArrayList<String[]> proposed=fromBlocks(upper.getText().toString(),lower.getText().toString());
            if(proposed.isEmpty()){note.setText("لم أجد بيانات زيارة واضحة. راجع النص وأضف عناوين الحقول.");return;}
            drafts.clear();drafts.addAll(proposed);renderDraft();draftArea.requestFocus();
        }),new LinearLayout.LayoutParams(0,dp(54),1));
        review.addView(buttons);review.setVisibility(blocks[0].isEmpty()&&blocks[1].isEmpty()?View.GONE:View.VISIBLE);
    }
    static String[] fieldsFrom(String text){
        StringBuilder formatted=new StringBuilder();
        for(char c:text.toCharArray()){
            int d=Character.digit(c,10);
            formatted.append(d<0?c:(char)('0'+d));
        }
        String raw=formatted.toString().replaceAll("[\u200e\u200f\u202a-\u202e]","");
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?<![0-9])7[0-9]{6}(?![0-9])").matcher(raw);
        String id=m.find()?m.group():"";
        String[] parsed=Reader.parse(raw);
        boolean labelled=raw.matches("(?isu).*(?:الاسم|الإسم|اسم المستفيد|المدين[ةه]|name|city).*");
        if(!labelled && id.isEmpty()&&parsed[2].isEmpty())parsed[0]=parsed[1]="";
        if(parsed[0].contains("تخزين")||parsed[0].contains("المعلومات"))parsed[0]="";
        return new String[]{parsed[0],parsed[1],id,parsed[2]};
    }
    static ArrayList<String[]> fromBlocks(String top,String bottom){
        ArrayList<String[]> result=new ArrayList<>();
        String[] a=fieldsFrom(top),b=fieldsFrom(bottom);
        boolean distinct=false;
        for(int i:new int[]{0,2,3})if(!a[i].isEmpty()&&!b[i].isEmpty()&&!a[i].equals(b[i]))distinct=true;
        if(distinct){result.add(a);result.add(b);}
        else{
            String[] merged=fieldsFrom(top+"\n"+bottom);
            for(int i=0;i<4;i++)if(merged[i].isEmpty())merged[i]=a[i].isEmpty()?b[i]:a[i];
            if(!String.join("",merged).isEmpty())result.add(merged);
        }
        return result;
    }
    static int scoreText(String raw,int confidence){
        String[] fields=fieldsFrom(raw);
        int points=0;
        for(String field:fields)if(!field.isEmpty())points+=35;
        return points+confidence+Math.min(20,raw.trim().length()/4);
    }
    void readScreen(Bitmap bitmap,File base,String[] result)throws IOException{
        com.googlecode.tesseract.android.TessBaseAPI api=new com.googlecode.tesseract.android.TessBaseAPI();
        try{
            if(!api.init(base.getAbsolutePath()+"/","ara+eng"))throw new IOException();
            int w=bitmap.getWidth(),h=bitmap.getHeight();
            int cut=Math.max(1,Math.min(h-1,Math.round(h*split)));
            for(int n=0;n<2;n++){
                Bitmap region=Bitmap.createBitmap(bitmap,0,n==0?0:cut,w,n==0?cut:h-cut);
                int width=Math.min(2800,Math.max(w,1850));
                int height=Math.max(1,Math.round((float)region.getHeight()*width/w));
                Bitmap adjusted=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
                Canvas canvas=new Canvas(adjusted);
                Paint ink=new Paint(Paint.FILTER_BITMAP_FLAG);
                int[] sample=new int[100];Bitmap thumb=Bitmap.createScaledBitmap(region,10,10,true);
                thumb.getPixels(sample,0,10,0,0,10,10);
                int mean=0;for(int c:sample)mean+=Color.green(c);
                float k=mean<11000?-1.35f:1.35f,b=128-128*k;
                float r=.299f*k,g=.587f*k,bl=.114f*k;
                ink.setColorFilter(new ColorMatrixColorFilter(new float[]{r,g,bl,0,b,r,g,bl,0,b,r,g,bl,0,b,0,0,0,1,0}));
                canvas.drawBitmap(region,null,new Rect(0,0,width,height),ink);
                if(region!=bitmap)region.recycle();
                try{
                    api.setImage(adjusted);api.setPageSegMode(6);
                    String value=api.getUTF8Text();
                    if(value==null||value.trim().length()<3){api.setPageSegMode(11);value=api.getUTF8Text();}
                    String best=value==null?"":value.trim();
                    int score=scoreText(best,api.meanConfidence());
                    for(int target:new int[]{1440,900}){
                        Bitmap alt=Bitmap.createScaledBitmap(adjusted,target,Math.max(1,height*target/width),true);
                        try{
                            api.setImage(alt);api.setPageSegMode(6);
                            String trial=api.getUTF8Text();
                            if(trial==null||trial.trim().isEmpty())continue;
                            int rank=scoreText(trial,api.meanConfidence());
                            if(rank>score){best=trial.trim();score=rank;}
                        }finally{if(alt!=adjusted)alt.recycle();}
                    }
                    result[n]=best;
                }finally{adjusted.recycle();}
            }
        }finally{api.recycle();}
    }
    void scanTable(){
        cameraButton=new View(this){
            protected void onDraw(Canvas c){
                c.translate(getWidth()/2f,getHeight()/2f);
                Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(WHITE);
                p.setStrokeWidth(dp(2));p.setStyle(Paint.Style.STROKE);
                c.drawRoundRect(new RectF(-dp(19),-dp(11),dp(19),dp(15)),dp(5),dp(5),p);
                c.drawCircle(0,dp(2),dp(8),p);
                c.drawLines(new float[]{-dp(10),-dp(11),-dp(7),-dp(16),-dp(7),-dp(16),dp(7),-dp(16),dp(7),-dp(16),dp(10),-dp(11)},p);
            }
        };
        cameraButton.setElevation(dp(3));cameraButton.setBackground(panel(NIGHT,24));
        cameraButton.setContentDescription("تصوير بيانات زيارة");
        cameraButton.setOnClickListener(v->capture());
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(72));
        cp.gravity=Gravity.CENTER_HORIZONTAL;body.addView(cameraButton,cp);
        mode=new CheckBox(this);mode.setText("وضع اللابتوب • أعلى وأسفل");mode.setTextColor(INK);
        mode.setChecked(laptop);add(mode,50,6);
        note=text(laptop?"ضع الخط بين النصين عند التصوير":"صوّر قائمة الزيارات كاملة",13,GREEN);add(note,-1,4);
        mode.setOnCheckedChangeListener((v,on)->{
            laptop=on;note.setText(on?"ضع الخط بين النصين عند التصوير":"صوّر قائمة الزيارات كاملة");
            review.setVisibility(on&&(!blocks[0].isEmpty()||!blocks[1].isEmpty())?View.VISIBLE:View.GONE);
        });
        add(action("اختيار صورة من الجهاز",PALE,GREEN,v->{
            if(reading)return;
            try{startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"),72);}
            catch(RuntimeException e){note.setText("تعذّر فتح الصور");}
        }),48,6);
        reviewPanel();
        draftArea=new LinearLayout(this);draftArea.setOrientation(LinearLayout.VERTICAL);add(draftArea,-1,8);
        renderDraft();
        confirm=action("حفظ الزيارات",GREEN,WHITE,v->saveScan());add(confirm,52,12);
        try{
            JSONArray saved=rows();
            if(saved.length()>0){
                add(text("الزيارات المحفوظة",16,INK),-1,22);

                for(int j=saved.length()-1;j>=0;j--){
                    JSONObject r=saved.getJSONObject(j);
                    String[] values={r.optString("person"),r.optString("city"),r.optString("num"),r.optString("phone")};
                    pairs(recordCard(body,0),values,null);
                }
            }
        }catch(JSONException e){note.setText("تعذّر عرض السجل");}
    }
    LinearLayout line(){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);return row;
    }
    final String[] titles={"الاسم","المدينة","رقم الزيارة","رقم الجوال"};
    LinearLayout recordCard(LinearLayout parent,int number){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg=panel(0xfff4f8f7,20);bg.setStroke(dp(1),0xffdfece6);
        card.setBackground(bg);card.setPadding(dp(11),dp(12),dp(11),dp(14));
        LinearLayout.LayoutParams space=new LinearLayout.LayoutParams(-1,-2);space.topMargin=dp(12);
        parent.addView(card,space);
        if(number>0){
            TextView tag=text("زيارة  "+number,14,GREEN);tag.setGravity(Gravity.RIGHT);card.addView(tag);
        }
        return card;
    }
    void pairs(LinearLayout card,String[] values,EditText[] cells){
        boolean edit=cells!=null;
        boolean compact=getResources().getConfiguration().screenWidthDp<355||getResources().getConfiguration().fontScale>1.18f;
        LinearLayout line=null;
        for(int i=0;i<4;i++){
            if(i%2==0||compact){line=line();card.addView(line,-1,-2);}
            LinearLayout group=new LinearLayout(this);group.setOrientation(LinearLayout.VERTICAL);
            group.setPadding(dp(3),dp(8),dp(3),dp(2));
            TextView name=text(titles[i]+(edit&&i==0?" *":""),13,0xff42655f);
            name.setGravity(Gravity.RIGHT);group.addView(name);
            if(edit){
                EditText f=new EditText(this);cells[i]=f;f.setTextSize(15);f.setTextColor(INK);
                f.setContentDescription(titles[i]);f.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);
                if(i>=2){f.setInputType(InputType.TYPE_CLASS_NUMBER);f.setTextDirection(View.TEXT_DIRECTION_LTR);}
                f.setText(values[i]);f.setBackground(panel(WHITE,12));f.setMinHeight(dp(52));f.setPadding(dp(7),dp(6),dp(7),dp(6));group.addView(f);
            }else{
                TextView value=text(values[i].isEmpty()?"—":values[i],16,INK);value.setGravity(Gravity.RIGHT);
                value.setTextIsSelectable(true);group.addView(value);
            }
            line.addView(group,new LinearLayout.LayoutParams(0,-2,1));
        }
    }
    void renderDraft(){
        draftArea.removeAllViews();inputs.clear();
        if(drafts.isEmpty())drafts.add(new String[]{"","","",""});
        for(String[] data:drafts){
            EditText[] cells=new EditText[4];inputs.add(cells);
            pairs(recordCard(draftArea,inputs.size()),data,cells);
        }
    }
    void saveScan(){
        remember();
        try{
            JSONArray all=rows();Set<String> known=new HashSet<>();
            for(int j=0;j<all.length();j++)known.add(digits(all.getJSONObject(j).optString("num")));
            int added=0,skipped=0;
            for(int j=0;j<drafts.size();j++){
                String[] d=drafts.get(j);
                if(d[0].isEmpty()&&d[1].isEmpty()&&d[2].isEmpty()&&d[3].isEmpty())continue;
                if(d[0].isEmpty()){inputs.get(j)[0].setError("الاسم مطلوب");inputs.get(j)[0].requestFocus();return;}
                String id=digits(d[2]);
                if(!id.isEmpty()&&!id.matches("7[0-9]{6}")){inputs.get(j)[2].setError("رقم الزيارة ٧ خانات يبدأ بـ٧");inputs.get(j)[2].requestFocus();return;}
                if(!id.isEmpty()&&!known.add(id)){skipped++;continue;}
                all.put(new JSONObject().put("person",d[0]).put("city",d[1]).put("phone",d[3]).put("num",id).put("time",System.currentTimeMillis()));
                added++;
            }
            if(added==0){note.setText(skipped>0?"أرقام الزيارات محفوظة مسبقًا":"أدخل بيانات الزيارة");return;}
            if(getSharedPreferences("visits",0).edit().putString("rows",all.toString()).commit()){
                inputs.clear();drafts.clear();upper.setText("");lower.setText("");show(7);
                if(skipped>0)note.setText("تم تجاوز الزيارات المكررة وعددها "+skipped);
                return;
            }
        }catch(JSONException ignored){}
        note.setText("تعذّر حفظ الزيارات");
    }
    public void onBackPressed(){
        if(screen==7){if(!reading)show(scanOrigin);return;}
        if(menu!=null&&menu.getVisibility()==View.VISIBLE)menu.setVisibility(View.GONE);
        else if(screen==0)super.onBackPressed();
        else if(screen==2)minimizeForm();
        else show(screen>=4?3:screen==3?libraryOrigin:0);
    }
}
