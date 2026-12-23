package sa.mosaedi.visits;

import android.app.Activity;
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
    static final int GREEN=0xff006957, INK=0xff123835, MINT=0xffc3ff97, WHITE=0xffffffff;
    final String[] periods={"زيارات اليوم","زيارات الأسبوع","زيارات الشهر"};
    int screen;
    int libraryOrigin=2;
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
    final String[] draft={"","",""};
    int choice;
    EditText[] fields=new EditText[3];
    Spinner program;
    static final int NIGHT=0xff062f32, PALE=0xffedf5f1, GOLD=0xffffdc96;

    class Landscape extends View {
        boolean full;
        Landscape(boolean full){super(MainActivity.this);this.full=full;}
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new LinearGradient(0,0,w,h,NIGHT,0xff05786a,Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p);p.setShader(null);
            Random rand=new Random(42);
            for(int i=0;i<(full?90:30);i++){
                p.setColor(i%4==0?0x93ffdfa3:0x55ffffff);
                c.drawCircle(rand.nextFloat()*w,rand.nextFloat()*h*.75f,dp(1)*(.4f+rand.nextFloat()),p);
            }
            float x=w*(full?.5f:.31f),y=h*(full?.34f:.52f);
            float r=full?Math.min(w*.14f,h*.115f):dp(17);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));
            for(int i=1;i<12;i++){
                p.setColor(Color.argb(65-i*5,213,254,217));
                c.drawCircle(x,y,r*(1.1f+i*.45f),p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(GOLD); c.drawCircle(x,y,r,p);
            if(full){
                p.setColor(NIGHT);p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(r*.11f);p.setStrokeCap(Paint.Cap.ROUND);
                Path mark=new Path();mark.moveTo(x-.44f*r,y);mark.lineTo(x-.1f*r,y+.31f*r);
                mark.lineTo(x+.46f*r,y-.35f*r);c.drawPath(mark,p);
                p.setStyle(Paint.Style.FILL);
            }
            int[] layers={0xff359a83,0xff137965,0xff075753,0xff063d40};
            for(int i=0;i<4;i++){
                float base=h*(.62f+i*.09f);
                Path curve=new Path();curve.moveTo(0,h);curve.lineTo(0,base);
                float amplitude=h*(i%2==0?.17f:-.17f);
                curve.cubicTo(.33f*w,base-amplitude,.62f*w,base+amplitude,w,base-.05f*h);
                curve.lineTo(w,h);curve.close();p.setColor(layers[i]);c.drawPath(curve,p);
            }
        }
    }
    void remember(){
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
        state.putInt("count",drafts.size());for(int i=0;i<drafts.size();i++)state.putStringArray("s"+i,drafts.get(i));
        state.putInt("origin",libraryOrigin);state.putInt("choice",choice);state.putInt("screen",screen);
    }
    void show(int page){
        remember();
        View focus=getCurrentFocus();
        if(focus!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(focus.getWindowToken(),0);
        boolean expanding=screen==1 && page==2;
        if(page==3 && (screen==1 || screen==2))libraryOrigin=screen;
        screen=page; menu=null;
        FrameLayout root=new FrameLayout(this);
        root.setFitsSystemWindows(true);root.setBackgroundColor(NIGHT);
        setContentView(root);
        if(page==0){
            root.addView(new Landscape(true));
            Button enter=action("دخول",GOLD,NIGHT,v->show(2));
            FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(dp(218),dp(62),Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
            pos.bottomMargin=dp(78);root.addView(enter,pos);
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
        t.rightMargin=dp(25);t.leftMargin=dp(95);t.bottomMargin=dp(20);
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
        add(header,152,0);
        LinearLayout sheet=new LinearLayout(this);sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(panel(WHITE,26));sheet.setPadding(dp(19),dp(16),dp(19),dp(22));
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
        visits.setBackground(panel(WHITE,30));
        visits.setContentDescription("زياراتي");
        visits.setFocusable(true);
        Symbol calendar=new Symbol(2);
        calendar.setBackground(panel(0xffd8f4e8,26));
        visits.addView(calendar,dp(78),dp(78));
        TextView caption=text("زياراتي",23,INK);
        caption.setPadding(0,dp(8),0,0);visits.addView(caption);
        visits.setOnClickListener(v->show(7));
        FrameLayout.LayoutParams card=new FrameLayout.LayoutParams(dp(196),dp(182),Gravity.CENTER);
        card.bottomMargin=dp(34);home.addView(visits,card);
        Button plus=action("+",GREEN,WHITE,v->show(2));
        plus.setContentDescription("فتح نموذج إضافة زيارة");
        plus.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,42);
        plus.setIncludeFontPadding(false);plus.setGravity(Gravity.CENTER);
        plus.setBackground(panel(GREEN,40));
        FrameLayout.LayoutParams position=new FrameLayout.LayoutParams(dp(78),dp(78),Gravity.BOTTOM|Gravity.LEFT);
        position.leftMargin=dp(22);position.bottomMargin=dp(24);
        home.addView(plus,position);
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
        bg.setCornerRadius(dp(17));submit.setBackground(bg);add(submit,58,22);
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
                    if(!r.optString(k).isEmpty())s+="\n"+(k.equals("num")?"رقم الزيارة ":"")+r.optString(k);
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
    public static class Capture extends ContentProvider {
        public boolean onCreate(){return true;}
        public String getType(Uri uri){return "image/jpeg";}
        public Uri insert(Uri u,ContentValues c){throw new UnsupportedOperationException();}
        public int update(Uri u,ContentValues v,String q,String[] a){return 0;}
        public int delete(Uri u,String q,String[] a){return 0;}
        public android.database.Cursor query(Uri u,String[] projection,String q,String[] a,String order){
            android.database.MatrixCursor c=new android.database.MatrixCursor(new String[]{"_display_name","_size"});
            c.addRow(new Object[]{"visit.jpg",new File(getContext().getCacheDir(),"visit.jpg").length()});
            return c;
        }
        public android.os.ParcelFileDescriptor openFile(Uri uri,String mode) throws FileNotFoundException{
            if(!"/visit.jpg".equals(uri.getPath()))throw new FileNotFoundException();
            return android.os.ParcelFileDescriptor.open(new File(getContext().getCacheDir(),"visit.jpg"),
                android.os.ParcelFileDescriptor.parseMode(mode));
        }
    }
    LinearLayout draftArea;
    final ArrayList<String[]> drafts=new ArrayList<>();
    final ArrayList<EditText[]> inputs=new ArrayList<>();
    boolean reading;
    TextView note;
    View cameraButton,confirm;
    File photo(){return new File(getCacheDir(),"visit.jpg");}
    Uri output(){return Uri.parse("content://"+getPackageName()+".capture/visit.jpg");}
    void capture(){
        if(reading)return;
        photo().delete();
        Intent intent=new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
        intent.putExtra(android.provider.MediaStore.EXTRA_OUTPUT,output());
        intent.setClipData(ClipData.newRawUri("visit",output()));
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivityForResult(intent,71);}
        catch(RuntimeException e){note.setText("تعذّر فتح الكاميرا. يمكنك تعبئة الصف يدويًا.");}
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code!=71 && code!=72)return;
        if(code==71)revokeUriPermission(output(),3);
        if(result!=RESULT_OK || screen!=7){photo().delete();return;}
        Uri picked=code==72&&data!=null?data.getData():null;
        reading=true;setBusy(true);
        note.setText("جارٍ فصل الزيارات وقراءة البيانات…");
        new Thread(()->{
            ArrayList<String[]> found=new ArrayList<>();
            try{
                if(picked!=null){
                    try(InputStream in=getContentResolver().openInputStream(picked);FileOutputStream out=new FileOutputStream(photo())){
                        byte[] buf=new byte[32768];int n;
                        while((n=in.read(buf))!=-1)out.write(buf,0,n);
                    }
                }
                found.addAll(recognize());
            }catch(Exception|LinkageError|OutOfMemoryError ex){}
            finally{photo().delete();}
            runOnUiThread(()->{
                reading=false;
                if(isDestroyed()||isFinishing()||screen!=7)return;
                setBusy(false);
                if(found.isEmpty()){note.setText("لم تتضح الزيارات. قرّب الكاميرا وأظهر الجهة اليمنى كاملة.");return;}
                drafts.clear();drafts.addAll(found);renderDraft();
                note.setText("عدد الزيارات المقروءة "+found.size()+" • راجع البيانات قبل الحفظ");
            });
        }).start();
    }
    void setBusy(boolean busy){
        cameraButton.setEnabled(!busy);confirm.setEnabled(!busy);
        for(EditText[] fields:inputs)for(EditText cell:fields)cell.setEnabled(!busy);
    }
    ArrayList<String[]> recognize() throws IOException{
        File base=new File(getFilesDir(),"ocr4"),dir=new File(base,"tessdata");dir.mkdirs();
        for(String lang:new String[]{"ara","eng"}){
            File model=new File(dir,lang+".traineddata");
            if(!model.exists()){
                File temp=new File(dir,lang+".tmp");
                try(InputStream in=getAssets().open(model.getName());FileOutputStream out=new FileOutputStream(temp)){
                    byte[] bytes=new byte[32768];int n;
                    while((n=in.read(bytes))!=-1)out.write(bytes,0,n);
                }
                if(!temp.renameTo(model))throw new IOException();
            }
        }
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
        try{return extract(bitmap,base);}finally{bitmap.recycle();}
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
    String readBand(com.googlecode.tesseract.android.TessBaseAPI api,byte[] p,int w,int h,int[] line){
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
        cameraButton.setBackground(panel(GREEN,24));
        cameraButton.setContentDescription("تصوير بيانات زيارة");
        cameraButton.setOnClickListener(v->capture());
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(dp(76),dp(72));
        cp.gravity=Gravity.CENTER_HORIZONTAL;body.addView(cameraButton,cp);
        note=text("صوّر القائمة كاملة مع إظهار أرقام الزيارات بوضوح",13,GREEN);add(note,-1,10);
        add(action("اختيار صورة من الجهاز",PALE,GREEN,v->{
            if(reading)return;
            try{startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"),72);}
            catch(RuntimeException e){note.setText("تعذّر فتح الصور");}
        }),48,6);
        draftArea=new LinearLayout(this);draftArea.setOrientation(LinearLayout.VERTICAL);add(draftArea,-1,8);
        renderDraft();
        confirm=action("حفظ الزيارات",GREEN,WHITE,v->saveScan());add(confirm,52,12);
        try{
            JSONArray saved=rows();
            if(saved.length()>0){
                add(text("الزيارات المحفوظة",16,INK),-1,22);
                LinearLayout table=grid(body);
                for(int j=saved.length()-1;j>=0;j--){
                    JSONObject r=saved.getJSONObject(j);
                    String[] values={r.optString("person"),r.optString("city"),r.optString("num"),r.optString("phone")};
                    LinearLayout row=line();row.setBackground(panel(j%2==0?PALE:WHITE,8));
                    for(int i=0;i<4;i++){
                        TextView v=text(values[i].isEmpty()?"—":values[i],14,INK);
                        v.setPadding(2,dp(12),2,dp(12));cell(row,v,i);
                    }
                    table.addView(row);
                }
            }
        }catch(JSONException e){note.setText("تعذّر عرض السجل");}
    }
    LinearLayout line(){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);return row;
    }
    final String[] titles={"الاسم","المدينة","رقم الزيارة","رقم الجوال"};
    void cell(LinearLayout row,View v,int i){
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(dp(new int[]{144,96,104,130}[i]),-2);
        params.setMargins(2,0,2,0);row.addView(v,params);
    }
    LinearLayout grid(LinearLayout parent){
        HorizontalScrollView scroll=new HorizontalScrollView(this);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.setScrollbarFadingEnabled(false);
        LinearLayout grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(grid);parent.addView(scroll,-1,-2);
        LinearLayout header=line();header.setBackground(panel(NIGHT,10));
        for(int i=0;i<4;i++)cell(header,text(titles[i],14,WHITE),i);
        grid.addView(header,-1,dp(44));return grid;
    }
    void renderDraft(){
        draftArea.removeAllViews();inputs.clear();
        if(drafts.isEmpty())drafts.add(new String[]{"","","",""});
        LinearLayout table=grid(draftArea);
        for(String[] data:drafts){
            LinearLayout row=line();EditText[] fields=new EditText[4];
            for(int i=0;i<4;i++){
                EditText f=new EditText(this);fields[i]=f;
                f.setContentDescription(titles[i]);f.setTextSize(15);f.setTextColor(INK);
                f.setHint(i==0?"الاسم *":"—");f.setGravity(Gravity.CENTER);
                if(i>=2)f.setInputType(InputType.TYPE_CLASS_NUMBER);
                f.setText(data[i]);f.setBackground(fieldBox(false));f.setMinHeight(dp(64));
                f.setPadding(4,10,4,10);cell(row,f,i);
            }
            inputs.add(fields);table.addView(row);
        }
        draftArea.addView(text("اسحب الجدول أفقيًا لمراجعة جميع الخانات",12,GREEN));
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
                inputs.clear();drafts.clear();show(7);
                if(skipped>0)note.setText("تم تجاوز الزيارات المكررة وعددها "+skipped);
                return;
            }
        }catch(JSONException ignored){}
        note.setText("تعذّر حفظ الزيارات");
    }
    public void onBackPressed(){
        if(screen==7){if(!reading)show(1);return;}
        if(menu!=null&&menu.getVisibility()==View.VISIBLE)menu.setVisibility(View.GONE);
        else if(screen==0)super.onBackPressed();
        else if(screen==2)minimizeForm();
        else show(screen>=4?3:screen==3?libraryOrigin:0);
    }
}
