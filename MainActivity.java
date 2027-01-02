package sa.mosaedi.visits;

import android.app.Activity;
import android.view.accessibility.AccessibilityNodeInfo;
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
    static final int GREEN=0xff5147d8, INK=0xff122239, MINT=0xfff4e6ca, WHITE=0xffffffff;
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
        Button b=new Button(this);b.setFilterTouchesWhenObscured(true);
        b.setAllCaps(false);b.setStateListAnimator(null);b.setText(label); b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextSize(17);b.setMinHeight(dp(48));b.setElevation(dp(1)); b.setTextColor(fg);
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
                p.setColor(WHITE);
                c.drawRoundRect(new RectF(-17,-14,17,16),5,5,p);
                c.drawLine(-17,-5,17,-5,p);
                for(int x=-9;x<=9;x+=18)c.drawLine(x,-18,x,-10,p);
                p.setStyle(Paint.Style.FILL);
                for(int i=0;i<new int[]{1,3,6}[kind];i++)
                    c.drawCircle(kind==0?0:(i%3-1)*9,kind==2?1+i/3*8:5,kind==0?4:2,p);
            }
        }
    }
    final String[] draft={"","","",""};
    int choice=1;
    EditText[] fields=new EditText[4];
    
    static final int NIGHT=0xff0c182c, PALE=0xfff5f4f0, GOLD=0xffc6f1ef;

    void remember(){
        if(screen==7 && upper!=null){blocks[0]=upper.getText().toString();blocks[1]=lower.getText().toString();}
        if(screen==7&&!inputs.isEmpty()){
            drafts.clear();
            for(EditText[] fields:inputs){
                String[] r=new String[5];
                r[4]=plans[2].equals(fields[0].getTag())?plans[2]:plans[1];
                for(int i=0;i<4;i++)r[i]=fields[i].getText().toString().trim();
                drafts.add(r);
            }
        }
        if(screen!=2 || fields[0]==null)return;
        for(int i=0;i<4;i++)draft[i]=fields[i].getText().toString();
        
    }
    public void onCreate(Bundle saved){
        super.onCreate(saved);
        if(android.os.Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false);
        initGoogle();
        if(saved!=null&&!saved.getString("profile","").isEmpty() &&
            (auth==null||auth.getCurrentUser()==null||!saved.getString("profile","").equalsIgnoreCase(auth.getCurrentUser().getEmail())))saved=null;
        if(saved!=null){
            profile=saved.getString("profile","");

            Object retained=getLastNonConfigurationInstance();
            if(retained instanceof Object[] && profile.equals(((Object[])retained)[0])){
                pendingReport=(List<JSONObject>)((Object[])retained)[1];
                pendingDay=(java.time.LocalDate)((Object[])retained)[2];
                pendingArchive=(Boolean)((Object[])retained)[3];
                pendingDaily=(Boolean)((Object[])retained)[4];
                pendingWeekly=(Boolean)((Object[])retained)[5];
            }
            laptop=saved.getBoolean("laptop",true);if(saved.getStringArray("blocks")!=null)blocks=saved.getStringArray("blocks");
            for(int i=0;i<saved.getInt("count");i++)drafts.add(saved.getStringArray("s"+i));
            for(int i=0;i<4;i++)draft[i]=saved.getString("f"+i,"");
            choice=saved.getInt("choice")==2?2:1;
            libraryOrigin=saved.getInt("origin",2);
        }

        if(saved==null&&auth!=null&&auth.getCurrentUser()!=null&&auth.getCurrentUser().getEmail()!=null)
            profile=auth.getCurrentUser().getEmail();
        restoreVisitDate(saved);
        Intent incoming=getIntent();
        boolean signedOut=profile.isEmpty()&&getSharedPreferences("entry",0).getBoolean("signedOut",false);
        if(saved==null&&Intent.ACTION_SEND.equals(incoming.getAction())&&incoming.getType()!=null&&incoming.getType().startsWith("video/")){
            if(signedOut)show(0);
            else{
                show(7);
                try{
                    Uri shared=android.os.Build.VERSION.SDK_INT>=33?incoming.getParcelableExtra(Intent.EXTRA_STREAM,Uri.class):
                        (Uri)incoming.getParcelableExtra(Intent.EXTRA_STREAM);
                    if(contentFile(shared))importMedia(shared,true);
                    else message("تعذّر فتح الفيديو المشترك");
                }catch(RuntimeException invalid){message("تعذّر فتح الفيديو المشترك");}
            }
        }else show(saved==null?(signedOut?0:7):saved.getInt("screen"));
        if(screen!=0&&!profile.isEmpty())autoSync(false);
    }
    protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state); remember();state.putString("profile",profile);
        if(chosenDay!=null)state.putLong("visitDate",chosenDay.toEpochDay());
        for(int i=0;i<4;i++)state.putString("f"+i,draft[i]);
        state.putBoolean("laptop",laptop);state.putStringArray("blocks",blocks);
        state.putInt("count",drafts.size());for(int i=0;i<drafts.size();i++)state.putStringArray("s"+i,drafts.get(i));
        state.putInt("origin",libraryOrigin);state.putInt("choice",choice);state.putInt("screen",screen);
    }
    int visitWidth(){return getResources().getConfiguration().screenWidthDp;}
    int visitInset(){return Math.max(8,Math.min(20,Math.round(visitWidth()*.014f)));}
    int visitHeight(){return getResources().getConfiguration().screenHeightDp;}
    boolean roomyVisits;
    String displayedVisits,libraryRows;
    ScrollView visitsPage;
    VisitScroll visitsGrid;
    ScrollView libraryScroll;
    java.time.LocalDate libraryDate;
    int displayedPhase;
    java.time.ZonedDateTime reportSnapshot;
    JSONArray monthRows;
    static int reportPhase(java.time.ZonedDateTime now){
        java.time.LocalTime t=now.toLocalTime();
        if(t.isBefore(java.time.LocalTime.of(23,58)))return 0;
        return now.getDayOfMonth()==now.toLocalDate().lengthOfMonth()&&
            !t.isBefore(java.time.LocalTime.of(23,59,58))?2:1;
    }
    void refreshLibrary(){
        if(screen<3||screen>6)return;
        java.time.ZonedDateTime now=reportClock();
        if(!now.toLocalDate().equals(libraryDate)||displayedPhase!=reportPhase(now)
            ||!store().getString("rows","[]").equals(libraryRows))show(screen);
    }
    // Show the archive directly below the summary when the active month is empty.
    final class MonthScroll extends ScrollView {
        final LinearLayout sections;
        MonthScroll(){
            super(MainActivity.this);
            sections=new LinearLayout(MainActivity.this);
            sections.setOrientation(LinearLayout.VERTICAL);
            addView(sections,-1,-2);
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            View summary=sections.getChildAt(0);
            if(summary!=null&&MeasureSpec.getMode(heightSpec)==MeasureSpec.EXACTLY){
                int height=todayReport==null||todayReport.isEmpty()?0:Math.max(0,MeasureSpec.getSize(heightSpec)-getPaddingTop()-getPaddingBottom());
                if(summary.getMinimumHeight()!=height)summary.setMinimumHeight(height);
            }
            super.onMeasure(widthSpec,heightSpec);
        }
    }
    void show(int page){
        clearVisitTap();
        todayReport=null;monthRows=null;
        if(page>=3&&page<=6)reportSnapshot=reportClock();
        boolean refreshingVisits=screen==7&&page==7;
        int visitY=refreshingVisits&&visitsPage!=null?visitsPage.getScrollY():0;
        int visitX=refreshingVisits&&visitsGrid!=null&&!visitsGrid.panes.isEmpty()
            ?visitsGrid.panes.get(0).getScrollX():-1;
        java.time.LocalDate previousDay=renderedDay;
        visitsPage=null;visitsGrid=null;
        int oldY=page==screen&&libraryScroll!=null?libraryScroll.getScrollY():0;
        libraryScroll=null;libraryRows=null;
        displayedVisits=null;
        remember();
        View focus=getCurrentFocus();
        if(focus!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(focus.getWindowToken(),0);

        highlighted=null;
        boolean expanding=screen==7 && page==2;
        if(page==3 && (screen==7 || screen==2))libraryOrigin=screen;
        guarded.clear();screen=page; menu=null;
        FrameLayout root=new FrameLayout(this);
        root.setFilterTouchesWhenObscured(true);root.setFitsSystemWindows(true);root.setBackgroundColor(NIGHT);
        setContentView(root);
        if(page==0){
            session++;syncing=again=false;cloud="";
            cover(root);
            return;
        }
        ScrollView scroll=page==2?new EntryScroll():page==6?new MonthScroll():new ScrollView(this);scroll.setFillViewport(page==2||page==6||page==7);
        {
            View backdrop=new View(this);
            backdrop.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xfff6f7ff,0xffe7eaff,0xfff4faff}));
            if(page==7) backdrop=new View(this){
                protected void onDraw(Canvas c){
                    Paint p=new Paint();float w=getWidth(),h=getHeight();
                    c.drawColor(0xffe1e7ff);
                    p.setShader(new RadialGradient(w,h*.29f,h*.64f,0xffa3f7ef,0x00a3f7ef,Shader.TileMode.CLAMP));
                    c.drawRect(0,0,w,h,p);
                    p.setShader(new RadialGradient(w*.10f,h*.69f,h*.66f,0xffd2c1ff,0x00d2c1ff,Shader.TileMode.CLAMP));
                    c.drawRect(0,0,w,h,p);
                }
            };
            root.addView(backdrop);
        }
        if(page==7){
            FrameLayout.LayoutParams area=new FrameLayout.LayoutParams(-1,-1);
            area.bottomMargin=dp(92);root.addView(scroll,area);
        }else root.addView(scroll);
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0,0,0,dp(32));
        if(page==6)((MonthScroll)scroll).sections.addView(body,-1,-2);
        else scroll.addView(body);
        body.setFocusableInTouchMode(true);
        int inset=page==7?visitInset():Math.max(12,Math.min(32,visitWidth()/22));
        body.setPadding(dp(inset),dp(page==7?10:14),dp(inset),dp(page==7?6:16));
        if(page==2){
            FrameLayout handle=new FrameLayout(this);View grip=new View(this);
            grip.setBackground(panel(0xffa6aecb,3));handle.addView(grip,new FrameLayout.LayoutParams(dp(42),dp(5),Gravity.CENTER));
            handle.setContentDescription("تصغير نموذج الزيارة");handle.setOnClickListener(v->minimizeForm());add(handle,26,0);
        }
        banner(page);
        if(page==7){
            View toolbar=body.getChildAt(0);
            body.removeViewAt(0);
            FrameLayout.LayoutParams bar=new FrameLayout.LayoutParams(-1,dp(66),Gravity.TOP);
            bar.setMargins(dp(inset),dp(8),dp(inset),0);root.addView(toolbar,bar);
            ((FrameLayout.LayoutParams)scroll.getLayoutParams()).topMargin=dp(76);
            body.setPadding(dp(inset),0,dp(inset),dp(6));
        }
        LinearLayout sheet=body;
        if(page==2){
            
            form();
        }else if(page==3){
            int[] counts=new int[3];
            try{counts=reportCounts(rows(),reportSnapshot);}catch(JSONException ex){message("تعذّر قراءة الزيارات");}
            for(int i=0;i<3;i++){
                final int n=i;
                LinearLayout tile=new LinearLayout(this);
                tile.setBackground(visitSurface(false));
                tile.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(18),0,dp(18),0);
                Symbol calendar=new Symbol(i);calendar.setBackground(jewel(i,18));tile.addView(calendar,dp(48),dp(48));
                tile.addView(text(periods[i],18,INK),new LinearLayout.LayoutParams(0,-2,1));
                TextView badge=text(String.valueOf(counts[i]),32,INK);tile.addView(badge);
                tile.setOnClickListener(v->show(n+4));add(tile,Math.max(86,Math.min(126,visitHeight()/7)),14);
            }
        }else if(page==7){scanTable();dock(root);}else list(page-4);
        if(page>=4&&page<=6&&todayReport!=null)reportBar(root,scroll);
        if(expanding){
            sheet.setTranslationY(getResources().getDisplayMetrics().heightPixels);
            sheet.animate().translationY(0).setDuration(260).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
            return;
        }
        if(page>=3&&page<=6){
            libraryScroll=scroll;libraryRows=store().getString("rows","[]");
            libraryDate=reportSnapshot.toLocalDate();displayedPhase=reportPhase(reportSnapshot);
            if(oldY>0)scroll.post(()->scroll.scrollTo(0,oldY));
            return;
        }
        if(page==7)visitsPage=scroll;
        if(refreshingVisits){
            VisitScroll grid=visitsGrid;
            if(grid!=null&&previousDay!=null&&previousDay.equals(renderedDay)){
                scroll.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
                    public boolean onPreDraw(){
                        scroll.getViewTreeObserver().removeOnPreDrawListener(this);
                        if(visitsPage==scroll){
                            scroll.scrollTo(0,visitY);
                            if(visitX>=0)for(HorizontalScrollView pane:grid.panes)pane.scrollTo(visitX,0);
                        }
                        return true;
                    }
                });
            }
            return;
        }
        body.setAlpha(0);body.setTranslationY(dp(9));
        body.animate().alpha(1).translationY(0).setDuration(200).start();
    }
    class EntryScroll extends ScrollView {
        float downX,downY;boolean eligible,dragging;
        EntryScroll(){super(MainActivity.this);}
        public boolean dispatchTouchEvent(MotionEvent event){
            int action=event.getActionMasked();
            float distance=event.getY()-downY;
            if(action==MotionEvent.ACTION_DOWN){
                downX=event.getX();downY=event.getY();eligible=getScrollY()==0;dragging=false;
            }else if(action==MotionEvent.ACTION_MOVE&&eligible&&!dragging){
                if(distance< -dp(10)||Math.abs(event.getX()-downX)>dp(24))eligible=false;
                else if(distance>dp(14)){
                    MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);cancel.recycle();dragging=true;body.animate().cancel();body.setAlpha(1);
                }
            }
            if(dragging){
                if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                    dragging=false;
                    if(action==MotionEvent.ACTION_UP&&distance>=dp(80))minimizeForm();
                    else body.animate().translationY(0).setDuration(150).start();
                }else body.setTranslationY(Math.max(0,distance)*.8f);
                return true;
            }
            return super.dispatchTouchEvent(event);
        }
    }
    void minimizeForm(){
        if(screen!=2)return;
        final LinearLayout sheet=body;
        View focused=getCurrentFocus();
        if(focused!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(focused.getWindowToken(),0);
        sheet.animate().translationY(getResources().getDisplayMetrics().heightPixels).setDuration(200)
            .withEndAction(()->{if(screen==2 && body==sheet)show(7);}).start();
    }
    GradientDrawable fieldBox(boolean focus){
        GradientDrawable box=panel(focus?WHITE:0xffffffff,15);
        box.setStroke(dp(focus?2:1),focus?GREEN:0xffe3e2ef);
        return box;
    }
    static final int BRASS=0xff976521, SLATE=0xff596679;
    GradientDrawable frost(int radius){
        GradientDrawable surface=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xfaffffff,0xddebf4ff,0xf6ffffff});
        surface.setCornerRadius(dp(radius));surface.setStroke(dp(1),0xffffffff);return surface;
    }
    GradientDrawable jewel(int index,int radius){
        int[][] palettes={{0xff8375ff,0xff594bd2,0xff4134a9},{0xff41c6bd,0xff148a94,0xff176681},
            {0xff6daef8,0xff437ad9,0xff344caa},{0xffb592f3,0xff8753ce,0xff60399e}};
        GradientDrawable surface=new GradientDrawable(GradientDrawable.Orientation.TL_BR,palettes[index%4]);
        surface.setStroke(dp(1),0x88ffffff);surface.setCornerRadius(dp(radius));return surface;
    }
    View gem(int kind,String title,int shade){
        View icon=glyph(kind,title,WHITE,null);icon.setBackground(jewel(shade,15));
        icon.setClipToOutline(true);icon.setElevation(dp(2));icon.setClickable(false);icon.setFocusable(false);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return icon;
    }
    class Aurora extends View{
        boolean dark;
        Aurora(boolean night){super(MainActivity.this);dark=night;}
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();if(w<1||h<1)return;
            Paint p=new Paint(3);
            c.drawColor(dark?0xff0c122d:0xfff3f6ff);
            int[] colors=dark?new int[]{0xc25539cb,0x9936c5cb,0x994850da}:new int[]{0x999fafff,0x885adde1,0x82c2a4ff};
            float[] x={.06f,1.03f,.3f},y={.04f,.32f,.94f};
            for(int i=0;i<3;i++){
                p.setShader(new RadialGradient(w*x[i],h*y[i],w*.86f,colors[i],colors[i]&0xffffff,Shader.TileMode.CLAMP));c.drawPaint(p);
            }
            c.save();c.translate(w*.54f,h*.37f);c.rotate(-28);
            for(int i=0;i<3;i++){
                float r=w*(.58f+i*.08f);
                RectF orbit=new RectF(-r,-r*.50f,r,r*.50f);
                p.setShader(new LinearGradient(-r,0,r,0,0x00ffffff,dark?0x35ffffff:0x55ffffff,Shader.TileMode.CLAMP));
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));c.drawOval(orbit,p);
            }
            c.restore();
        }
    }
    static String[] suggest(String input){
        String raw=input.replaceAll("[،؛|]","\n").replaceAll("[\\u200e\\u200f\\u202a-\\u202e]","");
        StringBuilder normalized=new StringBuilder();
        for(char c:raw.toCharArray()){
            int digit=Character.digit(c,10);
            normalized.append(digit<0?c:(char)('0'+digit));
        }
        raw=normalized.toString();
        String plan=raw.contains("حساب المواطن")?"2":raw.contains("الضمان")?"1":"";
        raw=raw.replaceAll("(?:البرنامج|نوع الزيارة)\\s*[:：]?\\s*","").replaceAll("حساب المواطن|الضمان(?: الاجتماعي)?","\n");
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?<![0-9])7[0-9]{5,6}(?![0-9])").matcher(raw);
        String id=m.find()?m.group():"";
        if(m.find())return null;
        raw=raw.replaceAll("(?:رقم\\s*)?(?:الزيارة|الزياره)\\s*[:：]?","\n");
        if(!id.isEmpty())raw=raw.replace(id,"\n");
        raw=raw.replaceAll("(?<![0-9])(?:\\+?966|00966|0)?5[0-9]{8}(?![0-9])","\n$0\n");
        String[] parsed=Reader.parse(raw);
        for(int i=0;i<2;i++){
            parsed[i]=parsed[i].replaceAll("\\s+"," ").trim();
            if(parsed[i].length()>65||parsed[i].matches(".*[0-9].*")||parsed[i].contains("تخزين"))parsed[i]="";
        }
        return new String[]{parsed[0],parsed[1],id,parsed[2],plan};
    }
    LinearLayout column(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
    ImageView mark(){
        ImageView v=new ImageView(this);v.setImageResource(R.drawable.plus_logo);
        v.setBackground(panel(NIGHT,26));v.setClipToOutline(true);
        v.setContentDescription("مساعد+");return v;
    }
    void cover(FrameLayout root){
        root.addView(new Aurora(true));
        LinearLayout stack=column();stack.setGravity(Gravity.CENTER);
        int edge=dp(Math.max(18,Math.min(50,visitWidth()/12)));
        stack.setPadding(edge,dp(20),edge,dp(30));ScrollView scroller=new ScrollView(this);
        scroller.setFillViewport(true);scroller.addView(stack);root.addView(scroller);
        stack.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));
        FrameLayout crest=new FrameLayout(this);
        crest.setBackground(panel(0x21ffffff,49));crest.addView(mark(),new FrameLayout.LayoutParams(dp(110),dp(110),Gravity.CENTER));
        int size=dp(Math.max(114,Math.min(160,visitHeight()/5)));stack.addView(crest,size,size);
        stack.addView(text("مساعد+",38,WHITE),-1,dp(84));
        stack.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));
        googleButton=new com.google.android.gms.common.SignInButton(this);
        googleButton.setSize(com.google.android.gms.common.SignInButton.SIZE_WIDE);
        googleButton.setColorScheme(com.google.android.gms.common.SignInButton.COLOR_LIGHT);
        googleButton.setOnClickListener(v->chooseGoogle());
        stack.addView(googleButton,-1,dp(60));
        loginInfo=text("",14,WHITE);loginInfo.setSingleLine(false);loginInfo.setMaxLines(6);
        loginInfo.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        stack.addView(loginInfo,-1,-2);
        stack.addView(new View(this),1,dp(14));
        enterButton=action("دخول محلي",GOLD,NIGHT,v->openProfile(""));
        enterButton.setBackground(jewel(0,26));enterButton.setTextColor(WHITE);stack.addView(enterButton,-1,dp(56));
        stack.setAlpha(0);stack.animate().alpha(1).setDuration(360).start();
    }
    View dot;
    final String[] plans={"","الضمان الاجتماعي","حساب المواطن"};
    void banner(int page){
        LinearLayout top=line();
        TextView heading=text(page==7?"زياراتي":page==2?"زيارة جديدة":page==3?"مكتبتي":periods[page-4],26,INK);
        heading.setMaxLines(1);heading.setAutoSizeTextTypeUniformWithConfiguration(14,25,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        heading.setGravity(page==5||page==6?Gravity.CENTER:Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        if(page==5||page==6)top.addView(new View(this),dp(48),dp(48));
        top.addView(heading,new LinearLayout.LayoutParams(0,-1,1));
        dot=null;
        if(page==7){
            heading.setSingleLine(true);
            heading.setAutoSizeTextTypeUniformWithConfiguration(16,26,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            cameraButton=glyph(0,"مسح الزيارات تلقائيًا، اضغط مطولًا للاستيراد",WHITE,v->{laptop=false;capture();});
            cameraButton.setBackground(panel(0xff182950,17));cameraButton.setClipToOutline(true);
            cameraButton.setOnLongClickListener(v->{pickSource(false);return true;});
            top.addView(cameraButton,dp(52),dp(52));
        }
        if(page==2||page==7){
            FrameLayout user=new FrameLayout(this);
            TextView initial=text(profile.isEmpty()?"M":profile.substring(0,1).toUpperCase(Locale.ROOT),18,WHITE);
            initial.setBackground(jewel(0,24));user.addView(initial);
            dot=new View(this);user.addView(dot,new FrameLayout.LayoutParams(dp(14),dp(14),Gravity.BOTTOM|Gravity.RIGHT));
            user.setContentDescription("الحساب");
            user.setOnClickListener(this::accountPanel);
            if(page==7){
                LinearLayout tools=line();tools.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
                tools.addView(user,dp(48),dp(48));
                top.addView(tools,new LinearLayout.LayoutParams(0,-1,1));
            }else top.addView(user,dp(48),dp(48));
            refreshStatus();
        }
        if(page==2||page==7){add(top,60,0);return;}
        View back=page==7?glyph(4,"مكتبتي",INK,v->{if(!reading)show(3);}):glyph(3,"رجوع",INK,v->onBackPressed());
        back.setBackground(frost(20));top.addView(back,dp(48),dp(48));add(top,66,0);
    }
    void form(){
        for(int i=0;i<4;i++){
            LinearLayout row=line();row.setPadding(dp(13),dp(6),dp(12),dp(6));
            row.setBackground(visitSurface(false));row.setMinimumHeight(dp(Math.max(60,Math.min(82,visitHeight()/11))));
            View ic=gem(i+5,titles[i],i);ic.setClickable(false);ic.setFocusable(false);
            ic.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(ic,dp(42),dp(42));
            LinearLayout group=column();group.setPadding(dp(6),0,dp(9),0);
            row.addView(group,new LinearLayout.LayoutParams(0,-2,1));
            android.text.SpannableString label=new android.text.SpannableString(titles[i]+(i==0?" *":""));
            if(i==0)label.setSpan(new android.text.style.ForegroundColorSpan(0xffdf3857),6,7,33);
            TextView caption=text("",12,GREEN);caption.setText(label);caption.setGravity(Gravity.RIGHT);
            group.addView(caption);
            EditText f=fields[i]=new EditText(this);f.setId(View.generateViewId());caption.setLabelFor(f.getId());
            f.setSingleLine(true);f.setBackground(null);f.setTextSize(17);f.setTextColor(INK);
            f.setHintTextColor(0xff57617b);f.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);f.setPadding(0,0,0,0);
            if(i>=2){f.setInputType(i==2?InputType.TYPE_CLASS_NUMBER:InputType.TYPE_CLASS_PHONE);f.setTextDirection(View.TEXT_DIRECTION_LTR);}
            f.setHint(label);f.setText(draft[i]);caption.setVisibility(f.length()==0?View.GONE:View.VISIBLE);
            f.addTextChangedListener(new android.text.TextWatcher(){
                public void beforeTextChanged(CharSequence t,int a,int b,int c){}
                public void onTextChanged(CharSequence t,int a,int b,int c){caption.setVisibility(t.length()==0?View.GONE:View.VISIBLE);}
                public void afterTextChanged(android.text.Editable t){}
            });
            f.setOnFocusChangeListener((v,active)->{
                GradientDrawable box=visitSurface(active);if(active)box.setStroke(dp(2),GREEN);row.setBackground(box);
            });
            f.setImeOptions(i==3?android.view.inputmethod.EditorInfo.IME_ACTION_DONE:android.view.inputmethod.EditorInfo.IME_ACTION_NEXT);
            f.setMinHeight(dp(44));group.addView(f,-1,-2);
            row.setOnClickListener(v->{f.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(f,0);});
            add(row,-1,i==0?14:10);
        }
        LinearLayout selectors=line();Button[] chips=new Button[3];
        for(int n=1;n<=2;n++){
            final int idx=n;
            Button b=chips[n]=action(plans[n],WHITE,INK,v->{
                choice=idx;paintPlans(chips,choice);
            });
            b.setTextSize(14);b.setMinWidth(0);b.setMinimumWidth(0);b.setElevation(0);
            if(n==2)selectors.addView(new View(this),dp(10),1);
            selectors.addView(b,new LinearLayout.LayoutParams(0,-2,1));
        }
        paintPlans(chips,choice);add(selectors,-1,17);
        body.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));
        Button saveButton=action("حفظ",GREEN,WHITE,v->save());
        GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff232963,0xff4734b0,0xff6951df});
        fill.setStroke(dp(1),0x99ffffff);fill.setCornerRadius(dp(23));saveButton.setBackground(fill);saveButton.setElevation(dp(3));add(saveButton,60,26);
        LinearLayout item=line();item.setGravity(Gravity.CENTER);
        item.setBackground(frost(21));View icon=gem(9,"زياراتي",1);icon.setClickable(false);icon.setFocusable(false);
        item.addView(icon,dp(38),dp(38));item.addView(new View(this),dp(12),1);item.addView(text("زياراتي",17,INK),-2,-2);
        item.setOnClickListener(v->show(7));
        add(item,58,10);
    }
    void paintPlans(Button[] chips,int selectedPlan){
        for(int n=1;n<=2;n++){
            boolean selected=selectedPlan==n;
            chips[n].setBackground(selected?jewel(0,22):frost(22));chips[n].setTextColor(selected?WHITE:INK);
            chips[n].setSelected(selected);chips[n].setText(plans[n]);
        }
    }
    static final Object DATA=new Object();
    static final java.util.concurrent.ExecutorService BACKUP=java.util.concurrent.Executors.newSingleThreadExecutor();
    static final String SCOPE="oauth2:https://www.googleapis.com/auth/drive.appdata";
    String pendingAccount;
    TextView syncLabel;
    volatile String profile="";
    // The on-device representation is private to this installation. User exports keep their existing format.
    static final String ROW_PREFIX="visits-gcm-v1:";
    static final String ROW_KEY="mosaedi.local.visits.v1";
    static synchronized javax.crypto.SecretKey rowKey(boolean create)throws Exception{
        java.security.KeyStore keys=java.security.KeyStore.getInstance("AndroidKeyStore");
        keys.load(null);
        java.security.Key key=keys.getKey(ROW_KEY,null);
        if(key!=null)return (javax.crypto.SecretKey)key;
        if(!create||keys.containsAlias(ROW_KEY))throw new java.security.KeyStoreException();
        javax.crypto.KeyGenerator gen=javax.crypto.KeyGenerator.getInstance("AES","AndroidKeyStore");
        gen.init(new android.security.keystore.KeyGenParameterSpec.Builder(ROW_KEY,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT|android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).setRandomizedEncryptionRequired(true).build());
        return gen.generateKey();
    }
    static String sealRows(String plain)throws JSONException{
        try{
            javax.crypto.Cipher cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(javax.crypto.Cipher.ENCRYPT_MODE,rowKey(true));
            byte[] iv=cipher.getIV();
            if(iv.length!=12)throw new IOException();
            cipher.updateAAD(ROW_PREFIX.getBytes("UTF-8"));
            byte[] body=cipher.doFinal(plain.getBytes("UTF-8"));
            return ROW_PREFIX+Base64.getEncoder().encodeToString(iv)+":"+Base64.getEncoder().encodeToString(body);
        }catch(Exception ex){throw new JSONException("تعذّر تشفير السجل");}
    }
    static String openRows(String sealed)throws JSONException{
        try{
            String[] parts=sealed.substring(ROW_PREFIX.length()).split(":",-1);
            if(parts.length!=2)throw new IOException();
            byte[] iv=Base64.getDecoder().decode(parts[0]);
            if(iv.length!=12)throw new IOException();
            javax.crypto.Cipher cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(javax.crypto.Cipher.DECRYPT_MODE,rowKey(false),new javax.crypto.spec.GCMParameterSpec(128,iv));
            cipher.updateAAD(ROW_PREFIX.getBytes("UTF-8"));
            return new String(cipher.doFinal(Base64.getDecoder().decode(parts[1])),"UTF-8");
        }catch(Exception ex){throw new JSONException("تعذّر فتح السجل المشفر");}
    }
    static String localRows(SharedPreferences p)throws JSONException{
        synchronized(DATA){
            String stored=p.getString("rows",null);
            if(stored==null)return "[]";
            if(stored.startsWith(ROW_PREFIX))return openRows(stored);
            // Validate old data and verify a round trip before the single atomic replacement.
            if(p.getBoolean("sealedRows",false))throw new JSONException("صيغة سجل غير متوقعة");
            new JSONArray(stored);
            String sealed=sealRows(stored);
            if(!stored.equals(openRows(sealed)))throw new JSONException("تعذّر التحقق من السجل");
            if(!putRows(p.edit(),sealed).commit())throw new JSONException("تعذّر حفظ السجل");
            return stored;
        }
    }
    static SharedPreferences.Editor putRows(SharedPreferences.Editor editor,String sealed){
        if(!sealed.startsWith(ROW_PREFIX))throw new IllegalArgumentException();
        return editor.putString("rows",sealed).putBoolean("sealedRows",true);
    }
    SharedPreferences store(){return getSharedPreferences(visitScope(),0);}
    String visitScope(){
        String current=profile;
        SharedPreferences original=getSharedPreferences("visits",0);
        if(current.isEmpty()||current.equalsIgnoreCase(original.getString("account","")))return "visits";
        String suffix=android.util.Base64.encodeToString(current.toLowerCase(Locale.ROOT).getBytes(java.nio.charset.StandardCharsets.UTF_8),10);
        return "visits-"+suffix;
    }
    void openProfile(String email){
        if(!profile.equalsIgnoreCase(email)){
            session++;syncing=again=false;pendingAccount=null;
            pendingReport=null;pendingDay=null;
            Arrays.fill(draft,"");choice=1;drafts.clear();inputs.clear();blocks=new String[]{"",""};
            upper=null;lower=null;
        }
        getSharedPreferences("entry",0).edit().putBoolean("signedOut",false).apply();
        profile=email;
        show(7);
        if(!email.isEmpty())autoSync(true);
        else if(store().contains("account")||store().contains("doc"))queueCopy(false);
    }
    void message(String text){
        runOnUiThread(()->{
            if(isDestroyed()||isFinishing())return;
            Toast.makeText(this,text,Toast.LENGTH_LONG).show();
            refreshStatus();
        });
    }
    void refreshStatus(){
        if(dot!=null&&!profile.isEmpty()){
            int color=cloud.startsWith("تمت")?0xff13ba86:cloud.startsWith("جار")?0xffffb23a:0xffed4762;
            GradientDrawable circle=panel(color,9);circle.setStroke(dp(2),WHITE);dot.setBackground(circle);
            ((View)dot.getParent()).setContentDescription(profile+" "+cloud);
        }
        if(syncLabel==null)return;
        if(!profile.isEmpty()){syncLabel.setText(screen==0?"":cloud);return;}
        SharedPreferences p=store();
        String account=p.getString("account","");
        String file=p.getString("doc","");
        String status=p.getBoolean("pending",false)?"بانتظار النسخ":p.getString("status","");
        syncLabel.setText((account.isEmpty()?(file.isEmpty()?"": "ملف النسخ"):account)+"  "+status);
    }
    Button enterButton;
    com.google.android.gms.common.SignInButton googleButton;
    com.google.firebase.auth.FirebaseAuth auth;
    String webId;
    String googleConfigError="تعذّرت قراءة إعدادات Google";
    void initGoogle(){
        webId=null;auth=null;
        try{
            JSONObject config;
            try(InputStream input=getAssets().open("auth.json")){config=new JSONObject(readAll(input));}
            if(!getPackageName().equals(config.optString("packageName",getPackageName()))){
                googleConfigError="إعدادات Google تخص تطبيقًا آخر";return;
            }
            for(String key:new String[]{"webId","applicationId","apiKey","projectId"})
                if(config.getString(key).trim().isEmpty())throw new JSONException(key);
            webId=config.getString("webId").trim();
            if(com.google.firebase.FirebaseApp.getApps(this).isEmpty()){
                com.google.firebase.FirebaseApp.initializeApp(getApplicationContext(),
                    new com.google.firebase.FirebaseOptions.Builder()
                    .setApplicationId(config.getString("applicationId"))
                    .setApiKey(config.getString("apiKey"))
                    .setProjectId(config.getString("projectId")).build());
            }
            auth=com.google.firebase.auth.FirebaseAuth.getInstance();
        }catch(FileNotFoundException missing){googleConfigError="ملف إعدادات Google غير مضمّن في النسخة";}
        catch(Exception invalid){googleConfigError="إعدادات Google غير صالحة لهذه النسخة";}
    }
    void loginBusy(boolean busy){
        enterButton.setEnabled(!busy);
        googleButton.setEnabled(!busy);
        googleButton.setAlpha(busy?0.65f:1f);
    }
    TextView loginInfo;
    int loginAttempt;
    android.os.CancellationSignal accountRequest;
    void loginError(String reason){
        loginAttempt++;
        loginBusy(false);
        loginInfo.setText(reason);
    }
    void chooseGoogle(){
        if(googleButton==null||!googleButton.isEnabled())return;
        if(auth==null)initGoogle();
        if(auth==null||webId==null){loginError(googleConfigError);return;}
        int state=com.google.android.gms.common.GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(this);
        if(state!=0){
            loginError("خدمات Google Play غير متاحة. رمز الخطأ "+state);
            com.google.android.gms.common.GoogleApiAvailability.getInstance().showErrorDialogFragment(this,state,87);
            return;
        }
        loginBusy(true);
        loginInfo.setText("اختر حساب Google للمتابعة");
        final int attempt=++loginAttempt;
        accountRequest=new android.os.CancellationSignal();
        final android.os.CancellationSignal signal=accountRequest;
        googleButton.postDelayed(()->{
            if(attempt==loginAttempt&&screen==0&&!isDestroyed()&&!isFinishing()){
                loginError("انتهت مهلة اختيار الحساب. أعد المحاولة");
                signal.cancel();
            }
        },60000);
        requestAccount(attempt,false);
    }
    boolean currentLogin(int id){
        return id==loginAttempt&&screen==0&&!isDestroyed()&&!isFinishing();
    }
    void verifyGoogle(String token){
        if(token==null||token.isEmpty()){loginError("لم يصل إثبات الحساب من Google");return;}
        final int ticket=++loginAttempt;
        loginInfo.setText("جارٍ التحقق من الحساب…");
        auth.signInWithCredential(com.google.firebase.auth.GoogleAuthProvider.getCredential(token,null))
            .addOnCompleteListener(task->{
                if(!currentLogin(ticket))return;
                if(!task.isSuccessful()){
                    Exception err=task.getException();
                    String code=err instanceof com.google.firebase.auth.FirebaseAuthException?
                        ((com.google.firebase.auth.FirebaseAuthException)err).getErrorCode():
                        err==null?"":err.getClass().getSimpleName();
                    loginError("تعذّر دخول Firebase • "+code);return;
                }
                com.google.firebase.auth.FirebaseUser user=task.getResult().getUser();
                if(user==null||user.getEmail()==null||!user.isEmailVerified()){
                    auth.signOut();loginError("تعذّر التحقق من حساب Google");return;
                }
                loginAttempt++;loginBusy(false);openProfile(user.getEmail());
            });
    }
    void requestAccount(int id,boolean all){
        try{
            androidx.credentials.GetCredentialRequest.Builder builder=new androidx.credentials.GetCredentialRequest.Builder();
            if(all)builder.addCredentialOption(new com.google.android.libraries.identity.googleid.GetGoogleIdOption.Builder()
                .setServerClientId(webId).setFilterByAuthorizedAccounts(false).setAutoSelectEnabled(false).build());
            else builder.addCredentialOption(new com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption.Builder(webId).build());
            androidx.credentials.CredentialManager.create(this).getCredentialAsync(this,builder.build(),
                accountRequest,this::runOnUiThread,
                new androidx.credentials.CredentialManagerCallback<androidx.credentials.GetCredentialResponse,androidx.credentials.exceptions.GetCredentialException>(){
                    public void onResult(androidx.credentials.GetCredentialResponse response){
                        if(!currentLogin(id))return;
                        try{
                            String token=com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(response.getCredential().getData()).getIdToken();
                            verifyGoogle(token);
                        }catch(Exception e){loginError("تعذّرت قراءة حساب Google • "+e.getClass().getSimpleName());}
                    }
                    public void onError(androidx.credentials.exceptions.GetCredentialException e){
                        if(!currentLogin(id))return;
                        String detail=String.valueOf(e.getMessage());
                        if(detail.contains("28444")||detail.contains("DEVELOPER_ERROR")||detail.contains("10:")){
                            loginError("رفض Google إعداد التطبيق. تحقق من حزمة Android وبصمة SHA-1 في Firebase");return;
                        }
                        if(e instanceof androidx.credentials.exceptions.GetCredentialCancellationException){
                            loginError("لم يكتمل اختيار الحساب. اضغط Google للمحاولة مرة أخرى");return;
                        }
                        if(all&&e instanceof androidx.credentials.exceptions.NoCredentialException){
                            loginError("لم يتوفر حساب. أضف حساب Google في إعدادات الجهاز ثم أعد المحاولة");return;
                        }
                        if(!all&&e instanceof androidx.credentials.exceptions.NoCredentialException){requestAccount(id,true);return;}
                        loginError("تعذّر فتح الحسابات. تحقق من حساب Google وإعدادات التطبيق • "+e.getClass().getSimpleName());
                    }
                });
        }catch(Exception e){loginError("تعذّر فتح تسجيل الدخول • "+e.getClass().getSimpleName());}
    }
    void fileOptions(){
        new android.app.AlertDialog.Builder(this).setTitle("نسخة الزيارات")
          .setMessage("اختر Google Drive وحسابك من قائمة الملفات. الملف يحتوي الأسماء والأرقام، فاختر مجلدًا خاصًا.")
          .setPositiveButton("إنشاء",(d,i)->document(true)).setNegativeButton("استعادة",(d,i)->document(false))
          .setNeutralButton("إلغاء",null).show();
    }
    void document(boolean create){
        Intent intent=new Intent(create?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(create?"application/json":"*/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if(create)intent.putExtra(Intent.EXTRA_TITLE,"Mosaedi-visits.json");
        try{startActivityForResult(intent,create?92:93);}catch(Exception e){message("تعذّر فتح الملفات");}
    }
    void googleMenu(){
        SharedPreferences p=store();
        if(!p.contains("doc")&&!p.contains("account")){
            if(!profile.isEmpty()){autoSync(true);return;}
            fileOptions();
            return;
        }
        new android.app.AlertDialog.Builder(this).setTitle(p.getString("account","ملف النسخ"))
            .setItems(new String[]{"مزامنة الآن","نسخة جديدة أو استعادة","فصل النسخ التلقائي"},(d,i)->{
                if(i==0)queueCopy(true);
                if(i==1)fileOptions();
                if(i==2)new android.app.AlertDialog.Builder(this).setMessage("ستبقى الزيارات على هذا الجهاز.").setPositiveButton("فصل",(a,b)->{
                    synchronized(DATA){store().edit().remove("account").remove("doc").remove("status").remove("pending").apply();}
                    refreshStatus();
                }).setNegativeButton("إلغاء",null).show();
            }).show();
    }
    volatile int session;
    boolean syncing,again;
    String cloud="";
    void status(String value){
        cloud=value;
        refreshStatus();
    }
    android.app.Dialog exitProgress;
    boolean leaving;
    void openTrash(){
        if(reading||leaving){message("انتظر انتهاء العملية الحالية");return;}
        android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        dialog.getWindow().setWindowAnimations(0);
        dialog.getWindow().setLayout(Math.min(dp(440),getResources().getDisplayMetrics().widthPixels-dp(24)),(int)(getResources().getDisplayMetrics().heightPixels*.77));
        renderTrash(dialog);
    }
    void renderTrash(android.app.Dialog dialog){
        List<JSONObject> items=new ArrayList<>();
        try{
            JSONArray all=rows();
            for(int i=0;i<all.length();i++){
                JSONObject row=all.getJSONObject(i);
                if(!row.has("deletedId")&&trashMask(row)!=0)items.add(row);
            }
        }catch(JSONException e){message("تعذّر عرض المحذوفات");return;}
        items.sort((a,b)->Long.compare(b.optLong("trashTime"),a.optLong("trashTime")));

        LinearLayout box=column();box.setBackground(frost(24));box.setPadding(dp(12),dp(12),dp(12),dp(12));
        box.addView(text("المحذوفات  ·  "+items.size(),21,INK),-1,dp(48));
        ScrollView scroll=new ScrollView(this);LinearLayout list=column();scroll.addView(list);
        box.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(items.isEmpty())list.addView(text("لا توجد زيارات محذوفة",16,SLATE),-1,dp(80));
        for(JSONObject item:items){
            LinearLayout card=column();card.setBackground(panel(WHITE,16));card.setPadding(dp(10),dp(10),dp(10),dp(8));
            String name=item.optString("person");
            String details=android.text.TextUtils.join("  ·  ",java.util.Arrays.asList(name,item.optString("city"),item.optString("num")).stream().filter(v->!v.isEmpty()).toArray());
            card.addView(text(details,16,INK),-1,-2);
            List<String> labels=new ArrayList<>();
            for(int p=0;p<4;p++)if((trashMask(item)&(1<<p))!=0)labels.add(p==3?"زياراتي":periods[p]);
            long stamp=completed(item)>0?completed(item):item.optLong("scheduled");
            java.time.LocalDate date=stamp>0?scheduledDay(stamp):java.time.LocalDate.ofEpochDay(item.optLong("primaryDay",scheduledDay(item.optLong("time")).toEpochDay()));
            String when=date.format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-uuuu",Locale.US));
            card.addView(text(when+"  ·  "+displayPhone(item.optString("phone")),14,SLATE),-1,-2);
            TextView source=text(android.text.TextUtils.join("، ",labels),13,0xff5141cc);source.setPadding(0,dp(3),0,dp(8));card.addView(source,-1,-2);
            Button restore=action("استرجاع",0xffdaf6ed,0xff006851,v->restoreTrashItem(dialog,item));
            restore.setTextSize(14);card.addView(restore,-1,dp(48));

            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.bottomMargin=dp(10);list.addView(card,params);
        }
        LinearLayout footer=line();footer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        footer.setPadding(0,dp(8),0,0);
        final String owner=profile;
        FrameLayout host=new FrameLayout(this);
        host.addView(box,-1,-1);
        FrameLayout shade=new FrameLayout(this);
        shade.setBackgroundColor(0x58091126);
        shade.setVisibility(View.GONE);
        host.addView(shade,-1,-1);
        LinearLayout question=column();
        question.setBackground(panel(0xfffcfcff,18));
        question.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        question.setClickable(true);
        question.setPadding(dp(8),dp(10),dp(8),dp(8));
        shade.addView(question,new FrameLayout.LayoutParams(Math.min(dp(248),getResources().getDisplayMetrics().widthPixels-dp(44)),-2,Gravity.CENTER));
        question.addView(text("حذف كل المحذوفات نهائيًا؟",16,INK),-1,-2);
        question.addView(text("السجلات "+items.size(),14,SLATE),-1,-2);
        LinearLayout keys=line();keys.setPadding(0,dp(6),0,0);question.addView(keys,-1,-2);
        Runnable hide=()->{
            shade.setVisibility(View.GONE);
            box.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        };
        shade.setOnClickListener(v->hide.run());
        keys.addView(modalKey("نعم",ROSE,WHITE,v->{
            if(shade.getVisibility()!=View.VISIBLE)return;
            hide.run();clearTrash(dialog,items,owner);
        }),new LinearLayout.LayoutParams(0,dp(48),1));
        keys.addView(new View(this),dp(10),1);
        keys.addView(modalKey("لا",0xffeeeff8,INK,v->hide.run()),new LinearLayout.LayoutParams(0,dp(48),1));
        dialog.setOnKeyListener((d,key,event)->{
            if(key!=android.view.KeyEvent.KEYCODE_BACK||shade.getVisibility()!=View.VISIBLE)return false;
            if(event.getAction()==android.view.KeyEvent.ACTION_UP)hide.run();
            return true;
        });
        Button empty=action("حذف",0xffffe5ee,0xffa30d39,v->{
            box.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            shade.setVisibility(View.VISIBLE);

        });
        empty.setEnabled(!items.isEmpty());empty.setAlpha(items.isEmpty()?.42f:1f);
        Button close=action("إغلاق",0xff493cc0,WHITE,v->dialog.dismiss());
        for(Button button:new Button[]{empty,close}){
            button.setTextSize(14);button.setMinimumWidth(0);button.setMinWidth(0);
            button.setPadding(dp(4),0,dp(4),0);
        }
        footer.addView(empty,new LinearLayout.LayoutParams(0,dp(48),1));
        footer.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        footer.addView(close,new LinearLayout.LayoutParams(0,dp(48),1));
        box.addView(footer,-1,-2);
        dialog.setContentView(host);
        if(!dialog.isShowing())dialog.show();
    }
    static JSONArray emptiedTrash(JSONArray all,List<JSONObject> displayed)throws JSONException{
        Map<String,String> expected=new HashMap<>();
        for(JSONObject item:displayed){
            String id=visitKey(item);
            if(id.isEmpty()||expected.put(id,item.toString())!=null)return null;
        }
        JSONArray result=new JSONArray();
        for(int i=0;i<all.length();i++){
            JSONObject row=all.getJSONObject(i);
            if(row.has("deletedId")||trashMask(row)==0){result.put(row);continue;}
            String key=visitKey(row);
            if(!row.toString().equals(expected.remove(key)))return null;
            // Emptying one period's trash must not erase a visit still used in other reports.
            if(completed(row)>0&&liveRecord(row))
                result.put(new JSONObject(row.toString()).put("purgedPeriods",row.optInt("removedPeriods")));
            else result.put(new JSONObject().put("deletedId",key));
        }
        return expected.isEmpty()?result:null;
    }
    void clearTrash(android.app.Dialog dialog,List<JSONObject> displayed,String owner){
        if(!dialog.isShowing()||leaving||isFinishing()||displayed.isEmpty()||!owner.equals(profile))return;
        synchronized(DATA){
            try{
                JSONArray updated=emptiedTrash(rows(),displayed);
                if(updated==null){renderTrash(dialog);message("تغيّرت المحذوفات، راجعها قبل الحذف");return;}
                if(!persist(updated)){message("تعذّر حفظ التغيير");return;}
                renderTrash(dialog);
            }catch(JSONException error){message("تعذّر إفراغ المحذوفات");}
        }
    }
    static boolean liveRecord(JSONObject row){
        if(row.has("deletedId"))return false;
        return completed(row)>0?(row.optInt("removedPeriods")&7)!=7:!removedFrom(row,3);
    }
    static boolean sameRestoreNumber(String number,JSONObject other){
        return !number.isEmpty()&&liveRecord(other)&&number.equals(digits(other.optString("num")));
    }
    void alreadyPresent(android.app.Dialog dialog){
        renderTrash(dialog);
        new android.app.AlertDialog.Builder(this).setMessage("الزيارة موجودة مسبقًا، لم تتم استعادتها مرة أخرى.")
            .setPositiveButton("حسنًا",null).show();
    }
    void restoreTrashItem(android.app.Dialog dialog,JSONObject source){

        if(!dialog.isShowing()||leaving||isFinishing())return;
        synchronized(DATA){
            try{
                JSONArray all=rows();int found=-1;String key=visitKey(source);
                String number=digits(source.optString("num"));
                for(int i=0;i<all.length();i++){
                    JSONObject current=all.getJSONObject(i);
                    if(!key.equals(visitKey(current))){
                        if(sameRestoreNumber(number,current)){alreadyPresent(dialog);return;}
                        continue;
                    }
                    if(!current.has("deletedId")&&trashMask(current)==0){
                        alreadyPresent(dialog);return;
                    }
                    if(found!=-1||current.has("deletedId")||!current.toString().equals(source.toString())){
                        found=-1;break;
                    }
                    found=i;
                }
                if(found<0){renderTrash(dialog);message("تغيّرت الزيارة، راجع المحذوفات");return;}
                all.put(found,restoreVisit(all.getJSONObject(found)));
                if(!persist(all)){message("تعذّر حفظ التغيير");return;}
                renderTrash(dialog);
                dialog.setOnDismissListener(d->{if(screen==7&&!isFinishing()&&!leaving)show(7);});
                message("تم استرجاع الزيارة بتاريخها الأصلي");
            }catch(JSONException e){message("تعذّر تحديث المحذوفات");}
        }
    }
    void accountPanel(View anchor){
        if(leaving)return;
        LinearLayout card=line();
        card.setPadding(dp(6),dp(6),dp(6),dp(6));
        GradientDrawable glass=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xf5ffffff,0xdbeaf6ff,0xe0eeeaff});
        glass.setCornerRadius(dp(23));
        glass.setStroke(dp(1),0xfaffffff);
        card.setBackground(glass);
        android.widget.PopupWindow popup=new android.widget.PopupWindow(card,dp(168),dp(64),true);
        popup.setOutsideTouchable(true);
        popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        popup.setElevation(dp(5));
        String[] names={profile.isEmpty()?"الدخول بحساب Google":"مزامنة","المحذوفات","تسجيل خروج"};
        for(int i=0;i<names.length;i++){
            final int selected=i;
            FrameLayout entry=new FrameLayout(this);
            entry.setContentDescription(names[i]);
            entry.setTooltipText(names[i]);
            entry.setFocusable(true);
            entry.setForeground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x225147d8),null,panel(WHITE,17)));
            View icon=new View(this){
                final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
                final int tint=new int[]{0x805de2d2,0x899d90ff,0x80ff91a7}[selected];
                final int ink=new int[]{0xff00675e,0xff4737bb,0xffad2149}[selected];
                final RectF tile=new RectF(1,1,39,39);
                final LinearGradient wash=new LinearGradient(4,1,32,39,
                    new int[]{0xfbffffff,tint,0xbaffffff},new float[]{0,.72f,1},Shader.TileMode.CLAMP);
                final LinearGradient rim=new LinearGradient(0,1,0,39,WHITE,0x77ffffff,Shader.TileMode.CLAMP);
                final Path mark=new Path();
                @Override protected void onDraw(Canvas c){
                    c.scale(getWidth()/40f,getHeight()/40f);
                    pen.setStyle(Paint.Style.FILL);pen.setShader(null);
                    pen.setColor((ink&0xffffff)|0x20000000);
                    c.drawRoundRect(1,2,39,40,13,13,pen);
                    pen.setShader(wash);c.drawRoundRect(tile,13,13,pen);
                    pen.setShader(rim);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.3f);
                    c.drawRoundRect(tile,13,13,pen);
                    pen.setShader(null);pen.setColor(0xc0ffffff);
                    pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
                    mark.rewind();mark.moveTo(5,13);mark.quadTo(6,5,14,5);c.drawPath(mark,pen);
                    pen.setColor(ink);pen.setStrokeWidth(2.15f);
                    mark.rewind();
                    if(selected==0&&profile.isEmpty()){
                        c.drawCircle(17,16,4.3f,pen);
                        mark.moveTo(9,29);mark.cubicTo(9,21,25,21,25,29);
                        mark.moveTo(25,18);mark.lineTo(31,18);mark.moveTo(28,15);mark.lineTo(28,21);
                    }else if(selected==0){
                        c.drawArc(10,10,30,30,196,140,false,pen);
                        c.drawArc(10,10,30,30,16,140,false,pen);
                        mark.moveTo(29,10);mark.lineTo(29,16);mark.lineTo(23,16);
                        mark.moveTo(11,30);mark.lineTo(11,24);mark.lineTo(17,24);
                    }else if(selected==1){
                        mark.moveTo(10,13);mark.lineTo(30,13);
                        mark.moveTo(16,13);mark.lineTo(17,9);mark.lineTo(23,9);mark.lineTo(24,13);
                        mark.moveTo(12,14);mark.lineTo(14,30);mark.lineTo(26,30);mark.lineTo(28,14);
                        mark.moveTo(18,18);mark.lineTo(18,25);mark.moveTo(22,18);mark.lineTo(22,25);
                    }else{
                        mark.moveTo(20,10);mark.lineTo(13,10);mark.quadTo(10,10,10,13);
                        mark.lineTo(10,27);mark.quadTo(10,30,13,30);mark.lineTo(20,30);
                        mark.moveTo(18,20);mark.lineTo(31,20);
                        mark.moveTo(26,15);mark.lineTo(31,20);mark.lineTo(26,25);
                    }
                    c.drawPath(mark,pen);
                }
            };
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            entry.addView(icon,new FrameLayout.LayoutParams(dp(42),dp(42),Gravity.CENTER));
            entry.setOnClickListener(v->{
                popup.dismiss();
                if(selected==0){
                    if(profile.isEmpty()){show(0);googleButton.post(()->{if(screen==0)chooseGoogle();});}
                    else if(!syncing)autoSync(true);
                    return;
                }
                if(selected==1){openTrash();return;}
                if(profile.isEmpty())closeAccount(true);else syncAndExit();
            });
            card.addView(entry,dp(52),dp(52));
        }
        popup.showAsDropDown(anchor,0,dp(6),Gravity.LEFT);
    }
    void syncAndExit(){
        if(leaving)return;
        leaving=true;
        LinearLayout progress=line();progress.setBackground(panel(WHITE,24));progress.setPadding(dp(22),dp(20),dp(22),dp(20));
        progress.addView(new ProgressBar(this),dp(30),dp(30));
        TextView label=text("جارٍ المزامنة…",16,INK);label.setPadding(dp(12),0,dp(14),0);progress.addView(label);
        exitProgress=new android.app.Dialog(this);exitProgress.requestWindowFeature(Window.FEATURE_NO_TITLE);
        exitProgress.setCancelable(false);exitProgress.setContentView(progress);
        exitProgress.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        exitProgress.show();
        final int exitSession=session;
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->{
            if(leaving&&session==exitSession&&!isDestroyed()&&!isFinishing())closeAccount(false);
        },8000);
        if(!syncing)autoSync(false);
        if(!syncing)closeAccount(false);
    }
    void closeAccount(boolean synced){
        leaving=false;session++;again=false;syncing=false;
        if(!synced)Toast.makeText(getApplicationContext(),"تعذّرت المزامنة. بقيت الزيارات على الجهاز",Toast.LENGTH_LONG).show();
        if(auth!=null)auth.signOut();
        pendingReport=null;pendingDay=null;
        forgetVisitDate();profile="";cloud="";pendingAccount=null;chosenDay=null;
        if(exitProgress!=null)exitProgress.dismiss();
        getSharedPreferences("entry",0).edit().putBoolean("signedOut",true).apply();
        loginAttempt++;
        if(accountRequest!=null)accountRequest.cancel();

        try{
            androidx.credentials.CredentialManager.create(this).clearCredentialStateAsync(
                new androidx.credentials.ClearCredentialStateRequest(),new android.os.CancellationSignal(),this::runOnUiThread,
                new androidx.credentials.CredentialManagerCallback<Void,androidx.credentials.exceptions.ClearCredentialException>(){
                    public void onResult(Void ignored){}
                    public void onError(androidx.credentials.exceptions.ClearCredentialException e){}
                });
        }catch(Exception ignored){}
        show(0);
        Arrays.fill(draft,"");choice=1;drafts.clear();inputs.clear();blocks=new String[]{"",""};
        upper=null;lower=null;
        loginInfo.setText(synced?"تم تسجيل الخروج":"تم تسجيل الخروج. بقيت الزيارات على الجهاز");
    }
    void autoSync(boolean consent){
        if(profile.isEmpty()||auth==null||auth.getCurrentUser()==null||
            !profile.equalsIgnoreCase(auth.getCurrentUser().getEmail()))return;
        if(syncing){again=true;return;}
        syncing=true;
        int id=session;
        pendingAccount=profile;
        status("جارٍ المزامنة…");
        try{
            com.google.android.gms.auth.api.identity.AuthorizationRequest req=
                com.google.android.gms.auth.api.identity.AuthorizationRequest.builder()
                .setAccount(new android.accounts.Account(profile,"com.google"))
                .setRequestedScopes(Collections.singletonList(new com.google.android.gms.common.api.Scope(SCOPE.substring(7)))).build();
            com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(this).authorize(req)
                .addOnSuccessListener(r->{
                    if(session!=id||isDestroyed())return;
                    try{
                        if(!r.hasResolution())uploadCurrent(r.getAccessToken());
                        else if(consent)startIntentSenderForResult(r.getPendingIntent().getIntentSender(),94,null,0,0,0);
                        else finishCloud(id,false,true);
                    }catch(Exception e){finishCloud(id,false,true);}
                }).addOnFailureListener(e->{
                    finishCloud(id,false,false);
                    if(session==id)status("تعذّرت الموافقة • Google "+(e instanceof com.google.android.gms.common.api.ApiException?((com.google.android.gms.common.api.ApiException)e).getStatusCode():""));
                });
        }catch(Exception e){finishCloud(id,false,false);}
    }
    void finishCloud(int id,boolean success,boolean denied){
        if(id!=session||isDestroyed())return;
        syncing=false;
        boolean repeat=again;again=false;
        if(leaving){
            if(success&&(repeat||store().getBoolean("pending",false))){
                autoSync(false);
                if(!syncing)closeAccount(false);
            }else closeAccount(success);
            return;
        }
        if(success){
            status("تمت المزامنة ✓");
            if(screen==7&&!reading&&drafts.isEmpty()){
                boolean same=false;
                try{same=localRows(store()).equals(displayedVisits);}catch(JSONException ignored){}
                if(!same)show(7);
                else {refreshDay();refreshLocks();}
            }else refreshLibrary();
            if(repeat)autoSync(false);
        }else{
            status(denied?"السماح لـ Drive مطلوب":"محفوظ محليًا • تعذّرت المزامنة");
            if(!denied)getWindow().getDecorView().postDelayed(()->{
                if(id==session&&!isDestroyed()&&!isFinishing()&&!syncing&&cloud.contains("تعذّرت"))autoSync(false);
            },60000);
        }
    }
    static class DriveFailure extends IOException {
        int code;DriveFailure(int value){code=value;}
    }
    void uploadCurrent(String token){
        int id=session;
        if(token==null||token.isEmpty()){finishCloud(id,false,true);return;}
        SharedPreferences prefs=store();
        String email=profile;
        BACKUP.execute(()->{
            try{
                if(id!=session||!email.equals(profile)||prefs!=store())return;
                syncDrive(prefs,email,token,id);
                runOnUiThread(()->finishCloud(id,true,false));
            }catch(Exception e){runOnUiThread(()->{
                finishCloud(id,false,false);
                if(id==session)status("تعذّرت المزامنة • "+(e instanceof DriveFailure?"Drive "+((DriveFailure)e).code:e instanceof JSONException?"صيغة النسخة":e instanceof java.net.UnknownHostException?"الاتصال":"نقل البيانات"));
            });}
        });
    }
    void syncDrive(SharedPreferences p,String email,String token,int owner)throws Exception{
        String list=request(token,"drive/v3/files?spaces=appDataFolder&q=name%3D%27visits.json%27%20and%20trashed%3Dfalse&fields=files(id)&orderBy=modifiedTime%20desc","GET",null,null);
        JSONArray files=new JSONObject(list).getJSONArray("files");
        JSONArray remote=new JSONArray();
        for(int i=0;i<files.length();i++){
            String fid=files.getJSONObject(i).getString("id");
            remote=merge(remote,unpack(request(token,"drive/v3/files/"+fid+"?alt=media","GET",null,null)));
        }
        String snapshot;
        synchronized(DATA){
            if(owner!=session||!email.equals(profile)||p!=store())return;
            snapshot=merge(new JSONArray(localRows(p)),remote).toString();
            if(!putRows(p.edit(),sealRows(snapshot)).putBoolean("pending",true).commit())throw new IOException();
        }
        String json=new JSONObject().put("format","mosaedi-visits-1").put("visits",new JSONArray(snapshot)).toString();
        String fileId=files.length()==0?"":files.getJSONObject(0).getString("id");
                if(fileId.isEmpty()){
                    String boundary="mosaedi"+UUID.randomUUID();
                    String part="--"+boundary+"\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n";
                    String meta=new JSONObject().put("name","visits.json").put("parents",new JSONArray().put("appDataFolder")).toString();
                    fileId=new JSONObject(request(token,"upload/drive/v3/files?uploadType=multipart","POST","multipart/related; boundary="+boundary,part+meta+"\r\n"+part+json+"\r\n--"+boundary+"--\r\n")).getString("id");
                }else request(token,"upload/drive/v3/files/"+fileId+"?uploadType=media","PATCH","application/json",json);
                if(!json.equals(request(token,"drive/v3/files/"+fileId+"?alt=media","GET",null,null)))throw new IOException();

        synchronized(DATA){
            p.edit().putBoolean("pending",!snapshot.equals(localRows(p))).apply();
        }
    }
    void authorize(String email){
        final int owner=session;
        pendingAccount=email;
        android.accounts.AccountManager manager=android.accounts.AccountManager.get(this);
        try{
            manager.getAuthToken(new android.accounts.Account(email,"com.google"),SCOPE,null,this,future->{
                try{
                    if(owner!=session||isDestroyed()||!email.equals(pendingAccount))return;
                    Bundle b=future.getResult();
                    String token=b.getString(android.accounts.AccountManager.KEY_AUTHTOKEN);
                    if(token==null||!email.equalsIgnoreCase(b.getString(android.accounts.AccountManager.KEY_ACCOUNT_NAME)))throw new IOException();
                    beginLink(email,"",token,false);
                }catch(Exception e){if(!isFinishing()&&!isDestroyed())fileOptions();}
            },null);
        }catch(Exception e){fileOptions();}
    }
    static boolean contentFile(Uri uri){
        return uri!=null&&"content".equals(uri.getScheme())&&uri.isHierarchical()
            &&uri.getAuthority()!=null&&!uri.getAuthority().isEmpty();
    }
    void backupResult(int code,Intent data){
        if(data==null)return;
        Uri uri=data.getData();if(!contentFile(uri))return;
        try{
            getContentResolver().takePersistableUriPermission(uri,3);
            beginLink("",uri.toString(),null,code==92);
        }catch(Exception e){message("اختر ملفًا يسمح بالقراءة والكتابة");}
    }
    boolean persist(JSONArray data){return persist(data,null);}
    boolean persist(JSONArray data,Long override){
        synchronized(DATA){
            SharedPreferences p=store();boolean linked=!profile.isEmpty()||p.contains("account")||p.contains("doc");
            long today=businessDay(java.time.ZonedDateTime.now(RIYADH));
            long day;
            try{
                day=override==null?primaryDay(p,today):override.longValue();
                for(int i=0;i<data.length();i++){
                    JSONObject r=data.getJSONObject(i);
                    if(inPrimary(r)&&!r.has("primaryDay"))r.put("primaryDay",day);
                }
            }catch(JSONException e){return false;}
            boolean active=false;
            for(int i=0;i<data.length();i++)if(inPrimary(data.optJSONObject(i))){active=true;break;}
            SharedPreferences.Editor update=p.edit();
            if(active||override!=null)update.remove("emptyManualOn").remove("emptyManualDate");
            if(!active&&override!=null)update.putLong("emptyManualOn",today).putLong("emptyManualDate",day);
            String sealed;
            try{sealed=sealRows(data.toString());}catch(JSONException ex){return false;}
            boolean ok=putRows(update,sealed).putLong("headingDay",day).putLong("checkedDay",today).putBoolean("pending",linked).commit();
            if(ok&&linked){if(profile.isEmpty())queueCopy(false);else autoSync(false);}
            return ok;
        }
    }
    void queueCopy(boolean manual){
        SharedPreferences p=store();String account=p.getString("account",""),doc=p.getString("doc","");
        if(manual&&!account.isEmpty()){authorize(account);return;}
        int owner=session;
        BACKUP.execute(()->sync(p,owner,account,doc,null,false,false,manual));
    }
    void beginLink(String email,String doc,String token,boolean create){
        message("جارٍ المزامنة…");
        SharedPreferences p=store();int owner=session;
        BACKUP.execute(()->sync(p,owner,email,doc,token,create,true,true));
    }
    static String readAll(InputStream stream)throws IOException{
        if(stream==null)throw new IOException();
        try(InputStream in=stream;ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];int n;
            while((n=in.read(b))!=-1){if(out.size()+n>16777216)throw new IOException();out.write(b,0,n);}
            return out.toString("UTF-8");
        }
    }
    static String request(String token,String path,String method,String type,String payload)throws Exception{
        java.net.HttpURLConnection conn=(java.net.HttpURLConnection)new java.net.URL("https://www.googleapis.com/"+path).openConnection();
        try{
            conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(15000);conn.setReadTimeout(25000);
            conn.setRequestProperty("Authorization","Bearer "+token);
            conn.setRequestMethod(method);
            if(payload!=null){
                conn.setRequestProperty("Content-Type",type);conn.setDoOutput(true);
                try(OutputStream out=conn.getOutputStream()){out.write(payload.getBytes("UTF-8"));}
            }
            int code=conn.getResponseCode();
            if(code/100!=2)throw new DriveFailure(code);
            return readAll(conn.getInputStream());
        }finally{conn.disconnect();}
    }
    static String visitKey(JSONObject v)throws JSONException{
        if(v.has("deletedId"))return v.getString("deletedId");
        if(v.has("originalVisitId"))return v.getString("originalVisitId");
        String key=v.getLong("time")+"|"+v.getString("person")+"|"+v.optString("num")+"|"+v.optString("phone")+"|"+v.optString("city")+"|"+v.optString("program");
        try{
            byte[] bytes=java.security.MessageDigest.getInstance("SHA-256").digest(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.Base64.getEncoder().encodeToString(bytes);
        }catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    static JSONArray merge(JSONArray local,JSONArray remote)throws JSONException{
        JSONArray joined=new JSONArray();Map<String,Integer> positions=new HashMap<>();
        for(JSONArray arr:new JSONArray[]{local,remote})for(int i=0;i<arr.length();i++){
            JSONObject v=arr.getJSONObject(i);
            if(!v.has("deletedId")&&(v.getLong("time")<=0||v.getString("person").trim().isEmpty()))throw new JSONException("Invalid record");
            String key=visitKey(v);
            Integer pos=positions.get(key);
            if(pos==null||arr==local){positions.put(key,joined.length());joined.put(v);}
            else{
                JSONObject prior=joined.getJSONObject(pos);
                if(v.has("deletedId"))joined.put(pos,v);
                else if(!prior.has("deletedId")){
                    JSONObject winner=v.optLong("modified")>prior.optLong("modified")?v:prior;
                    joined.put(pos,mergeRemovals(winner,winner==v?prior:v));
                }
            }
        }
        return joined;
    }
    static JSONArray unpack(String data)throws JSONException{
        JSONObject root=new JSONObject(data);
        if(!"mosaedi-visits-1".equals(root.getString("format")))throw new JSONException("Invalid backup");
        JSONArray list=root.getJSONArray("visits");
        for(int i=0;i<list.length();i++){
            JSONObject row=list.getJSONObject(i);
            for(String key:new String[]{"primaryDay","sentToMonth"}){
                if(row.has(key)){
                    long day=row.getLong(key);
                    if(day<0||day>java.time.LocalDate.of(9999,12,31).toEpochDay())throw new JSONException("Invalid date");
                }
            }
            if(row.optInt("removedPeriods")<0||row.optInt("removedPeriods")>15||
                (row.optInt("purgedPeriods")&~row.optInt("removedPeriods"))!=0)throw new JSONException("Invalid report flags");
        }
        return list;
    }
    void sync(SharedPreferences p,int owner,String email,String doc,String token,boolean create,boolean linking,boolean manual){
        if(owner!=session||p!=store())return;
        try{
            boolean google=!email.isEmpty();
            if(!google&&!contentFile(Uri.parse(doc)))return;
            if(!linking&&(!email.equals(p.getString("account",""))||!doc.equals(p.getString("doc",""))))return;
            String fileId="";JSONArray remote=new JSONArray();
            if(google){
                if(token==null)token=android.accounts.AccountManager.get(this).blockingGetAuthToken(new android.accounts.Account(email,"com.google"),SCOPE,false);
                if(token==null)throw new IOException();
                String list=request(token,"drive/v3/files?spaces=appDataFolder&q=name%3D%27visits.json%27%20and%20trashed%3Dfalse&fields=files(id)&orderBy=modifiedTime%20desc","GET",null,null);
                JSONArray files=new JSONObject(list).getJSONArray("files");
                if(files.length()>0){
                    fileId=files.getJSONObject(0).getString("id");
                    remote=unpack(request(token,"drive/v3/files/"+fileId+"?alt=media","GET",null,null));
                }
            }else if(!create)remote=unpack(readAll(getContentResolver().openInputStream(Uri.parse(doc))));
            String snapshot;
            synchronized(DATA){
                if(owner!=session||p!=store())return;
                if(!linking&&(!email.equals(p.getString("account",""))||!doc.equals(p.getString("doc",""))))return;
                snapshot=merge(new JSONArray(localRows(p)),remote).toString();
                SharedPreferences.Editor ed=putRows(p.edit(),sealRows(snapshot)).putBoolean("pending",true);
                if(google)ed.putString("account",email).remove("doc");else ed.putString("doc",doc).remove("account");
                if(!ed.commit())throw new IOException();
            }
            String json=new JSONObject().put("format","mosaedi-visits-1").put("visits",new JSONArray(snapshot)).toString();
            if(owner!=session||p!=store())return;
            if(google){
                if(fileId.isEmpty()){
                    String boundary="mosaedi"+UUID.randomUUID();
                    String part="--"+boundary+"\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n";
                    String meta=new JSONObject().put("name","visits.json").put("parents",new JSONArray().put("appDataFolder")).toString();
                    fileId=new JSONObject(request(token,"upload/drive/v3/files?uploadType=multipart","POST","multipart/related; boundary="+boundary,part+meta+"\r\n"+part+json+"\r\n--"+boundary+"--\r\n")).getString("id");
                }else request(token,"upload/drive/v3/files/"+fileId+"?uploadType=media","PATCH","application/json",json);
                if(!json.equals(request(token,"drive/v3/files/"+fileId+"?alt=media","GET",null,null)))throw new IOException();
            }else{
                try(OutputStream out=getContentResolver().openOutputStream(Uri.parse(doc),"wt")){out.write(json.getBytes("UTF-8"));}
                if(!json.equals(readAll(getContentResolver().openInputStream(Uri.parse(doc)))))throw new IOException();
            }
            synchronized(DATA){
                if(!email.equals(p.getString("account",""))||!doc.equals(p.getString("doc","")))return;
                p.edit().putBoolean("pending",!snapshot.equals(localRows(p))).putString("status",java.text.DateFormat.getDateTimeInstance(3,3).format(new Date())).apply();
            }
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                refreshStatus();
                if(store()!=p)return;
                if(manual){message(google?"تمت المزامنة":"تم تحديث الملف. تحقق من رفعه في Drive");}
            });
        }catch(Exception e){
            message("لم يكتمل النسخ. احتفظ بالتطبيق وأعد المحاولة");
            if(linking&&store()==p&&!email.isEmpty())runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())fileOptions();});
        }
    }
    static long promote(JSONArray list,long checked,long today,long now)throws JSONException{
        if(checked>=today)return Long.MIN_VALUE;
        long first=Long.MAX_VALUE;
        for(int i=0;i<list.length();i++){
            JSONObject row=list.getJSONObject(i);
            if(inPrimary(row))return Long.MIN_VALUE;
            if(!row.has("deletedId")&&!removedFrom(row,3)&&completed(row)==0&&row.optLong("scheduled")>0)
                first=Math.min(first,row.optLong("scheduled"));
        }
        if(first==Long.MAX_VALUE)return Long.MIN_VALUE;
        java.time.LocalDate day=scheduledDay(first);
        for(int i=0;i<list.length();i++){
            JSONObject row=list.getJSONObject(i);
            long stamp=row.optLong("scheduled");
            if(row.has("deletedId")||removedFrom(row,3)||completed(row)>0||stamp<=0||!day.equals(scheduledDay(stamp)))continue;
            row.put("primaryDay",day.toEpochDay()).put("scheduled",0).put("executionDay",stamp)
               .put("modified",Math.max(now,row.optLong("modified")+1));
            row.remove("state");
        }
        return day.toEpochDay();
    }
    boolean rollover(){
        synchronized(DATA){
            SharedPreferences p=store();
            long today=businessDay(java.time.ZonedDateTime.now(RIYADH));
            long checked=p.getLong("checkedDay",today);
            if(checked>=today)return false;
            try{
                JSONArray list=new JSONArray(localRows(p));
                long promoted=promote(list,checked,today,System.currentTimeMillis());
                if(promoted!=Long.MIN_VALUE){
                    groupPage=0;
                    return persist(list,promoted);
                }
                long date=primaryDay(p,today);
                p.edit().putLong("headingDay",date).putLong("checkedDay",today).apply();
            }catch(JSONException e){message("تعذّر تحديث اليوم");}
            return false;
        }
    }
    static long executionDay(JSONObject row){
        return row.optLong("scheduled")>0?row.optLong("scheduled"):row.optLong("executionDay");
    }
    JSONArray rows() throws JSONException{
        rollover();
        return new JSONArray(localRows(store()));
    }
    static String localNumber(String raw,boolean mobile){
        String value=raw.trim().replaceAll("[‎‏؜]","");
        if(value.isEmpty())return "";
        String n=digits(value);
        if(!mobile)return value.matches("[٠-٩۰-۹0-9]+")&&n.startsWith("7")?n:null;
        if(!value.matches("[+]?[٠-٩۰-۹0-9 .()-]+"))return null;
        if(n.matches("(?:(?:00966|966)0?|0)?5[0-9]{8}"))
            return "0"+n.substring(n.length()-9);
        return null;
    }
    static String displayPhone(String raw){
        String local=localNumber(raw,true);
        return local==null?raw:local;
    }
    boolean validFields(EditText[] items){
        for(int i=2;i<=3;i++){
            String value=localNumber(items[i].getText().toString(),i==3);
            if(value==null){
                items[i].setError(i==3?"أدخل رقم جوال من 10 أرقام يبدأ بـ 05":"رقم الزيارة يجب أن يبدأ بـ 7");
                items[i].requestFocus();return false;
            }
        }
        return true;
    }
    void save(){
        if(!validFields(fields))return;
        String number=localNumber(fields[2].getText().toString(),false);
        if(!number.isEmpty()&&!number.matches("7[0-9]{5,6}")){fields[2].setError("رقم الزيارة ٦ أو ٧ خانات يبدأ بـ٧");fields[2].requestFocus();return;}
        if(fields[0].getText().toString().trim().isEmpty()){
            fields[0].setError("الاسم مطلوب"); fields[0].requestFocus(); return;
        }
        try{
            synchronized(DATA){
            JSONArray all=rows();
            JSONObject row=new JSONObject();
            String[] names={"person","city","num","phone"};
            for(int i=0;i<4;i++)row.put(names[i],fields[i].getText().toString().trim());
            row.put("num",localNumber(row.optString("num"),false));row.put("phone",localNumber(row.optString("phone"),true));
            String visitNumber=row.optString("num");
            if(!visitNumber.isEmpty()){
                for(int i=0;i<all.length();i++){
                    if(visitNumber.equals(digits(all.getJSONObject(i).optString("num")))){
                        fields[2].setError("رقم الزيارة محفوظ مسبقًا");fields[2].requestFocus();return;
                    }
                }
            }
            row.put("originalVisitId",java.util.UUID.randomUUID().toString());
            row.put("program",plans[choice]); row.put("time",System.currentTimeMillis());
            row.put("primaryDay",headingDate().toEpochDay());
            all.put(row);
            if(persist(all)){
                for(EditText f:fields)f.setText("");
                choice=1;
                show(7);return;
            }}
        }catch(JSONException ignored){}
        Toast.makeText(this,"تعذّر حفظ",Toast.LENGTH_LONG).show();
    }
    static long datedCompletion(JSONObject row,long stamp){
        long scheduled=executionDay(row);
        long day=scheduled>0?scheduledDay(scheduled).toEpochDay():row.optLong("primaryDay",Long.MIN_VALUE);
        if(day<0||day>java.time.LocalDate.of(9999,12,31).toEpochDay())return stamp;
        java.time.LocalTime clock=java.time.Instant.ofEpochMilli(stamp).atZone(RIYADH).toLocalTime();
        return Math.max(1,java.time.LocalDate.ofEpochDay(day).atTime(clock).atZone(RIYADH).toInstant().toEpochMilli());
    }
    static long completed(JSONObject row){
        if(!"منفّذة".equals(row.optString("state")))return 0;
        long saved=row.optLong("completedAt");
        if(saved>0)return saved;
        return datedCompletion(row,row.optLong("modified",row.optLong("time")));
    }
    // Selecting a visit date must never change the library's calendar.
    static java.time.ZonedDateTime reportClock(){
        return java.time.ZonedDateTime.now(RIYADH);
    }
    static int trashMask(JSONObject row){
        return row.optInt("removedPeriods")&~row.optInt("purgedPeriods");
    }
    static boolean removedFrom(JSONObject row,int period){
        return (row.optInt("removedPeriods",0)&(1<<period))!=0;
    }
    static JSONObject removeFrom(JSONObject row,int period)throws JSONException{
        if(removedFrom(row,period))return row;
        return new JSONObject(row.toString()).put("removedPeriods",row.optInt("removedPeriods",0)|(1<<period))
            .put("trashRev"+period,trashRev(row,period)+1).put("trashTime",System.currentTimeMillis());
    }
    // A daily deletion is one persisted change with a sync revision for each report.
    static JSONObject removeDailyVisit(JSONObject row)throws JSONException{
        for(int period=0;period<3;period++)row=removeFrom(row,period);
        return row;
    }
    // Each period has its own revision. Odd means deleted, even means restored.
    static long trashRev(JSONObject row,int p){
        return row.optLong("trashRev"+p,removedFrom(row,p)?1L:0L);
    }
    static JSONObject mergeRemovals(JSONObject winner,JSONObject other)throws JSONException{
        JSONObject out=winner;
        int mask=winner.optInt("removedPeriods");
        for(int p=0;p<4;p++){
            long rev=trashRev(other,p);
            if(rev<=trashRev(winner,p))continue;
            if(out==winner)out=new JSONObject(winner.toString());
            out.put("trashRev"+p,rev);
            mask=(rev&1)==1?mask|(1<<p):mask&~(1<<p);
        }
        int purged=winner.optInt("purgedPeriods")|other.optInt("purgedPeriods");
        if(purged!=0){
            if(out==winner)out=new JSONObject(winner.toString());
            out.put("purgedPeriods",purged);
            mask|=purged;
        }
        if(out!=winner)out.put("removedPeriods",mask).put("trashTime",Math.max(winner.optLong("trashTime"),other.optLong("trashTime")));
        return out;
    }
    static JSONObject restoreVisit(JSONObject row)throws JSONException{
        JSONObject out=new JSONObject(row.toString());
        for(int p=0;p<4;p++)if((trashMask(row)&(1<<p))!=0)out.put("trashRev"+p,trashRev(row,p)+1);
        return out.put("removedPeriods",row.optInt("purgedPeriods"));
    }
    // Use one visit record throughout. Reopening after a cutoff needs no catch-up writes.
    static final int ARCHIVED_MONTH=4;
    // Each open report references the same visit. Cutoffs only close the relevant view.
    static int reportMask(JSONObject row,java.time.ZonedDateTime clock){
        if(row.has("deletedId"))return 0;
        long stamp=completed(row);
        if(stamp<=0)return 0;
        java.time.ZonedDateTime now=clock.withZoneSameInstant(RIYADH);
        java.time.LocalDate date=scheduledDay(stamp),today=now.toLocalDate();
        if(date.isAfter(today))return 0;
        int phase=reportPhase(now);
        if(phase==2||date.getYear()!=today.getYear()||date.getMonthValue()!=today.getMonthValue())
            return removedFrom(row,2)?0:1<<ARCHIVED_MONTH;
        int mask=1<<2;
        boolean weekClosed=phase==1&&(today.getDayOfWeek()==java.time.DayOfWeek.SATURDAY||
            today.getDayOfMonth()==today.lengthOfMonth());
        if(!weekClosed&&!row.has("sentToMonth")&&!date.isBefore(sunday(today)))mask|=1<<1;
        if(date.equals(today)&&phase==0&&!row.optBoolean("sentToWeek",false))mask|=1;
        return mask&~row.optInt("removedPeriods");
    }
    static boolean belongs(JSONObject row,int period,java.time.ZonedDateTime now){
        return (reportMask(row,now)&(1<<period))!=0;
    }
    static JSONArray reportRows(JSONArray all)throws JSONException{
        // Resolve duplicate sync revisions by stable visit ID without touching stored data.
        Map<String,JSONObject> latest=new LinkedHashMap<>();
        for(int i=0;i<all.length();i++){
            JSONObject row=all.getJSONObject(i);
            String key;
            try{key=visitKey(row);}
            catch(JSONException invalidLegacyKey){key="legacy:"+i;}
            JSONObject prior=latest.get(key);
            if(prior==null||row.has("deletedId"))latest.put(key,row);
            else if(!prior.has("deletedId")){
                boolean newer=row.optLong("modified")>prior.optLong("modified");
                latest.put(key,newer?mergeRemovals(row,prior):mergeRemovals(prior,row));
            }
        }
        JSONArray unique=new JSONArray();
        for(JSONObject row:latest.values())unique.put(row);
        return unique;
    }
    static int[] reportCounts(JSONArray all,java.time.ZonedDateTime now)throws JSONException{
        int[] counts=new int[3];
        JSONArray unique=reportRows(all);
        for(int i=0;i<unique.length();i++){
            JSONObject row=unique.getJSONObject(i);
            int mask=reportMask(row,now);
            for(int p=0;p<counts.length;p++)if((mask&(1<<p))!=0)counts[p]++;
        }
        return counts;
    }
    List<JSONObject> todayReport,pendingReport;
    java.time.LocalDate reportDay,pendingDay;
    static Map<java.time.LocalDate,List<JSONObject>> weekGroups(List<JSONObject> rows){
        Map<java.time.LocalDate,List<JSONObject>> groups=new TreeMap<>();
        for(JSONObject row:rows){
            java.time.LocalDate day=java.time.Instant.ofEpochMilli(completed(row)).atZone(RIYADH).toLocalDate();
            groups.computeIfAbsent(day,k->new ArrayList<>()).add(row);
        }
        return groups;
    }
    static java.time.LocalDate sunday(java.time.LocalDate date){
        return date.minusDays(date.getDayOfWeek().getValue()%7);
    }
    static Map<java.time.LocalDate,List<JSONObject>> monthGroups(List<JSONObject> rows){
        Map<java.time.LocalDate,List<JSONObject>> groups=new TreeMap<>();
        for(JSONObject row:rows){
            java.time.LocalDate start=sunday(scheduledDay(completed(row)));
            groups.computeIfAbsent(start,k->new ArrayList<>()).add(row);
        }
        return groups;
    }
    static java.time.LocalDate[] monthRange(java.time.LocalDate sunday,java.time.LocalDate month){
        java.time.LocalDate first=month.withDayOfMonth(1),last=month.withDayOfMonth(month.lengthOfMonth());
        java.time.LocalDate saturday=sunday.plusDays(6);
        return new java.time.LocalDate[]{sunday.isBefore(first)?first:sunday,saturday.isAfter(last)?last:saturday};
    }
    static String weekOrdinal(java.time.LocalDate start,java.time.LocalDate month){
        long number=(start.toEpochDay()-sunday(month.withDayOfMonth(1)).toEpochDay())/7;
        String[] labels={"الأول","الثاني","الثالث","الرابع","الخامس","السادس"};
        return number>=0&&number<labels.length?labels[(int)number]:"السابق";
    }
    static String workWeekLabel(java.time.LocalDate date){
        java.time.LocalDate start=sunday(date);
        java.time.format.DateTimeFormatter fmt=java.time.format.DateTimeFormatter.ofPattern("dd-MM-uuuu",Locale.US);
        return "من الأحد \u2066"+start.format(fmt)+"\u2069 إلى الخميس \u2066"+start.plusDays(4).format(fmt)+"\u2069";
    }
    void weekBanner(){
        TextView range=text(workWeekLabel(reportDay),16,0xff552eb5);
        range.setTextDirection(View.TEXT_DIRECTION_RTL);
        range.setPadding(dp(8),0,dp(8),0);
        range.setMaxLines(2);
        range.setAutoSizeTextTypeUniformWithConfiguration(11,16,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        range.setBackground(panel(0xcce3dcff,24));add(range,48,12);
    }
    void weekTable(List<JSONObject> rows,boolean monthly){
        if(monthly){
            TextView total=text("الزيارات المنفذة  "+rows.size(),17,0xff552eb5);
            total.setBackground(panel(0xcce3dcff,24));add(total,48,12);
        }
        LinearLayout grid=column();grid.setBackground(frost(18));grid.setClipToOutline(true);
        float[] widths=monthly?new float[]{.82f,1.69f,.66f,1.58f}:new float[]{.92f,1.49f,.85f,.88f};
        LinearLayout head=line();head.setBackgroundColor(0xffdfd9ff);
        String[] names={monthly?"الأسبوع":"اليوم","التاريخ","المنفذة","الإجراءات"};
        for(int i=0;i<4;i++)head.addView(gridText(names[i],14,0xff47288c,false),new LinearLayout.LayoutParams(0,-1,widths[i]));
        grid.addView(head,-1,dp(46));
        int index=0;
        for(Map.Entry<java.time.LocalDate,List<JSONObject>> e:(monthly?monthGroups(rows):weekGroups(rows)).entrySet()){
            java.time.LocalDate day=e.getKey();
            List<JSONObject> visits=e.getValue();
            LinearLayout row=line();row.setBackgroundColor(index++%2==0?0xeaffffff:0xddf6f5ff);
            String[] values={weekNames[day.getDayOfWeek().getValue()-1],day.format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-uuuu",Locale.US)),String.valueOf(visits.size())};
            if(monthly){
                values[0]=weekOrdinal(day,reportDay);
                java.time.LocalDate[] limits=monthRange(day,reportDay);
                java.time.format.DateTimeFormatter fmt=java.time.format.DateTimeFormatter.ofPattern("dd-MM-uuuu",Locale.US);
                values[1]=weekNames[limits[0].getDayOfWeek().getValue()-1]+" "+limits[0].format(fmt);
                if(!limits[0].equals(limits[1]))values[1]+=" إلى "+weekNames[limits[1].getDayOfWeek().getValue()-1]+" "+limits[1].format(fmt);
            }
            for(int j=0;j<3;j++){
                View cell;
                if(monthly&&j==1){
                    LinearLayout dates=column();
                    for(String value:values[1].split(" إلى "))dates.addView(gridText(value,13,INK,false),new LinearLayout.LayoutParams(-1,0,1));
                    cell=dates;
                }else cell=gridText(values[j],15,j==2?0xff552eb5:INK,j==1);
                row.addView(cell,new LinearLayout.LayoutParams(0,-1,widths[j]));
            }
            Button view=monthly?action("عرض",0xffe9e3ff,0xff542bad,v->previewReport(day,visits,true,false)):null;
            if(monthly)view.setContentDescription("عرض PDF "+values[1]);
            Button remove=action("حذف",0xffffe5f0,0xffac184d,v->{
                askVisit(monthly?"حذف زيارات الأسبوع من الشهرية فقط؟":"حذف زيارات اليوم من الأسبوعية فقط؟",values[1]+" · "+visits.size()+" زيارة","حذف","رجوع",ROSE,()->deleteWeekDay(day,visits,monthly));
            });
            remove.setContentDescription("حذف زيارات "+values[1]);
            LinearLayout actions=line();actions.setPadding(dp(2),0,dp(2),0);
            for(Button button:monthly?new Button[]{view,remove}:new Button[]{remove}){
                button.setTextSize(13);button.setMinWidth(0);button.setMinimumWidth(0);button.setPadding(0,0,0,0);
                actions.addView(button,new LinearLayout.LayoutParams(0,dp(48),1f));
                if(button==view)actions.addView(new View(this),dp(4),1);
            }
            row.addView(actions,new LinearLayout.LayoutParams(0,-1,widths[3]));grid.addView(row,-1,dp(62));
            View rule=new View(this);rule.setBackgroundColor(0xffdfdbfa);grid.addView(rule,-1,dp(1));
        }
        if(!monthly){
            LinearLayout totals=line();
            totals.setBackgroundColor(0xffe9e5ff);
            String[] titles={"إجمالي المبلغ","إجمالي الزيارات"};
            String[] figures={String.format(Locale.US,"%,d",reportIncome(rows))+" ريال",String.valueOf(rows.size())};
            for(int i=0;i<2;i++){
                if(i==1){
                    View divider=new View(this);divider.setBackgroundColor(0xffc6bee9);
                    totals.addView(divider,dp(1),dp(44));
                }
                LinearLayout cell=column();cell.setGravity(Gravity.CENTER);
                TextView title=gridText(titles[i],14,0xff493778,false);
                TextView figure=gridText(figures[i],19,0xff4426ae,false);
                figure.setTextDirection(View.TEXT_DIRECTION_RTL);
                cell.addView(title,-1,dp(25));cell.addView(figure,-1,dp(31));
                totals.addView(cell,new LinearLayout.LayoutParams(0,-1,1));
            }
            grid.addView(totals,-1,dp(72));
        }
        add(grid,-1,18);
    }
    static boolean removeWeekRows(JSONArray all,java.time.LocalDate day,List<JSONObject> selected,java.time.ZonedDateTime now,boolean monthly)throws JSONException{
        Map<String,Long> expected=new HashMap<>();
        for(JSONObject row:selected)expected.put(visitKey(row),row.optLong("modified"));
        if(expected.isEmpty()||expected.size()!=selected.size())return false;
        List<Integer> indices=new ArrayList<>();
        for(int i=0;i<all.length();i++){
            JSONObject row=all.getJSONObject(i);
            if(!belongs(row,monthly?2:1,now))continue;
            java.time.LocalDate date=scheduledDay(completed(row));
            if(!day.equals(monthly?sunday(date):date))continue;
            Long version=expected.remove(visitKey(row));
            if(version==null||version.longValue()!=row.optLong("modified"))return false;
            indices.add(i);
        }
        if(!expected.isEmpty())return false;
        for(int i:indices)all.put(i,removeFrom(all.getJSONObject(i),monthly?2:1));
        return true;
    }
    void deleteWeekDay(java.time.LocalDate day,List<JSONObject> selected,boolean monthly){
        int origin=monthly?6:5;
        if(screen!=origin)return;
        synchronized(DATA){
            try{
                JSONArray all=rows();
                if(!removeWeekRows(all,day,selected,reportClock(),monthly)){
                    show(origin);message("تغيّرت الزيارات، راجع القائمة وأعد المحاولة");return;
                }
                if(persist(all)){show(origin);message(monthly?"تم حذف زيارات الأسبوع المحدد":"تم حذف زيارات التاريخ المحدد");}
                else message("تعذّر حفظ الحذف");
            }catch(JSONException e){message("تعذّر حذف الزيارات");}
        }
    }
    boolean pendingArchive,pendingDaily,pendingWeekly;
    void saveReport(List<JSONObject> entries,java.time.LocalDate day,boolean archive,boolean daily,boolean weekly){
            pendingWeekly=weekly;pendingDaily=daily;pendingArchive=archive;
            pendingReport=entries;pendingDay=day;
            Intent create=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/pdf").putExtra(Intent.EXTRA_TITLE,(daily?"زيارات اليوم ":weekly?"زيارات الأسبوع ":"زيارات الشهر ")+day+".pdf");
            try{startActivityForResult(create,97);}
            catch(Exception e){pendingReport=null;message("تعذّر فتح نافذة الحفظ");}
    }
    void previewReport(java.time.LocalDate day,List<JSONObject> visits,boolean monthly,boolean fullMonth){
        previewReport(day,visits,monthly,fullMonth,false);
    }
    final class ReportSurface extends View {
        final ScaleGestureDetector pinch;
        final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
        final RectF pageRect=new RectF();
        final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
        android.graphics.pdf.PdfRenderer reader;
        Bitmap base,detail;
        float zoom=1, left,top,ratio=1,anchorX,anchorY,dragX,dragY;
        int index,count;
        volatile int revision;
        volatile boolean closed;
        final Runnable sharpen=this::renderDetail;
        ReportSurface(){
            super(MainActivity.this);
            setBackgroundColor(0xffe9edf6);
            setContentDescription("صفحة التقرير");
            pinch=new ScaleGestureDetector(getContext(),new ScaleGestureDetector.SimpleOnScaleGestureListener(){
                @Override public boolean onScaleBegin(ScaleGestureDetector d){
                    anchorX=d.getFocusX();anchorY=d.getFocusY();return base!=null;
                }
                @Override public boolean onScale(ScaleGestureDetector d){
                    float next=Math.max(1f,Math.min(6f,zoom*d.getScaleFactor()));
                    float x=d.getFocusX(),y=d.getFocusY();
                    left=x-(anchorX-left)*(next/zoom);top=y-(anchorY-top)*(next/zoom);
                    zoom=next;anchorX=x;anchorY=y;position();return true;
                }
            });
            pinch.setQuickScaleEnabled(false);pinch.setStylusScaleEnabled(false);
        }
        void position(){
            float width=getWidth()*zoom,height=width*ratio;
            left=Math.max(getWidth()-width,Math.min(0,left));
            top=height<=getHeight()?(getHeight()-height)/2f:Math.max(getHeight()-height,Math.min(0,top));
            pageRect.set(left,top,left+width,top+height);
            revision++;detail=null;removeCallbacks(sharpen);invalidate();
        }
        @Override protected void onSizeChanged(int w,int h,int ow,int oh){
            super.onSizeChanged(w,h,ow,oh);zoom=1;top=left=0;position();
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(base==null||closed)return true;
            int action=e.getActionMasked();
            pinch.onTouchEvent(e);
            if(action==MotionEvent.ACTION_DOWN)removeCallbacks(sharpen);
            if(action==MotionEvent.ACTION_MOVE&&e.getPointerCount()==1&&!pinch.isInProgress()){
                left+=e.getX()-dragX;top+=e.getY()-dragY;position();
            }
            int i=action==MotionEvent.ACTION_POINTER_UP&&e.getActionIndex()==0?1:0;
            dragX=e.getX(i);dragY=e.getY(i);
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                removeCallbacks(sharpen);postDelayed(sharpen,100);
            }
            return true;
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            if(base!=null)c.drawBitmap(base,null,pageRect,paint);
            if(detail!=null)c.drawBitmap(detail,null,new Rect(0,0,getWidth(),getHeight()),paint);
        }
        void renderDetail(){
            if(closed||base==null||pageRect.width()<=base.getWidth()||getHeight()==0)return;
            final int token=revision,p=index,w=getWidth(),h=getHeight();
            final RectF dest=new RectF(pageRect);
            worker.execute(()->{
                if(closed||token!=revision)return;
                try(android.graphics.pdf.PdfRenderer.Page sheet=reader.openPage(p)){
                    float q=Math.min(1f,(float)Math.sqrt(3600000d/((double)w*h)));
                    Bitmap tile=Bitmap.createBitmap(Math.max(1,Math.round(w*q)),Math.max(1,Math.round(h*q)),Bitmap.Config.ARGB_8888);
                    android.graphics.Matrix matrix=new android.graphics.Matrix();
                    matrix.setScale(dest.width()*q/sheet.getWidth(),dest.height()*q/sheet.getHeight());
                    matrix.postTranslate(dest.left*q,dest.top*q);
                    sheet.render(tile,null,matrix,android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    runOnUiThread(()->{if(!closed&&token==revision){detail=tile;invalidate();}else tile.recycle();});
                }catch(Exception|OutOfMemoryError unavailable){/* The base page remains visible. */}
            });
        }
        void load(int target,Runnable ready,Runnable failed){
            removeCallbacks(sharpen);revision++;base=detail=null;invalidate();
            int pixels=Math.min(1600,Math.max(1000,getWidth()));
            worker.execute(()->{
                if(closed)return;
                try(android.graphics.pdf.PdfRenderer.Page sheet=reader.openPage(target)){
                    float aspect=(float)sheet.getHeight()/sheet.getWidth();
                    Bitmap bitmap=Bitmap.createBitmap(pixels,Math.round(pixels*aspect),Bitmap.Config.ARGB_8888);
                    bitmap.eraseColor(WHITE);
                    sheet.render(bitmap,null,null,android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    int total=reader.getPageCount();
                    runOnUiThread(()->{
                        if(closed){bitmap.recycle();return;}
                        count=total;index=target;ratio=aspect;base=bitmap;zoom=1;left=top=0;position();ready.run();
                    });
                }catch(Exception|OutOfMemoryError error){runOnUiThread(failed);}
            });
        }
        void release(){
            closed=true;removeCallbacks(sharpen);base=detail=null;
            worker.execute(()->{if(reader!=null)reader.close();});worker.shutdown();
        }
    }
    void previewReport(java.time.LocalDate day,List<JSONObject> visits,boolean monthly,boolean fullMonth,boolean archive){
        int reportScreen=screen;
        boolean daily=reportScreen==4;
        android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box=column();box.setPadding(dp(8),dp(8),dp(8),dp(8));
        box.setBackground(frost(18));
        TextView label=text("جارٍ إعداد PDF",15,INK);box.addView(label,-1,dp(40));
        ReportSurface image=new ReportSurface();
        box.addView(image,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bar=line();
        Button prev=action("السابق",0xffe9e3ff,INK,null),next=action("التالي",0xffe9e3ff,INK,null);
        prev.setVisibility(View.GONE);next.setVisibility(View.GONE);
        Runnable failed=()->{if(dialog.isShowing()){dialog.dismiss();message("تعذّر عرض التقرير");}};
        java.util.function.IntConsumer go=target->{
            if(image.closed)return;
            prev.setEnabled(false);next.setEnabled(false);
            label.setText("جارٍ عرض الصفحة");
            image.load(target,()->{
                label.setText("PDF   "+(image.index+1)+" / "+image.count);
                if(image.count>1){prev.setVisibility(View.VISIBLE);next.setVisibility(View.VISIBLE);}
                prev.setEnabled(image.index>0);next.setEnabled(image.index+1<image.count);
                prev.setAlpha(prev.isEnabled()?1f:.4f);next.setAlpha(next.isEnabled()?1f:.4f);
            },failed);
        };
        prev.setOnClickListener(v->go.accept(image.index-1));
        next.setOnClickListener(v->go.accept(image.index+1));
        for(Button b:new Button[]{prev,next,action("إغلاق",0xff493cc0,WHITE,v->dialog.dismiss())}){
            b.setTextSize(14);bar.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));
        }
        {
            if(!archive){prev.setVisibility(View.GONE);next.setVisibility(View.GONE);}
            if(fullMonth||archive||reportScreen==5)bar.addView(action("حفظ PDF",0xffe9e3ff,INK,v->{
                dialog.dismiss();saveReport(visits,day,archive,daily,reportScreen==5);
            }),new LinearLayout.LayoutParams(0,dp(48),1));
        }
        box.addView(bar,-1,-2);
        dialog.setContentView(box);dialog.setOnDismissListener(d->image.release());
        dialog.show();dialog.getWindow().setLayout(-1,-1);
        image.worker.execute(()->{
            File file=null;
            try{
                file=File.createTempFile("day-",".pdf",getCacheDir());
                android.graphics.pdf.PdfDocument pdf=new android.graphics.pdf.PdfDocument();
                try(OutputStream output=new FileOutputStream(file)){if(archive)archivePdf(pdf,visits,day,daily);else summaryPdf(pdf,visits,fullMonth,monthly&&!fullMonth);pdf.writeTo(output);}finally{pdf.close();}
                android.os.ParcelFileDescriptor fd=android.os.ParcelFileDescriptor.open(file,android.os.ParcelFileDescriptor.MODE_READ_ONLY);
                android.graphics.pdf.PdfRenderer result;
                try{result=new android.graphics.pdf.PdfRenderer(fd);}catch(Exception ex){fd.close();throw ex;}
                runOnUiThread(()->{
                    if(image.closed||!dialog.isShowing()||isDestroyed()||screen!=reportScreen){result.close();return;}
                    image.reader=result;go.accept(0);
                });
            }catch(Exception|OutOfMemoryError error){runOnUiThread(failed);}
            finally{if(file!=null)file.delete();}
        });
    }

    static long visitIncome(JSONObject row){
        if(row.has("deletedId")||completed(row)<=0)return 0;
        String program=visibleValue(row.optString("program",""))
            .replaceAll("[\\p{Cf}\\p{M}ـ\\s\\p{Z}]+","");
        return "حسابالمواطن".equals(program)||"2".equals(program)?20:30;
    }
    static long reportIncome(List<JSONObject> entries){
        long total=0;
        for(JSONObject row:entries)total+=visitIncome(row);
        return total;
    }
    static final int PLUM=0xff5140c6,ROSE=0xffb41c47,SEA=0xff00765f;
    android.app.Dialog modal(LinearLayout card,int width){
        android.app.Dialog d=new android.app.Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setBackground(panel(0xfffcfcff,26));
        card.setPadding(dp(14),dp(16),dp(14),dp(14));
        ScrollView scroll=new ScrollView(this);scroll.addView(card,-1,-2);
        d.setContentView(scroll);d.setCanceledOnTouchOutside(true);
        Window w=d.getWindow();w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        w.setDimAmount(.36f);
        w.setWindowAnimations(0);
        w.setLayout(Math.min(dp(width),getResources().getDisplayMetrics().widthPixels-dp(28)),-2);
        return d;
    }
    Button modalKey(String name,int bg,int fg,View.OnClickListener listener){
        Button b=action(name,bg,fg,listener);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setElevation(0);b.setBackground(panel(bg,15));
        b.setPadding(dp(3),0,dp(3),0);b.setSingleLine(true);
        b.setAutoSizeTextTypeUniformWithConfiguration(10,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        return b;
    }
    // Required by the fixed HTTPS form. No native bridge, file access or arbitrary navigation.
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private static void enableVisitForm(android.webkit.WebSettings config){
        config.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        config.setJavaScriptCanOpenWindowsAutomatically(false);
        config.setJavaScriptEnabled(true);
    }
    void previewVisit(String raw){
        String number=digits(raw.trim());
        if(!raw.trim().equals("")&&raw.trim().matches("[٠-٩۰-۹0-9]+")&&number.matches("7[0-9]{5,6}")){
            final String url="https://field-visit-pwo-2026.web.app/?team=ahad-tharban";
            android.app.Dialog dialog=new android.app.Dialog(this,android.R.style.Theme_Material_Light_NoActionBar);
            LinearLayout layout=column();
            TextView status=text("تم التنفيذ · بانتظار حقل رقم الزيارة",15,INK);
            layout.addView(status,-1,dp(56));
            android.webkit.WebView web=new android.webkit.WebView(this);
            layout.addView(web,new LinearLayout.LayoutParams(-1,0,1));
            layout.addView(action("رجوع",SEA,WHITE,v->dialog.dismiss()),-1,dp(52));
            dialog.setContentView(layout);
            android.webkit.WebSettings settings=web.getSettings();
            settings.setAllowFileAccess(false);
            settings.setAllowContentAccess(false);
            settings.setGeolocationEnabled(false);
            settings.setDomStorageEnabled(true);
            enableVisitForm(settings);
            web.setWebViewClient(new android.webkit.WebViewClient(){
                int generation;
                public boolean shouldOverrideUrlLoading(android.webkit.WebView view,android.webkit.WebResourceRequest req){
                    return req.isForMainFrame()&&!url.equals(req.getUrl().toString());
                }
                public void onPageStarted(android.webkit.WebView view,String page,android.graphics.Bitmap icon){
                    generation++;
                    if(!url.equals(page)){view.stopLoading();status.setText("تم إيقاف الانتقال خارج صفحة الفريق");}
                }
                public void onPageFinished(android.webkit.WebView view,String page){
                    if(url.equals(page))fill(++generation,0);
                }
                void fill(int token,int attempt){
                    if(token!=generation||!dialog.isShowing()||!url.equals(web.getUrl()))return;
                    String script="(function(){\n if(location.origin!=='https://field-visit-pwo-2026.web.app'||new URLSearchParams(location.search).get('team')!=='ahad-tharban')return 'stop';\n const fields=Array.from(document.querySelectorAll('input')).filter(e=>['number','tel','text'].includes(e.type)&&!e.disabled&&!e.readOnly&&e.getClientRects().length&&/رقم الزيارة/.test([e.placeholder,e.getAttribute('aria-label'),...Array.from(e.labels||[],l=>l.textContent)].join(' ')));\n if(fields.length!==1)return 'wait';\n const field=fields[0], number='"+number+"';\n if(field.value&&field.value!==number)return 'occupied';\n if(!field.value){\n Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(field,number);\n field.dispatchEvent(new Event('input',{bubbles:true}));\n }\n return field.value===number?'done':'stop';\n})()";
                    web.evaluateJavascript(script,result->{
                        if(token!=generation||!dialog.isShowing())return;
                        if("\"wait\"".equals(result)&&attempt<40){
                            web.postDelayed(()->fill(token,attempt+1),500);
                        }else if("\"done\"".equals(result)){
                            status.setText("تم التنفيذ · تمت تعبئة "+number+" دون إرسال");
                        }else status.setText("تعذّرت التعبئة · تحقق من الحقل وتسجيل الدخول");
                    });
                }
            });
            dialog.setOnDismissListener(ignored->{web.stopLoading();layout.removeView(web);web.destroy();});
            dialog.show();
            web.loadUrl(url);
        }else message("رقم الزيارة ٦ أو ٧ خانات يبدأ بـ٧");
    }
    void askVisit(String title,String detail,String yes,String no,int tone,Runnable apply){
        askVisit(title,detail,yes,no,tone,apply,null);
    }
    void askVisit(String title,String detail,String yes,String no,int tone,Runnable apply,JSONObject visit){
        LinearLayout card=column();android.app.Dialog d=modal(card,248);
        card.setPadding(dp(8),dp(10),dp(8),dp(8));
        card.setBackground(panel(0xfffcfcff,18));
        TextView heading=text(title,16,INK);
        card.addView(heading,-1,-2);
        if(!detail.isEmpty()){
            TextView info=text(detail,14,SLATE);
            info.setTypeface(Typeface.DEFAULT);
            info.setTextDirection(View.TEXT_DIRECTION_RTL);
            card.addView(info,-1,-2);
        }
        LinearLayout keys=line();keys.setPadding(0,dp(6),0,0);card.addView(keys,-1,-2);
        keys.addView(modalKey(yes,tone,WHITE,v->{if(d.isShowing()){d.dismiss();apply.run();}}),new LinearLayout.LayoutParams(0,dp(48),1));
        keys.addView(new View(this),dp(10),1);
        keys.addView(modalKey(no,0xffeeeff8,INK,v->d.dismiss()),new LinearLayout.LayoutParams(0,dp(48),1));
        if(visit!=null){
            Button documentVisit=modalKey("تنفيذ وتوثيق",0xffc52339,WHITE,v->{
            if(!d.isShowing())return;
            String number=visit.optString("num").trim();
            if(!number.matches("[٠-٩۰-۹0-9]+")||!digits(number).matches("7[0-9]{5,6}")){
                message("رقم الزيارة ٦ أو ٧ خانات يبدأ بـ٧");return;
            }
            d.dismiss();
            if(changeVisit(visit,"منفّذة",0))previewVisit(number);
        });
            android.graphics.drawable.Drawable pen=getDrawable(android.R.drawable.ic_menu_edit).mutate();
            pen.setTint(WHITE);pen.setBounds(0,0,dp(21),dp(21));
            documentVisit.setCompoundDrawablesRelative(pen,null,null,null);
            documentVisit.setPadding(dp(15),0,dp(15),0);
            card.addView(new View(this),-1,dp(7));
            card.addView(documentVisit,-1,dp(48));
        }
        d.show();
    }
    static int sundayOffset(java.time.LocalDate first){return first.getDayOfWeek().getValue()%7;}
    void calendarSheet(java.time.LocalDate initial,boolean scheduling,java.util.function.Consumer<java.time.LocalDate> callback){
        LinearLayout card=column();android.app.Dialog d=modal(card,268);
        card.setPadding(dp(8),dp(8),dp(8),dp(8));
        card.setBackground(panel(0xfffcfcff,18));
        java.time.LocalDate today=java.time.LocalDate.now(RIYADH);
        java.time.LocalDate[] selected={initial},month={initial.withDayOfMonth(1)};
        java.time.format.DateTimeFormatter full=java.time.format.DateTimeFormatter.ofPattern("EEEE، d MMMM uuuu",new Locale("ar"));
        java.time.format.DateTimeFormatter shortMonth=java.time.format.DateTimeFormatter.ofPattern("MMMM uuuu",new Locale("ar"));
        TextView chosen=gridText("",14,PLUM,false);chosen.setBackground(panel(0xffeeebff,15));
        card.addView(chosen,-1,dp(32));
        LinearLayout nav=line();card.addView(nav,-1,dp(39));
        TextView earlier=text("›",21,INK),later=text("‹",21,INK),caption=gridText("",14,INK,false);
        for(TextView arrow:new TextView[]{earlier,later}){
            arrow.setTextDirection(View.TEXT_DIRECTION_LTR);arrow.setBackground(panel(0xfff0f1fa,14));
        }
        nav.addView(earlier,dp(34),dp(34));nav.addView(caption,new LinearLayout.LayoutParams(0,-1,1));nav.addView(later,dp(34),dp(34));
        LinearLayout grid=column();card.addView(grid,-1,-2);
        LinearLayout bottom=line();bottom.setPadding(0,dp(5),0,0);card.addView(bottom,-1,-2);
        Button save=modalKey(scheduling?"تأكيد الموعد":"حفظ",PLUM,WHITE,v->{if(d.isShowing()){d.dismiss();callback.accept(selected[0]);}});
        Button back=modalKey("إلغاء",0xfff0f1f7,INK,v->d.dismiss());
        for(Button key:new Button[]{save,back}){
            if(key!=save)bottom.addView(new View(this),dp(6),1);
            bottom.addView(key,new LinearLayout.LayoutParams(0,dp(36),key==save?1.32f:1));
        }
        class CalendarGrid{
            boolean months;
            void move(int step){
                java.time.LocalDate target=month[0].plusMonths(months?12*step:step);
                if(target.getYear()>=1970&&target.getYear()<=9999){month[0]=target;draw();}
            }
            void draw(){
                grid.removeAllViews();
                chosen.setText(selected[0].format(full));
                caption.setText((months?String.valueOf(month[0].getYear()):month[0].format(shortMonth))+"  ▾");
                earlier.setContentDescription(months?"السنة السابقة":"الشهر السابق");
                later.setContentDescription(months?"السنة التالية":"الشهر التالي");
                caption.setContentDescription(months?"عرض الأيام":"اختيار الشهر والسنة");
                if(months){
                    for(int r=0;r<4;r++){
                        LinearLayout row=line();grid.addView(row,-1,dp(44));
                        for(int j=1;j<=3;j++){
                            java.time.LocalDate target=month[0].withMonth(3*r+j);
                            TextView m=gridText(target.getMonth().getDisplayName(java.time.format.TextStyle.FULL,new Locale("ar")),14,PLUM,false);
                            m.setBackground(panel(0xffedeaff,13));
                            m.setOnClickListener(v->{month[0]=target;months=false;draw();});
                            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(36),1);p.setMargins(dp(2),0,dp(2),0);row.addView(m,p);
                        }
                    }
                    return;
                }
                LinearLayout days=line();grid.addView(days,-1,dp(22));
                for(String name:new String[]{"أحد","اثنين","ثلاثاء","أربعاء","خميس","جمعة","سبت"})
                    days.addView(gridText(name,11,SLATE,false),new LinearLayout.LayoutParams(0,-1,1));
                int offset=sundayOffset(month[0]),n=month[0].lengthOfMonth();
                LinearLayout row=null;
                for(int pos=0;pos<((offset+n+6)/7)*7;pos++){
                    if(pos%7==0){row=line();grid.addView(row,-1,dp(34));}
                    int day=pos-offset+1;
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);
                    if(day<1||day>n){row.addView(new View(MainActivity.this),lp);continue;}
                    java.time.LocalDate value=month[0].withDayOfMonth(day);
                    TextView cell=text(String.valueOf(day),14,INK);
                    cell.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,14);
                    cell.setTag(value);
                    mark(cell,value);
                    cell.setContentDescription(value.format(full)+(value.equals(today)?"، اليوم":""));
                    cell.setOnClickListener(v->{
                        if(value.equals(selected[0]))return;
                        java.time.LocalDate previous=selected[0];
                        TextView old=grid.findViewWithTag(previous);
                        selected[0]=value;
                        if(old!=null)mark(old,previous);
                        mark(cell,value);
                        chosen.setText(value.format(full));
                    });
                    row.addView(cell,lp);
                }
            }
            void mark(TextView cell,java.time.LocalDate value){
                boolean active=value.equals(selected[0]),now=value.equals(today);
                cell.setSelected(active);
                cell.setTextColor(active?WHITE:now?SEA:INK);
                if(active||now){
                    GradientDrawable bg=panel(active?PLUM:0xffe8faf4,14);
                    if(now)bg.setStroke(dp(2),active?0xff50ceb0:SEA);
                    cell.setBackground(new android.graphics.drawable.InsetDrawable(bg,dp(2)));
                }else{
                    cell.setBackground(null);
                }
            }
        }
        CalendarGrid calendar=new CalendarGrid();
        earlier.setOnClickListener(v->calendar.move(-1));later.setOnClickListener(v->calendar.move(1));
        caption.setOnClickListener(v->{calendar.months=!calendar.months;calendar.draw();});
        calendar.draw();d.show();
    }

    void reportBar(FrameLayout root,ScrollView scroll){
        boolean weekly=screen==5,monthly=screen==6;
        int bottom=!todayReport.isEmpty()?82:10;
        FrameLayout.LayoutParams area=(FrameLayout.LayoutParams)scroll.getLayoutParams();
        area.bottomMargin=dp(bottom);
        if(!weekly){
            String period=monthly?"الشهري":"اليومي";
            String amount=String.format(Locale.US,"%,d",reportIncome(todayReport));
            TextView income=text("إجمالي الدخل "+period+" = \u2066"+amount+"\u2069 ريال",18,0xff4036aa);
            income.setTextDirection(View.TEXT_DIRECTION_RTL);
            income.setGravity(Gravity.CENTER);
            income.setMaxLines(1);
            income.setAutoSizeTextTypeUniformWithConfiguration(11,18,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            if(monthly){
                add(income,44,8);
                archiveTable(((MonthScroll)scroll).sections);
            }else{
                FrameLayout.LayoutParams summary=new FrameLayout.LayoutParams(-1,dp(44),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
                summary.setMargins(dp(12),0,dp(12),dp(bottom));root.addView(income,summary);
                area.bottomMargin=dp(bottom+48);
            }
        }
        if(bottom==10)return;
        LinearLayout bar=line();bar.setBackground(frost(22));bar.setPadding(dp(8),dp(8),dp(8),dp(8));
        if(weekly){
            Button pdf=action("PDF",0xffe6e0ff,0xff46279d,v->{
                if(screen==5&&readyReport())previewReport(reportDay,todayReport,false,false);
            });
            pdf.setContentDescription("معاينة وحفظ PDF زيارات الأسبوع");
            FrameLayout.LayoutParams weeklyPdf=new FrameLayout.LayoutParams(dp(112),dp(48),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
            weeklyPdf.bottomMargin=dp(bottom);
            root.addView(pdf,weeklyPdf);
            area.bottomMargin=dp(bottom+56);
            bar.addView(action("نقل إلى الزيارات الشهرية",0xff493cc0,WHITE,v->confirmTransfer()),-1,-1);
        }
        else bar.addView(action("PDF",0xffe6e0ff,0xff46279d,v->{
            if(readyReport())previewReport(reportDay,todayReport,monthly,monthly,!monthly);
        }),-1,-1);
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,dp(66),Gravity.BOTTOM);
        p.setMargins(dp(12),0,dp(12),dp(10));root.addView(bar,p);
    }
    boolean readyReport(){
        if(todayReport==null||todayReport.isEmpty()){message("لا توجد زيارات");return false;}
        return true;
    }
    void confirmTransfer(){
        if(screen!=5||!readyReport())return;
        List<JSONObject> selected=todayReport;
        java.time.LocalDate month=reportDay;
        askVisit("نقل للشهرية؟",selected.size()+" زيارة","نقل","رجوع",PLUM,()->{
            if(screen!=5||selected!=todayReport){message("تغيّرت القائمة، راجعها قبل النقل");return;}
            transferWeek(month,selected);
        });

    }
    static void moveIntoMonth(JSONObject item,java.time.ZonedDateTime now)throws JSONException{
        long stamp=completed(item);
        if(stamp<=0||item.has("deletedId"))throw new JSONException("Invalid visit");
        item.put("completedAt",stamp)
            .put("sentToMonth",scheduledDay(stamp).toEpochDay())
            .put("modified",Math.max(now.toInstant().toEpochMilli(),item.optLong("modified")+1));
    }
    void transferWeek(java.time.LocalDate month,List<JSONObject> selected){
        if(screen!=5)return;
        synchronized(DATA){
            try{
                JSONArray all=rows();
                java.time.ZonedDateTime now=reportClock();
                if(!sunday(now.toLocalDate()).equals(sunday(month))){show(5);message("تغيّر الأسبوع، راجع القائمة");return;}
                Map<String,Long> expected=new HashMap<>();
                for(JSONObject row:selected)expected.put(visitKey(row),row.optLong("modified"));
                List<JSONObject> matches=new ArrayList<>();
                for(int i=0;i<all.length();i++){
                    JSONObject item=all.getJSONObject(i);
                    if(!belongs(item,1,now))continue;
                    Long version=expected.remove(visitKey(item));
                    if(version==null||version!=item.optLong("modified")){show(5);message("تغيرت القائمة، راجعها قبل النقل");return;}
                    matches.add(item);
                }
                if(matches.isEmpty()||matches.size()!=selected.size()){show(5);message("تغيرت القائمة، أعد المحاولة");return;}
                for(JSONObject item:matches)moveIntoMonth(item,now);
                if(persist(all)){show(6);message("تم نقل الأسبوع");}
                else message("تعذّر حفظ النقل");
            }catch(JSONException e){message("تعذّر نقل الزيارات");}
        }
    }
    void exportResult(Uri uri){
        List<JSONObject> entries=pendingReport;java.time.LocalDate day=pendingDay;boolean archive=pendingArchive,daily=pendingDaily,weekly=pendingWeekly;
        pendingReport=null;pendingDay=null;
        if(uri==null)return;
        if(!contentFile(uri)){message("اختر موقع حفظ صالحًا");return;}
        if(entries==null||day==null){message("أعد اختيار PDF لحفظ التقرير");return;}
        BACKUP.execute(()->{
            try{
                android.graphics.pdf.PdfDocument pdf=new android.graphics.pdf.PdfDocument();
                try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){
                    if(out==null)throw new IOException();
                    if(archive)archivePdf(pdf,entries,day,daily);else summaryPdf(pdf,entries,!weekly,false);
                    pdf.writeTo(out);
                }finally{pdf.close();}
                runOnUiThread(()->message("تم حفظ ملف PDF"));
            }catch(Exception e){runOnUiThread(()->message("تعذّر حفظ PDF، اختر موقعًا آخر"));}
        });
    }
    static void reportText(Canvas c,Paint p,String value,float center,float y,float width,float size){
        p.setColor(Color.BLACK);p.setTextSize(size);p.setTextScaleX(1);
        float measure=p.measureText(value);
        if(measure>width)p.setTextScaleX(width/measure);
        c.drawText(value,center,y-(p.ascent()+p.descent())/2,p);
        p.setTextScaleX(1);
    }
    static TreeMap<java.time.LocalDate,Integer> summaryDays(List<JSONObject> entries){
        TreeMap<java.time.LocalDate,Integer> days=new TreeMap<>();
        for(JSONObject r:entries){
            java.time.LocalDate day=scheduledDay(completed(r));
            days.put(day,days.getOrDefault(day,0)+1);
        }
        return days;
    }
    static Map<java.time.YearMonth,List<JSONObject>> archiveMonths(JSONArray all,java.time.ZonedDateTime now)throws JSONException{
        Map<java.time.YearMonth,List<JSONObject>> groups=new TreeMap<>(Collections.reverseOrder());
        for(int i=0;i<all.length();i++){
            JSONObject item=all.getJSONObject(i);
            long stamp=completed(item);
            if(!belongs(item,ARCHIVED_MONTH,now))continue;
            java.time.YearMonth key=java.time.YearMonth.from(scheduledDay(stamp));
            groups.computeIfAbsent(key,k->new ArrayList<>()).add(item);
        }
        for(List<JSONObject> entries:groups.values())entries.sort((a,b)->Long.compare(completed(a),completed(b)));
        return groups;
    }
    static String monthLabel(java.time.LocalDate day){
        return day.format(java.time.format.DateTimeFormatter.ofPattern("MMMM",new Locale("ar")))+" "+day.getYear();
    }
    void archiveTable(LinearLayout sections){
        LinearLayout grid=column();grid.setBackground(frost(18));grid.setClipToOutline(true);
        LinearLayout head=line();head.setBackgroundColor(0xffdfd9ff);
        head.addView(text("اسم الشهر",15,0xff47288c),new LinearLayout.LayoutParams(0,-1,2));
        head.addView(text("الإجراء",15,0xff47288c),new LinearLayout.LayoutParams(0,-1,1));
        grid.addView(head,-1,dp(44));
        try{
            Map<java.time.YearMonth,List<JSONObject>> history=archiveMonths(monthRows,reportSnapshot);
            monthRows=null;
            if(history.isEmpty())grid.addView(text("لا توجد زيارات سابقة",14,SLATE),-1,dp(52));
            int n=0;
            for(Map.Entry<java.time.YearMonth,List<JSONObject>> e:history.entrySet()){
                java.time.LocalDate day=e.getKey().atDay(1);
                LinearLayout row=line();row.setBackgroundColor(n++%2==0?0xeaffffff:0xddf6f5ff);
                row.addView(text(monthLabel(day),16,INK),new LinearLayout.LayoutParams(0,-1,2));
                Button view=action("عرض",0xffe9e3ff,0xff542bad,v->previewReport(day,e.getValue(),true,false,true));
                view.setContentDescription("عرض زيارات "+monthLabel(day));
                row.addView(view,new LinearLayout.LayoutParams(0,dp(48),1));
                grid.addView(row,-1,dp(60));
            }
        }catch(JSONException err){grid.addView(text("تعذّر قراءة الأرشيف",14,INK),-1,dp(48));}
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
        params.setMargins(body.getPaddingLeft(),dp(6),body.getPaddingRight(),dp(16));
        sections.addView(grid,params);
    }
    static int archivePages(int count){return Math.max(1,(count+33)/34);}
    void archivePdf(android.graphics.pdf.PdfDocument pdf,List<JSONObject> entries,java.time.LocalDate day,boolean daily){
        int pages=archivePages(entries.size()),limit=(entries.size()+pages-1)/pages;
        int[] x=daily?new int[]{22,124,275,394,529,655,919,968}:new int[]{22,118,248,350,475,579,797,920,968};
        java.time.format.DateTimeFormatter dateFmt=java.time.format.DateTimeFormatter.ofPattern("dd-MM-uuuu",Locale.US);
        String[] names={"مبلغ الزيارة","نوع الزيارة","رقم الزيارة","رقم الجوال","المنطقة","الاسم","الرقم"};
        if(!daily)names=new String[]{"مبلغ الزيارة","نوع الزيارة","رقم الزيارة","رقم الجوال","المنطقة","الاسم","تاريخ التنفيذ","الرقم"};
        for(int p=0;p<pages;p++){
            android.graphics.pdf.PdfDocument.Page sheet=pdf.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(990,1200,p+1).create());
            try{
                Canvas c=sheet.getCanvas();c.drawColor(Color.WHITE);
                Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);ink.setTextAlign(Paint.Align.CENTER);ink.setTypeface(Typeface.DEFAULT_BOLD);
                reportText(c,ink,daily?"زيارات يوم "+day.format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-uuuu",Locale.US)):"زيارات شهر "+monthLabel(day),495,44,780,28);
                reportText(c,ink,(p+1)+" / "+pages,80,44,110,16);
                int first=p*limit,count=Math.min(limit,entries.size()-first);
                int step=Math.min(44,1000/(limit+1));
                for(int r=0;r<=count;r++){
                    int top=88+r*step;
                    ink.setColor(r==0?0xffded9ff:r%2==0?0xfff3f3fc:Color.WHITE);
                    c.drawRect(22,top,968,top+step,ink);
                    String[] values=names;
                    if(r>0){
                        JSONObject item=entries.get(first+r-1);
                        values=new String[]{visitIncome(item)+" ريال",item.optString("program"),item.optString("num"),displayPhone(item.optString("phone")),item.optString("city"),item.optString("person"),String.valueOf(first+r)};
                        if(!daily){
                            values=Arrays.copyOf(values,8);
                            values[7]=values[6];
                            values[6]=dateFmt.format(scheduledDay(completed(item)));
                        }
                    }
                    ink.setTypeface(r==0?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
                    for(int j=0;j<values.length;j++)reportText(c,ink,values[j],(x[j]+x[j+1])/2f,top+step/2f,x[j+1]-x[j]-10,16);
                }
                int end=88+(count+1)*step;ink.setColor(0xffb9bbd5);
                for(int pos:x)c.drawLine(pos,88,pos,end,ink);
                for(int r=0;r<=count+1;r++)c.drawLine(22,88+r*step,968,88+r*step,ink);
                if(p+1==pages){
                    ink.setColor(0xffe7e3ff);c.drawRect(22,end+14,968,end+76,ink);
                    ink.setTypeface(Typeface.DEFAULT_BOLD);
                    reportText(c,ink,"إجمالي الزيارات  "+entries.size(),730,end+45,450,21);
                    reportText(c,ink,"إجمالي المبلغ  "+reportIncome(entries)+" ريال",260,end+45,450,21);
                }
            }finally{pdf.finishPage(sheet);}
        }
    }
    String monthWeekHeading(java.time.LocalDate visitDate){
        java.time.LocalDate start=sunday(visitDate);
        java.time.LocalDate[] limits=monthRange(start,visitDate);
        java.time.format.DateTimeFormatter fmt=java.time.format.DateTimeFormatter.ofPattern("d-M-uuuu",Locale.US);
        String from=weekNames[limits[0].getDayOfWeek().getValue()-1]+" \u2066"+limits[0].format(fmt)+"\u2069";
        String to=weekNames[limits[1].getDayOfWeek().getValue()-1]+" \u2066"+limits[1].format(fmt)+"\u2069";
        return "الأسبوع "+weekOrdinal(start,visitDate)+" ("+(limits[0].equals(limits[1])?from:"من "+from+" إلى "+to)+")";
    }
    void summaryPdf(android.graphics.pdf.PdfDocument pdf,List<JSONObject> entries,boolean fullMonth,boolean monthWeek){
        TreeMap<java.time.LocalDate,Integer> days=summaryDays(entries);
        java.time.LocalDate first=days.firstKey();
        android.graphics.pdf.PdfDocument.Page page=pdf.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,1).create());
        try{
            Canvas c=page.getCanvas();c.drawColor(Color.WHITE);
            Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);pen.setTextAlign(Paint.Align.CENTER);
            pen.setStrokeWidth(.8f);pen.setTypeface(Typeface.DEFAULT_BOLD);
            reportText(c,pen,fullMonth?"زيارات الشهر":"زيارات الأسبوع",297,49,530,28);
            for(int y:new int[]{85,88,142,145})c.drawLine(22,y,573,y,pen);
            String total="إجمالي الزيارات المنفذة "+entries.size();
            if(monthWeek){
                reportText(c,pen,monthWeekHeading(first),297.5f,103,535,18);
                reportText(c,pen,total,297.5f,129,535,15);
            }else{
                String month=first.format(java.time.format.DateTimeFormatter.ofPattern("MMMM",new Locale("ar")))+" "+first.getYear();
                reportText(c,pen,month,458,115,225,18);
                reportText(c,pen,total,141,115,235,16);
            }
            int[] x={22,222,367,510,573};
            float step=Math.min(48f,580f/(days.size()+1));
            float size=Math.min(17f,step*.62f);
            pen.setColor(0xffe7e7e7);c.drawRect(22,169,573,169+step,pen);
            String[] names={"عدد الزيارات المنفذة","التاريخ","اليوم","الرقم"};
            for(int j=0;j<4;j++)reportText(c,pen,names[j],(x[j]+x[j+1])/2f,169+step/2,x[j+1]-x[j]-8,Math.min(15f,size));
            int index=0;
            java.time.format.DateTimeFormatter fmt=java.time.format.DateTimeFormatter.ofPattern(fullMonth?"d-M-uuuu":"dd-MM-uuuu",Locale.US);
            for(Map.Entry<java.time.LocalDate,Integer> entry:days.entrySet()){
                java.time.LocalDate d=entry.getKey();int count=entry.getValue();index++;
                String[] values={fullMonth?count+(count>=3&&count<=10?" زيارات":" زيارة"):String.valueOf(count),d.format(fmt),weekNames[d.getDayOfWeek().getValue()-1],String.valueOf(index)};
                for(int j=0;j<4;j++)reportText(c,pen,values[j],(x[j]+x[j+1])/2f,169+(index+.5f)*step,x[j+1]-x[j]-8,size);
            }
            float footer=169+(index+1)*step;
            pen.setColor(0xffededed);
            c.drawRect(22,footer,573,footer+46,pen);
            String amount=String.format(Locale.US,"%,d",reportIncome(entries));
            reportText(c,pen,"إجمالي الدخل = "+amount+" ريال",297.5f,footer+23,525,19);
            c.drawLine(22,footer,22,footer+46,pen);
            c.drawLine(573,footer,573,footer+46,pen);
            c.drawLine(22,footer+46,573,footer+46,pen);
            for(int pos:x)c.drawLine(pos,169,pos,footer,pen);
            for(int i=0;i<=index+1;i++)c.drawLine(22,169+i*step,573,169+i*step,pen);
        }finally{pdf.finishPage(page);}
    }
    @Override public Object onRetainNonConfigurationInstance(){
        return new Object[]{profile,pendingReport,pendingDay,pendingArchive,pendingDaily,pendingWeekly};
    }
    void deleteToday(JSONObject source){
        if(screen!=4)return;
        synchronized(DATA){
            try{
                JSONArray all=rows();int found=-1;
                String key=visitKey(source);
                for(int i=0;i<all.length();i++){
                    JSONObject item=all.getJSONObject(i);
                    if(visitKey(item).equals(key)){
                        if(found!=-1){message("توجد زيارتان متطابقتان");return;}
                        found=i;
                    }
                }
                if(found<0||!belongs(all.getJSONObject(found),0,reportClock())
                    ||source.optLong("modified")!=all.getJSONObject(found).optLong("modified")){
                    message("تغيّرت الزيارة، راجع السجل");show(4);return;
                }
                all.put(found,removeDailyVisit(all.getJSONObject(found)));
                if(persist(all))show(4);else message("تعذّر حفظ التغيير");
            }catch(JSONException e){message("تعذّر تحديث الزيارة");}
        }
    }
    void todayTable(List<JSONObject> entries,java.time.LocalDate day){
        LinearLayout banner=line();
        TextView date=gridText(weekNames[day.getDayOfWeek().getValue()-1]+"  \u2066"+
            day.format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-uuuu",Locale.US))+"\u2069",16,INK,false);
        date.setBackground(frost(24));date.setPadding(dp(8),0,dp(8),0);
        android.graphics.drawable.Drawable calendar=getDrawable(android.R.drawable.ic_menu_my_calendar).mutate();
        calendar.setTint(0xff6243ca);calendar.setBounds(0,0,dp(22),dp(22));
        date.setCompoundDrawables(null,null,calendar,null);
        date.setCompoundDrawablePadding(dp(4));
        banner.addView(date,new LinearLayout.LayoutParams(0,-1,1.55f));
        banner.addView(new View(this),dp(7),1);
        TextView count=gridText("الزيارات المنفذة "+entries.size(),15,0xff552eb5,false);
        count.setBackground(panel(0xcce3dcff,24));count.setPadding(dp(7),0,dp(7),0);
        banner.addView(count,new LinearLayout.LayoutParams(0,-1,1));
        add(banner,48,12);
        LinearLayout grid=column();grid.setBackground(frost(18));grid.setClipToOutline(true);
        HorizontalScrollView pane=visitPane(grid);pane.setHorizontalScrollBarEnabled(true);
        add(pane,-1,18);
        int[] widths={36,175,92,130,96,80};
        int extra=Math.max(0,getResources().getDisplayMetrics().widthPixels-body.getPaddingLeft()-body.getPaddingRight()-dp(609));
        String[] titles={"#","الاسم","المدينة","الجوال","رقم الزيارة","الإجراءات"};
        LinearLayout head=line();head.setBackgroundColor(0xffdfd9ff);
        for(int i=0;i<6;i++){
            widths[i]=dp(widths[i])+(i==1?extra:0);
            head.addView(gridText(titles[i],15,0xff47288c,false),widths[i],-1);
        }
        grid.addView(head,-1,dp(46));
        int index=0;
        for(JSONObject item:entries){
            LinearLayout row=line();row.setBackgroundColor((index%2==0)?0xeaffffff:0xddf6f5ff);
            row.addView(text(String.valueOf(++index),15,INK),widths[0],-1);
            String[] values={item.optString("person"),item.optString("city"),displayPhone(item.optString("phone")),item.optString("num")};
            for(int j=0;j<4;j++){
                TextView label=gridText(values[j],16,INK,j>=2);
                label.setPadding(dp(3),0,dp(3),0);
                label.setTooltipText(values[j]);row.addView(label,widths[j+1],-1);
            }
            LinearLayout actions=line();actions.setGravity(Gravity.CENTER);
            Button remove=action("حذف",0xffffe5f0,0xffac184d,
                v->askVisit("حذف الزيارة من اليوم والأسبوع والشهر؟",item.optString("person"),"حذف","رجوع",ROSE,()->deleteToday(item)));
            remove.setTextSize(14);remove.setMinWidth(0);remove.setMinimumWidth(0);
            remove.setPadding(0,0,0,0);actions.addView(remove,dp(64),dp(48));
            row.addView(actions,widths[5],-1);
            grid.addView(row,-1,dp(64));
            View separator=new View(this);separator.setBackgroundColor(0xffdfdbfa);grid.addView(separator,-1,dp(1));
        }
    }
    void list(int period){
        java.time.ZonedDateTime now=reportSnapshot;
        try{
            JSONArray all=rows(); int count=0;
            if(period>=0&&period<=2){
                all=reportRows(all);
                if(period==2)monthRows=all;
                List<JSONObject> today=new ArrayList<>();
                for(int i=0;i<all.length();i++)if(belongs(all.getJSONObject(i),period,now))today.add(all.getJSONObject(i));
                todayReport=today;reportDay=now.toLocalDate();
                if(period==1)weekBanner();
                if(!today.isEmpty()){
                    today.sort((a,b)->Long.compare(completed(b),completed(a)));
                    if(period>0)weekTable(today,period==2);else todayTable(today,reportDay);return;
                }
            }
            TreeMap<Long,List<String>> sorted=new TreeMap<>(Collections.reverseOrder());
            for(int i=0;i<all.length();i++){
                JSONObject r=all.getJSONObject(i); long time=completed(r);
                if(!belongs(r,period,now))continue;
                String s=r.optString("person")+(stateOf(r).isEmpty()?"":"  ·  "+stateOf(r));
                for(String k:new String[]{"city","phone","num","program"})
                    if(!r.optString(k).isEmpty())s+="\n"+(k.equals("num")?"رقم الزيارة  ":k.equals("city")?"المدينة  ":k.equals("phone")?"الجوال  ":"البرنامج  ")+(k.equals("phone")?displayPhone(r.optString(k)):r.optString(k));
                s+="\n"+java.text.DateFormat.getDateTimeInstance().format(new Date(time));
                if(!sorted.containsKey(time))sorted.put(time,new ArrayList<String>());
                sorted.get(time).add(s);count++;
            }
            add(text(count==0?"لا توجد زيارات":"عدد الزيارات "+count,16,GREEN),-1,12);
            for(List<String> group:sorted.values())for(String s:group){
                TextView card=text(s,15,INK);card.setLineSpacing(dp(4),1);card.setBackground(visitSurface(false));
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
    static class CardLines {
        // Choose the slope that concentrates sampled ink into horizontal text rows.
        static void straighten(byte[] p,int w,int left,int top,int width,int height){
            int step=Math.max(2,width/105),stride=Math.max(2,width/360);
            int[] xs=new int[4096],ys=new int[4096];
            int n=0;
            for(int y=0;y<height;y+=stride){
                for(int x=step;x<width-step;x+=stride){
                    int i=(top+y)*w+left+x,v=p[i]&255;
                    if((p[i-step]&255)>v+14&&(p[i+step]&255)>v+14){
                        if(n==xs.length)return;
                        xs[n]=x-width/2;ys[n++]=y;
                    }
                }
            }
            if(n<100)return;
            int[] bins=new int[height+width+2];
            int best=0,score=0,flat=0;
            for(int k=-12;k<=12;k++){
                Arrays.fill(bins,0);
                int value=0;
                for(int j=0;j<n;j++){
                    int row=(ys[j]+width/2-Math.round(xs[j]*k/115f))/stride;
                    value+=bins[row]++;
                }
                if(k==0)flat=value;
                if(value>score){score=value;best=k;}
            }
            if(best==0||score<flat*1.04)return;
            int[] shift=new int[width];
            for(int x=0;x<width;x++)shift[x]=Math.round((x-width/2)*best/115f);
            // Traverse each half in the safe direction so no second frame is needed.
            for(int pass=0;pass<2;pass++){
                boolean positive=pass==0;
                int lo=positive==(best>0)?width/2:0,hi=lo==0?width/2:width;
                for(int j=0;j<height;j++){
                    int y=positive?j:height-1-j,base=(top+y)*w+left;
                    for(int x=lo;x<hi;x++){
                        int source=y+shift[x];
                        p[base+x]=source<0||source>=height?(byte)255:p[base+x+shift[x]*w];
                    }
                }
            }
        }
        static ArrayList<int[]> find(byte[] p,int w,int h,int x0,int y0,int width,int height){
            ArrayList<int[]> lines=new ArrayList<>();
            int step=Math.max(2,width/95),start=-1,end=-1;
            int[] ink=new int[width];
            for(int y=0;y<=height;y++){
                int n=0,run=0,last=-width,first=0;
                for(int x=step;y<height&&x<width-step;x++){
                    int i=(y+y0)*w+x+x0,v=p[i]&255;
                    if((p[i-step]&255)>v+14&&(p[i+step]&255)>v+14){
                        // Count a single text cluster. A badge to its right must not
                        // bridge the blank rows between the heading and the name.
                        if(x-last>Math.max(2,width/14)){run=0;first=x;}
                        last=x;
                        run++;
                        if(x-first>=width/18)n=Math.max(n,run);
                        ink[x]=y+1;
                    }
                }
                if(n>=Math.max(8,width/44)){
                    if(start<0)start=y;
                    end=y;
                }else if(start>=0&&(y==height||y-end>Math.max(2,width/130))){
                    int t=end-start+1;
                    if(t>=Math.max(6,width/95)&&t<width/11){
                        int left=-1,right=-1,l=0,r=0;
                        for(int x=0;x<width;x++)if(ink[x]>start){
                            if(left<0||x-right>Math.max(width/38,t))left=x;
                            right=x;
                            if(right-left>r-l){r=right;l=left;}
                        }
                        if(r-l>t*2)lines.add(new int[]{l+x0,start+y0,r+x0,end+y0});
                    }
                    start=-1;
                }
            }
            return lines;
        }
        static int[] box(int[] line,int w,int h){
            int pad=Math.max(w/68,(line[3]-line[1]+1)/2);
            return new int[]{Math.max(0,line[0]-pad),Math.max(0,line[1]-pad),Math.min(w,line[2]+pad+1),Math.min(h,line[3]+pad+1)};
        }
    }
    static String[] tabletRecord(String raw){
        if(raw==null)return null;
        String[] d=cameraFields(raw.replaceAll("[\\u064b-\\u065f]",""));
        if(d==null||!d[2].matches("7[0-9]{5,6}")||!d[3].matches("05[0-9]{8}"))return null;
        if(!d[0].matches("[\\p{L} .'-]{2,65}")||d[0].matches(".*(?:الزيارة|الزياره|المستفيد|الجوال|الهاتف|الهوية|تفاصيل|البيانات|العنوان|الموعد|الاسم|المدينة|المنطقة|تاريخ|الرئيسية|البرنامج).*"))return null;
        if(!d[1].matches("[\\p{L} ]{2,40}")||d[1].matches(".*(?:الزيارة|الجوال|الموعد|العنوان|رقم|تاريخ).*"))d[1]="";
        return d;
    }
    static boolean sameTabletVisit(String[] a,String[] b){
        return a!=null&&b!=null&&a[2].equals(b[2])&&a[3].equals(b[3])&&a[0].equals(b[0]);
    }
    public static class LiveCamera extends Activity implements TextureView.SurfaceTextureListener {
        Camera cam;
        TextureView preview;
        FrameLayout stage,frame;
        TextView hint,summary,resultBanner;
        long bannerUntil;
        String justSaved="";
        void showScanLabel(String label,boolean saved){
            long now=android.os.SystemClock.elapsedRealtime();
            if(saved||"تم بنجاح".equals(label)||"مكرر".equals(label)){
                saved=saved||"تم بنجاح".equals(label);
                resultBanner.setText(saved?"تم بنجاح":"مكرر");
                resultBanner.setTextColor(saved?0xff74f5c6:0xffffcf66);
                hint.setVisibility(View.INVISIBLE);
                resultBanner.setVisibility(View.VISIBLE);
                bannerUntil=now+1600;
            }else if(now>=bannerUntil||label.startsWith("تعذّ")){
                resultBanner.setVisibility(View.GONE);
                hint.setVisibility(View.VISIBLE);
                hint.setText(label);
            }
        }
        static final String SCAN_HINT="الرجاء إظهار الاسم ورقم الزيارة ورقم الجوال معًا";
        volatile boolean busy,reviewing;
        volatile int generation;
        boolean active;
        long last;
        int count;
        String[] prior;
        int priorToken;
        final Set<String> seen=new HashSet<>();
        final java.util.concurrent.ExecutorService labels=java.util.concurrent.Executors.newFixedThreadPool(2);
        final java.util.concurrent.ExecutorService reader=java.util.concurrent.Executors.newSingleThreadExecutor();

        int px(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
        static int scanInset(int height){return Math.round(height*.25f);}
        static int[] enhance(byte[] gray,int stride,int left,int top,int width,int height){
            int[] hist=new int[256];
            int samples=0;
            for(int y=0;y<height;y+=3)for(int x=0;x<width;x+=3){
                hist[gray[(top+y)*stride+left+x]&255]++;samples++;
            }
            int lo=0,hi=255,cut=samples/200,n=0;
            while(lo<255&&(n+=hist[lo])<=cut)lo++;
            n=0;
            while(hi>0&&(n+=hist[hi])<=cut)hi--;
            int range=hi-lo;
            float gain=range<30?1f:Math.max(1f,Math.min(1.8f,230f/range));
            float bias=gain==1f?0f:128f-(lo+hi)*.5f*gain;
            int[] lut=new int[256];
            for(int i=0;i<256;i++)lut[i]=0xff000000|Math.max(0,Math.min(255,Math.round(i*gain+bias)))*65793;
            int[] out=new int[width*height];
            for(int y=0;y<height;y++)for(int x=0;x<width;x++){
                int p=(top+y)*stride+left+x,v=gray[p]&255;
                if(x>0&&x+1<width&&y>0&&y+1<height){
                    int edges=4*v-(gray[p-1]&255)-(gray[p+1]&255)-(gray[p-stride]&255)-(gray[p+stride]&255);
                    if(Math.abs(edges)>20)v+=Math.max(-18,Math.min(18,edges/7));
                }
                out[y*width+x]=lut[Math.max(0,Math.min(255,v))];
            }
            return out;
        }
        class Guide extends View{
            final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
            Guide(){super(LiveCamera.this);}
            protected void onDraw(Canvas c){
                float w=getWidth(),h=getHeight(),x=w*.035f,y=scanInset(getHeight());
                pen.setStyle(Paint.Style.FILL);pen.setColor(0x99071124);
                c.drawRect(0,0,w,y,pen);c.drawRect(0,h-y,w,h,pen);
                c.drawRect(0,y,x,h-y,pen);c.drawRect(w-x,y,w,h-y,pen);
                pen.setStyle(Paint.Style.STROKE);pen.setColor(0xff71f1d4);pen.setStrokeWidth(px(2));
                c.drawRoundRect(x,y,w-x,h-y,px(16),px(16),pen);
            }
        }
        Button key(String label,int fg,int bg){
            Button button=new Button(this);button.setText(label);button.setTextColor(fg);button.setTextSize(16);
            GradientDrawable d=new GradientDrawable();d.setColor(bg);d.setCornerRadius(px(27));button.setBackground(d);
            return button;
        }
        protected void onCreate(Bundle b){
            super.onCreate(b);
            if(android.os.Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false);
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
            root.setFilterTouchesWhenObscured(true);root.setFitsSystemWindows(true);root.setBackgroundColor(NIGHT);
            hint=new TextView(this);hint.setGravity(Gravity.CENTER);hint.setTextColor(WHITE);hint.setTextSize(16);hint.setMaxLines(1);hint.setAutoSizeTextTypeUniformWithConfiguration(10,16,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
            hint.setText(SCAN_HINT);
            hint.setPadding(px(12),px(9),px(12),px(9));FrameLayout header=new FrameLayout(this);
            header.addView(hint,-1,-1);
            resultBanner=new TextView(this);resultBanner.setGravity(Gravity.CENTER);
            resultBanner.setTypeface(Typeface.DEFAULT_BOLD);resultBanner.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,27);
            resultBanner.setVisibility(View.GONE);header.addView(resultBanner,-1,-1);
            root.addView(header,-1,px(50));
            stage=new FrameLayout(this);stage.setBackgroundColor(Color.BLACK);
            root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
            frame=new FrameLayout(this);stage.addView(frame,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
            preview=new TextureView(this);frame.addView(preview);preview.setSurfaceTextureListener(this);
            frame.addView(new Guide());preview.setOnClickListener(v->focus());
            summary=new TextView(this);summary.setTextColor(0xff71f1d4);summary.setGravity(Gravity.CENTER);
            summary.setTextSize(16);summary.setVisibility(View.INVISIBLE);
            root.addView(summary,-1,px(68));
            LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER);
            Button close=key("إنهاء",NIGHT,0xff71f1d4);close.setOnClickListener(v->finish());
            bar.setPadding(px(16),0,px(16),px(14));
            bar.addView(close,new LinearLayout.LayoutParams(px(164),px(50)));
            root.addView(bar,-1,-2);setContentView(root);
            reader.execute(()->{try{warmReader();}catch(IOException|RuntimeException|LinkageError|OutOfMemoryError ignored){}});
        }
        void focusOnCard(){
            try{
                Camera.Parameters p=cam.getParameters();
                List<Camera.Area> center=Collections.singletonList(new Camera.Area(new Rect(-425,-720,425,720),950));
                if(p.getMaxNumFocusAreas()>0)p.setFocusAreas(center);
                if(p.getMaxNumMeteringAreas()>0)p.setMeteringAreas(center);
                cam.setParameters(p);
            }catch(RuntimeException ignored){}
        }
        void focus(){
            if(cam==null)return;
            try{cam.cancelAutoFocus();cam.autoFocus((ok,c)->{
                if(c==cam)try{c.cancelAutoFocus();}catch(RuntimeException ignored){}
            });}catch(RuntimeException ignored){}
        }
        protected void onResume(){super.onResume();active=true;if(preview.isAvailable())open();}
        protected void onPause(){active=false;release();super.onPause();}
        protected void onDestroy(){
            
            reader.execute(()->{labels.shutdown();if(names!=null)names.recycle();if(arabic!=null)arabic.recycle();if(numeric!=null)numeric.recycle();});
            reader.shutdown();super.onDestroy();
        }
        public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){open();}
        public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}
        public void onSurfaceTextureUpdated(SurfaceTexture s){}
        public boolean onSurfaceTextureDestroyed(SurfaceTexture s){release();return true;}
        void release(){
            generation++;bannerUntil=0;showScanLabel(SCAN_HINT,false);
            if(tones!=null){tones.release();tones=null;}
            Camera c=cam;cam=null;
            if(c!=null){
                try{c.setPreviewCallbackWithBuffer(null);c.stopPreview();}catch(RuntimeException ignored){}
                c.release();
            }
        }
        static void scanPixels(byte[] src,byte[] out,int w,int h,int rotation){
            int dx=w*35/1000,dy=scanInset(h);
            for(int y=dy;y<h-dy;y++){
                int p=y*w+dx;
                int k=rotation==90?(w-1-dx)*h+y:rotation==270?dx*h+h-1-y:
                    rotation==180?w*h-1-p:p;
                int step=rotation==90?-h:rotation==270?h:rotation==180?-1:1;
                for(int x=dx;x<w-dx;x++,k+=step)out[p++]=src[k];
            }
        }
        Camera.Size previewSize(List<Camera.Size> sizes){
            Camera.Size best=null;
            for(Camera.Size s:sizes){
                if(s.width>2560||s.height>1920||s.width*3<s.height*4)continue;
                if(best==null||s.height>best.height||(s.height==best.height&&s.width<best.width))best=s;
            }
            return best!=null?best:choose(sizes,1920,4d/3);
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
                cam=Camera.open(id);ratio=100;noZoom=false;settleUntil=0;hint.setText(SCAN_HINT);
                int rotation=(info.orientation-getWindowManager().getDefaultDisplay().getRotation()*90+360)%360;
                Camera.Parameters params=cam.getParameters();
                Camera.Size size=previewSize(params.getSupportedPreviewSizes());

                params.setPreviewSize(size.width,size.height);
                params.setPreviewFormat(ImageFormat.NV21);
                if(params.getSupportedAntibanding()!=null && params.getSupportedAntibanding().contains("auto"))params.setAntibanding("auto");

                if(params.getSupportedFocusModes().contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))
                    params.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
                cam.setParameters(params);cam.setDisplayOrientation(rotation);
                focusOnCard();


                int w=rotation%180==0?size.width:size.height,h=rotation%180==0?size.height:size.width;
                float fit=Math.min(stage.getWidth()/(float)w,stage.getHeight()/(float)h);
                frame.setLayoutParams(new FrameLayout.LayoutParams(Math.round(w*fit),Math.round(h*fit),Gravity.CENTER));
                cam.setPreviewTexture(preview.getSurfaceTexture());
                int token=++generation;
                byte[] copy=new byte[w*h],gray=new byte[w*h];
                cam.setPreviewCallbackWithBuffer((bytes,c)->{
                    if(c!=cam||bytes==null)return;
                    long now=android.os.SystemClock.elapsedRealtime();
                    if(!busy&&!reviewing&&now>=settleUntil&&now-last>=65){
                        busy=true;last=now;
                        System.arraycopy(bytes,0,copy,0,w*h);
                        reader.execute(()->{
                            try{
                                scanPixels(copy,gray,w,h,rotation);
                                readFrame(token,gray,w,h);
                            }finally{busy=false;}
                        });
                    }
                    try{c.addCallbackBuffer(bytes);}catch(RuntimeException ignored){}
                });
                for(int i=0;i<3;i++)cam.addCallbackBuffer(new byte[size.width*size.height*3/2]);
                cam.startPreview();
            }catch(Exception e){release();hint.setText("تعذر فتح الكاميرا. ارجع واختر صورة من الجهاز");}
        }
        com.googlecode.tesseract.android.TessBaseAPI arabic,numeric,names;
        void warmReader()throws IOException{
            if(arabic==null||numeric==null){
                String path=prepareModels(this,true).getAbsolutePath()+"/";
                if(arabic==null){
                    arabic=new com.googlecode.tesseract.android.TessBaseAPI();
                    if(!arabic.init(path,"ara")){arabic.recycle();arabic=null;throw new IOException();}
                }
                if(numeric==null){
                    numeric=new com.googlecode.tesseract.android.TessBaseAPI();
                    if(!numeric.init(path,"eng")){numeric.recycle();numeric=null;throw new IOException();}
                }
                android.app.ActivityManager manager=(android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE);
                if(names==null&&Runtime.getRuntime().availableProcessors()>=4&&manager!=null&&!manager.isLowRamDevice()){
                    try{
                        names=new com.googlecode.tesseract.android.TessBaseAPI();
                        if(!names.init(path,"ara"))throw new IOException();
                    }catch(IOException|RuntimeException|OutOfMemoryError e){
                        if(names!=null)names.recycle();
                        names=null;
                    }
                }
            }
        }
        static final int TEXT=0,VISIT=1,MOBILE=2;
        static String checkedId(String value){
            if(value==null)return "";
            StringBuilder id=new StringBuilder(7);
            boolean ended=false;
            for(int i=0;i<value.length();i++){
                char c=value.charAt(i);
                int n=Character.digit(c,10);
                if(n>=0){
                    if(ended||id.length()==7)return "";
                    id.append(n);
                }else if(Character.isLetter(c))return "";
                else if(id.length()>0&&Character.getType(c)!=Character.FORMAT)ended=true;
            }
            return id.length()>=6&&id.charAt(0)=='7'?id.toString():"";
        }
        static String agreeId(String first,String second){
            String id=checkedId(first);
            return !id.isEmpty()&&id.equals(checkedId(second))?id:"";
        }
        static boolean nearNumber(String a,String b){
            if(a.length()>b.length())return nearNumber(b,a);
            if(a.isEmpty()||b.length()-a.length()>1)return false;
            int i=0,j=0,errors=0;
            while(i<a.length()&&j<b.length()){
                if(a.charAt(i)==b.charAt(j)){i++;j++;continue;}
                if(++errors>1)return false;
                if(a.length()==b.length())i++;
                j++;
            }
            return errors+(b.length()-j)<=1;
        }
        static boolean possibleRepeat(String person,String phone,String number,String[] d){
            String mobile=localNumber(phone,true);
            if(d[3].equals(mobile))return true;
            String name=person.replaceAll("[^ء-ي]","");
            boolean sameName=name.length()>=5&&name.equals(d[0].replaceAll("[^ء-ي]",""));
            return (sameName||mobile!=null&&nearNumber(mobile,d[3]))&&nearNumber(number,d[2]);
        }
        static boolean fitsField(String raw,int field){
            if(raw==null||raw.trim().isEmpty())return false;
            if(field==TEXT)return true;
            String n=digits(raw);
            if(field==VISIT)return (n.length()==6||n.length()==7)&&n.startsWith("7");
            String phone=localNumber(n,true);
            return phone!=null&&phone.length()==10;
        }
        String readLine(byte[] gray,int w,int h,int[] line,int field)throws IOException{
            return readLine(gray,w,h,line,field,false);
        }
        String readLine(byte[] gray,int w,int h,int[] line,int field,boolean person)throws IOException{
            boolean number=field!=TEXT;
            int[] b=CardLines.box(line,w,h);
            // Keep the dots and hamza outside the dense baseline of short Arabic rows.
            if(person && line[3]-line[1]<w/30){
                b[1]=Math.max(0,b[1]-w/110);
                b[3]=Math.min(h,b[3]+w/150);
            }
            int width=b[2]-b[0],height=b[3]-b[1];
            int[] hist=new int[256],rgb=new int[width*height];
            for(int y=0;y<height;y++)for(int x=0;x<width;x++)
                hist[gray[(b[1]+y)*w+b[0]+x]&255]++;
            int lo=0,hi=255,sum=0;
            while(lo<255&&(sum+=hist[lo])<=rgb.length/100)lo++;
            sum=0;while(hi>0&&(sum+=hist[hi])<=rgb.length/25)hi--;
            if(hi-lo<14)return "";
            for(int i=0;i<256;i++)hist[i]=0xff000000|Math.max(0,Math.min(255,(i-lo)*255/(hi-lo)))*65793;
            for(int y=0;y<height;y++)for(int x=0;x<width;x++){
                int v=(gray[(b[1]+y)*w+b[0]+x]&255);
                rgb[y*width+x]=hist[v];
            }
            Bitmap small=Bitmap.createBitmap(rgb,width,height,Bitmap.Config.ARGB_8888);
            int scale=height<18?4:height<26?3:height<64?2:1;
            Bitmap large=Bitmap.createScaledBitmap(small,width*scale,height*scale,true);
            try{
                com.googlecode.tesseract.android.TessBaseAPI api=number?numeric:(person&&names!=null?names:arabic);
                synchronized(api){
                api.setImage(large);api.setPageSegMode(number?7:13);
                String raw=api.getUTF8Text();
                if(field==VISIT){
                    String first=checkedId(raw);
                    if(first.isEmpty())return "";
                    // Supply a new image for the second pass, including when OCR caches results.
                    int lw=large.getWidth(),lh=large.getHeight();
                    int[] mask=new int[lw*lh];
                    large.getPixels(mask,0,lw,0,0,lw,lh);
                    int threshold=width<100?135:155;
                    for(int i=0;i<mask.length;i++)mask[i]=(mask[i]&255)>threshold?0xffffffff:0xff000000;
                    Bitmap binary=Bitmap.createBitmap(mask,lw,lh,Bitmap.Config.ARGB_8888);
                    try{
                        api.setPageSegMode(13);api.setImage(binary);
                        return agreeId(first,api.getUTF8Text());
                    }finally{binary.recycle();}
                }
                if(!fitsField(raw,field)){
                    api.setPageSegMode(number?13:7);api.setImage(large);
                    String alternative=api.getUTF8Text();
                    if(fitsField(alternative,field))raw=alternative;
                }
                if(number&&!fitsField(raw,field)){
                    synchronized(arabic){
                    arabic.setImage(large);arabic.setPageSegMode(13);
                    String alt=arabic.getUTF8Text();
                    if(fitsField(alt,field))raw=alt;
                    }
                }
                return raw==null?"":raw.replaceAll("[\\u200e\\u200f\\u202a-\\u202eـ]","").trim();
                }
            }finally{if(large!=small)large.recycle();small.recycle();}
        }
        static int targetRatio(int current,int w,int h,int width,int height,int gap,int[][] lines){
            double limit=1.55;
            for(int[] line:lines){
                int dx=Math.max(Math.abs(2*line[0]-w),Math.abs(2*line[2]-w));
                int dy=Math.max(Math.abs(2*line[1]-h),Math.abs(2*line[3]-h));
                limit=Math.min(limit,current*.88*width/Math.max(1,dx)/100);
                limit=Math.min(limit,current*.88*height/Math.max(1,dy)/100);
            }
            double goal=current*.155*height/Math.max(1,gap);
            return Math.max(100,(int)Math.min(goal,limit*100));
        }
        volatile int ratio=100;
        int missCount;
        long retryZoomAt;
        long settleUntil,lastFocus;
        boolean noZoom;
        void adjust(int token,int target,boolean refocus){
            runOnUiThread(()->{
                if(token!=generation||cam==null||!active)return;
                long now=android.os.SystemClock.elapsedRealtime();
                if(!noZoom&&target>=ratio+12){
                    try{
                        Camera.Parameters p=cam.getParameters();
                        if(p.isZoomSupported()&&p.getZoomRatios()!=null){
                            List<Integer> values=p.getZoomRatios();
                            int best=0;
                            for(int j=1;j<values.size()&&j<=p.getMaxZoom();j++)
                                if(values.get(j)<=target&&values.get(j)>values.get(best))best=j;
                            if(best!=p.getZoom()){
                                p.setZoom(best);cam.setParameters(p);
                                ratio=values.get(best);settleUntil=now+520;refocusAfterZoom();
                                return;
                            }
                        }else noZoom=true;
                    }catch(RuntimeException ignored){noZoom=true;}
                }
                if(refocus&&now-lastFocus>2500){lastFocus=now;focus();settleUntil=now+420;}
            });
        }
        void refocusAfterZoom(){
            lastFocus=android.os.SystemClock.elapsedRealtime();
            focus();
        }
        static String joinText(java.util.concurrent.Future<String> job)throws IOException{
            try{return job.get();}
            catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException(e);}
            catch(java.util.concurrent.ExecutionException e){throw new IOException(e);}
        }
        int cardLines,requestedZoom;
        String[] older;
        long priorTime,olderTime;
        static String[] matchRecent(String[] current,String[] first,long firstTime,String[] second,long secondTime,long now){
            if(current==null)return null;
            if(now-firstTime<=3000&&sameTabletVisit(first,current)&&first[1].equals(current[1]))return first;
            if(now-secondTime<=3000&&sameTabletVisit(second,current)&&second[1].equals(current[1]))return second;
            return null;
        }

        static boolean isCityLabel(String value){
            return value.contains("مدين")||value.contains(":")||value.contains("：");
        }
        String[] card(byte[] gray,int w,int h,int left,int top,int width,int height,int token)throws IOException{
            ArrayList<int[]> lines=CardLines.find(gray,w,h,left,top,width,height);cardLines=lines.size();
            String[] known=null;
            int tries=0;
            // A 6-7 digit visit number is typically narrower than a ten digit phone.
            // Try aligned narrow lines first and keep the wider candidates as a fallback.
            for(int pass=0;pass<2;pass++)for(int i=1;i+2<lines.size();i++){
                int[] name=lines.get(i-1),id=lines.get(i),city=lines.get(i+1),phone=lines.get(i+2);
                int gap=city[1]-id[1],before=id[1]-name[1],after=phone[1]-city[1];
                if(gap<width/50||gap>width/6||before<gap*.6||before>gap*1.55||after<gap*.6||after>gap*1.55)continue;
                // An adjacent badge or volume overlay can extend the name beyond the aligned numeric rows.
                if(name[2]>id[2]+gap/3&&Math.abs(city[2]-id[2])<gap*.4&&Math.abs(phone[2]-id[2])<gap*.4
                    &&name[0]<id[2]-gap)
                    name=new int[]{name[0],name[1],id[2]+gap/10,name[3]};
                if(id[2]-id[0]>gap*3.8||phone[2]-phone[0]<gap*1.6||Math.abs(id[2]-phone[2])>gap||
                    Math.abs(city[2]-id[2])>gap||Math.abs(name[2]-id[2])>gap)continue;
                boolean narrow=(id[2]-id[0])*10<(phone[2]-phone[0])*9;
                if(narrow!=(pass==0))continue;
                if(++tries>4)return known;
                if(token!=generation)return null;
                final int[] personBox=name;
                warmReader();
                // Keep the original sequential Arabic path on low-memory devices.
                String[] fallbackName={""};
                java.util.concurrent.Future<String> cityJob=labels.submit(()->{
                    String value=readLine(gray,w,h,city,TEXT);
                    if(names==null&&isCityLabel(value))fallbackName[0]=readLine(gray,w,h,personBox,TEXT,true);
                    return value;
                });
                java.util.concurrent.Future<String> nameJob=null;
                String label,rawName="";
                String visit,mobile;
                try{
                    if(names!=null)nameJob=labels.submit(()->readLine(gray,w,h,personBox,TEXT,true));
                    visit=readLine(gray,w,h,id,VISIT);
                    if(visit.isEmpty())continue;
                    if(seen.contains(visit)){known=new String[]{"","",visit,"",""};continue;}
                    if(missCount>=1&&prior==null&&android.os.SystemClock.elapsedRealtime()>=retryZoomAt){
                        int target=targetRatio(ratio,w,h,width,height,gap,new int[][]{name,id,city,phone});
                        if(target>=ratio+12)requestedZoom=target;
                    }
                    mobile=localNumber(digits(readLine(gray,w,h,phone,MOBILE)),true);
                }finally{
                    // Drain both workers before enhancing or reusing the frame, even on early exits.
                    try{label=joinText(cityJob);}
                    finally{if(nameJob!=null)rawName=joinText(nameJob);}
                }
                if(mobile==null||mobile.length()!=10)continue;
                if(!isCityLabel(label))continue;
                if(nameJob==null)rawName=fallbackName[0];
                String person=cleanArabic(rawName,false);
                if(!person.contains(" ")||person.matches(".*(?:الزيارة|الجوال|المدينة|رقم|الاسم|تخزين).*"))continue;
                return new String[]{person,cleanArabic(label,true),visit,mobile,""};
            }
            return known;
        }
        void readFrame(int token,byte[] gray,int w,int h){
            if(token!=generation)return;
            if(priorToken!=token){older=prior=null;priorToken=token;missCount=0;justSaved="";}
            try{
                int left=w*35/1000,top=scanInset(h),width=w-2*left,height=h-2*top;
                CardLines.straighten(gray,w,left,top,width,height);
                requestedZoom=0;
                int beforeZoom=ratio;
                String[] d=card(gray,w,h,left,top,width,height,token);
                if(beforeZoom!=ratio){older=prior=null;return;}
                if(d==null&&prior==null&&cardLines>=2&&missCount%2==1){
                    int[] boosted=enhance(gray,w,left,top,width,height);
                    for(int y=0;y<height;y++)for(int x=0;x<width;x++)
                        gray[(top+y)*w+left+x]=(byte)boosted[y*width+x];
                    int countBefore=cardLines;
                    d=card(gray,w,h,left,top,width,height,token);
                    cardLines=Math.max(cardLines,countBefore);
                    if(beforeZoom!=ratio){older=prior=null;return;}
                }
                if(token!=generation)return;
                long tick=android.os.SystemClock.elapsedRealtime();
                String[] old=matchRecent(d,prior,priorTime,older,olderTime,tick);
                older=prior;olderTime=priorTime;prior=d;priorTime=tick;
                if(d==null){
                    missCount++;
                    if(missCount>=3)justSaved="";

                    if(requestedZoom>0&&older==null){
                        adjust(token,requestedZoom,false);
                    }else if(older==null&&(missCount==2||missCount%5==0)){
                        if(ratio>100)retryZoomAt=android.os.SystemClock.elapsedRealtime()+6000;
                        adjust(token,ratio,cardLines>=2);
                    }
                    status(token,SCAN_HINT,null);return;
                }
                missCount=0;
                if(!d[2].equals(justSaved))justSaved="";
                if(seen.contains(d[2])){
                    older=null;
                    status(token,justSaved.isEmpty()?"مكرر":"تم بنجاح",null);
                    return;
                }
                if(old==null){status(token,"ثبّت الزيارة "+d[2]+" للتحقق",null);return;}
                if(!d[4].equals(old[4]))d[4]="";
                saveChecked(token,d,null);
            }catch(Exception|LinkageError|OutOfMemoryError e){
                older=prior=null;status(token,"تعذّرت القراءة · أعد فتح الكاميرا",null);
            }
        }
        void reviewRepeat(int token,String[] d,String existing){
            reviewing=true;
            runOnUiThread(()->{
                if(!active||token!=generation||isFinishing()||isDestroyed()){reviewing=false;return;}
                new android.app.AlertDialog.Builder(this)
                    .setTitle("زيارة محتمل تكرارها")
                    .setMessage("رقم الزيارة المحفوظة  "+(existing.isEmpty()?"غير مسجل":existing)
                        +"\nرقم الزيارة المقروء  "+d[2]+"\nهل هذه زيارة مختلفة؟")
                    .setNegativeButton("تجاهل",(dialog,i)->{
                        if(token!=generation){reviewing=false;return;}
                        reader.execute(()->{seen.add(d[2]);reviewing=false;});
                    })
                    .setPositiveButton("حفظ كزيارة جديدة",(dialog,i)->{
                        if(token!=generation){reviewing=false;return;}
                        reader.execute(()->{
                            try{if(token==generation)saveChecked(token,d,existing);}
                            catch(Exception e){status(token,"تعذّر الحفظ",null);}
                            finally{reviewing=false;}
                        });
                    }).setOnCancelListener(dialog->reviewing=false).show();
            });
        }
        void saveChecked(int token,String[] d,String approved)throws JSONException{
                synchronized(DATA){
                    if(token!=generation)return;
                    SharedPreferences prefs=getSharedPreferences(getIntent().getStringExtra("scope"),0);
                    JSONArray rows=new JSONArray(localRows(prefs));
                    long day=getIntent().getLongExtra("day",0);
                    String conflict=null;
                    for(int j=0;j<rows.length();j++){
                        JSONObject row=rows.getJSONObject(j);
                        if(row.has("deletedId"))continue;
                        String number=digits(row.optString("num"));
                        if(d[2].equals(number)){
                            seen.add(d[2]);status(token,"مكرر",null);return;
                        }
                        long stamp=completed(row);
                        if(stamp<=0)stamp=executionDay(row);
                        long existing=stamp>0?scheduledDay(stamp).toEpochDay():row.optLong("primaryDay",scheduledDay(row.optLong("time")).toEpochDay());
                        if(existing==day&&possibleRepeat(row.optString("person"),row.optString("phone"),number,d)){
                            if(conflict==null||nearNumber(number,d[2]))conflict=number;
                        }
                    }
                    if(conflict!=null&&!conflict.equals(approved)){
                        reviewRepeat(token,d,conflict);
                        return;
                    }
                    rows.put(new JSONObject().put("originalVisitId",java.util.UUID.randomUUID().toString())
                        .put("primaryDay",getIntent().getLongExtra("day",0)).put("person",d[0]).put("city",d[1])
                        .put("phone",d[3]).put("num",d[2]).put("program","2".equals(d[4])?"حساب المواطن":"1".equals(d[4])?"الضمان الاجتماعي":"")
                        .put("time",System.currentTimeMillis()));
                    if(token!=generation)return;
                    SharedPreferences.Editor edit=putRows(prefs.edit(),sealRows(rows.toString()));
                    if(getIntent().getBooleanExtra("linked",false))edit.putBoolean("pending",true);
                    if(!edit.commit()){status(token,"تعذّر الحفظ",null);return;}
                    seen.add(d[2]);
                }
                justSaved=d[2];status(token,"تم بنجاح",d);
        }
        android.media.ToneGenerator tones;
        void playSavedTone(){
            try{
                if(tones==null)tones=new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC,85);
                tones.startTone(android.media.ToneGenerator.TONE_PROP_ACK,350);
            }catch(RuntimeException ignored){}
        }
        void status(int token,String label,String[] d){
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                if(d!=null){
                    summary.setVisibility(View.VISIBLE);
                    summary.setText("✓  "+(++count)+"   ·   "+d[0]+"   ·   "+d[2]+"\n"+d[3]);
                    summary.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                }
                if(active&&token==generation){showScanLabel(label,d!=null);if(d!=null)playSavedTone();}
            });
        }
    }
    LinearLayout draftArea;
    final ArrayList<String[]> drafts=new ArrayList<>();
    final ArrayList<EditText[]> inputs=new ArrayList<>();
    boolean reading;
    TextView note;
    View cameraButton,confirm;
    static void copyLimited(InputStream in,OutputStream out,int limit)throws IOException{
        if(in==null)throw new IOException();
        byte[] buf=new byte[32768];
        int n;
        while((n=in.read(buf))!=-1){
            if(n<=0||n>limit)throw new IOException("File size limit");
            out.write(buf,0,n);
            limit-=n;
        }
    }
    void capture(){
        if(reading)return;
        if(checkSelfPermission(android.Manifest.permission.CAMERA)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.CAMERA},73);return;
        }
        new File(getCacheDir(),"visit.jpg").delete();
        startActivityForResult(new Intent(this,LiveCamera.class).putExtra("scope",visitScope())
            .putExtra("day",headingDate().toEpochDay()).putExtra("linked",!profile.isEmpty()||store().contains("account")||store().contains("doc")),81);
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
        if(code==81){
            show(7);
            if(store().getBoolean("pending",false)){if(profile.isEmpty())queueCopy(false);else autoSync(false);}
            return;
        }
        if(code==97){exportResult(result==RESULT_OK&&data!=null?data.getData():null);return;}
        if(code==94){
            if(!syncing||!profile.equals(pendingAccount))return;
            try{
                if(result!=RESULT_OK||data==null)throw new IOException();
                uploadCurrent(com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(this)
                    .getAuthorizationResultFromIntent(data).getAccessToken());
            }catch(Exception e){finishCloud(session,false,true);}
            return;
        }
        if(code>=92&&code<=93){if(result==RESULT_OK)backupResult(code,data);return;}
        if(code==74||code==75){
            if(result==RESULT_OK&&data!=null)importMedia(data.getData(),code==74);
            return;
        }
        if(code!=72||result!=RESULT_OK||screen!=7||reading)return;
        Uri picked=data==null?null:data.getData();
        if(!contentFile(picked)){message("تعذّر فتح الصورة");return;}
        split=.5f;
        int owner=session;
        remember();reading=true;setBusy(true);
        note.setText(laptop?"جارٍ القراءة…":"جارٍ القراءة…");
        String[] output={"",""};
        new Thread(()->{
            ArrayList<String[]> found=new ArrayList<>();
            try{
                File imageFile=File.createTempFile("visit-",".img",getCacheDir());
                try{
                    try(InputStream in=getContentResolver().openInputStream(picked);FileOutputStream out=new FileOutputStream(imageFile)){
                        copyLimited(in,out,64*1024*1024);
                    }
                    found.addAll(recognize(output,imageFile));
                }finally{imageFile.delete();}
            }catch(Exception|LinkageError|OutOfMemoryError ex){}
            runOnUiThread(()->{
                reading=false;
                if(isDestroyed()||isFinishing()||screen!=7||session!=owner)return;
                setBusy(false);
                if(laptop){
                    blocks=output;
                    upper.setText(blocks[0]);lower.setText(blocks[1]);review.setVisibility(View.VISIBLE);
                    if(found.isEmpty()){
                        note.setText(blocks[0].isEmpty()&&blocks[1].isEmpty()?"لم يتضح النص. قرّب الكاميرا وأعد المحاولة":"");
                        return;
                    }
                }
                if(found.isEmpty()){note.setText("قرّب الكاميرا وأظهر الاسم والمدينة والجوال.");return;}
                drafts.clear();
                drafts.addAll(found);renderDraft();
                note.setText("");
            });
        }).start();
    }
    void setBusy(boolean busy){
        cameraButton.setEnabled(!busy);confirm.setEnabled(!busy);
        for(EditText[] fields:inputs)for(EditText cell:fields)cell.setEnabled(!busy);
    }
    static File prepareModels(android.content.Context context) throws IOException{return prepareModels(context,false);}
    static synchronized File prepareModels(android.content.Context context,boolean live) throws IOException{
        File base=new File(context.getFilesDir(),"ocr4"),dir=new File(base,"tessdata");dir.mkdirs();
        for(String lang:live?new String[]{"ara","eng"}:new String[]{"ara","eng","ara_best"}){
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
    ArrayList<String[]> recognize(String[] output,File imageFile) throws IOException{
        File base=prepareModels(this);
        String path=imageFile.getAbsolutePath();
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inJustDecodeBounds=true;BitmapFactory.decodeFile(path,opts);
        if(opts.outWidth<=0||opts.outHeight<=0||(long)opts.outWidth*opts.outHeight>250000000L)throw new IOException();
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
    static String[] cameraFields(String raw){
        if(raw==null||raw.trim().isEmpty())return null;
        String cleaned=raw.replaceAll("[\u200e\u200f\u202a-\u202eـ]","")
            .replaceAll("(?m)^.*(?:تخزين المعلومات|الأهمية|المملكة العربية السعودية|خارج المملكة|الحي\\s*[:：]).*$","")
            .replaceAll("(?m)^\\s*[0-9٠-٩]{4}[-/][0-9٠-٩]{1,2}[-/][0-9٠-٩]{1,2}\\s*$","")
            .replaceAll("اسم المدينة","المدينة").replaceAll("اسم العميل","الاسم");
        StringBuilder text=new StringBuilder();
        for(char c:cleaned.toCharArray()){
            int n=Character.digit(c,10);text.append(n<0?c:(char)('0'+n));
        }
        String normalized=text.toString();
        java.util.regex.Matcher phones=java.util.regex.Pattern.compile("(?<![0-9])(?:(?:[+]?966|00966)[ .()-]*0?|0)?[ .()-]*5(?:[ .()-]*[0-9]){8}(?![0-9])").matcher(normalized);
        Set<String> numbers=new HashSet<>();
        while(phones.find())numbers.add(digits(phones.group()));
        if(numbers.size()>1)return null;
        String[] result=suggest(normalized);
        if(result==null)return null;
        if(!numbers.isEmpty())result[3]=displayPhone(numbers.iterator().next());
        for(int i=0;i<2;i++){
            if(result[i].matches(".*(?:المدينة|رقم الجوال|رقم الهوية|تخزين|تعذر|الأهمية|معلومات الزيارة).*"))result[i]="";
        }
        if(result[0].equals(result[1]))result[1]="";
        if(result[3].isEmpty()&&result[2].isEmpty()&&
            !(normalized.contains("اسم")&&normalized.contains("مدين")))return null;
        if(result[0].isEmpty()&&result[1].isEmpty()&&result[3].isEmpty())return null;
        return result;
    }
    static String[] readContact(com.googlecode.tesseract.android.TessBaseAPI api,Bitmap original,File base)throws IOException{
        if(!api.init(base.getAbsolutePath()+"/","ara_best+eng"))throw new IOException();
        String[] best=null;int rank=-1;
        for(int pass=0;pass<2;pass++){
            Bitmap page=original;
            if(pass==1){
                int w=original.getWidth(),h=original.getHeight();
                float scale=Math.min(1.35f,1900f/Math.max(w,h));
                page=Bitmap.createBitmap(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)),Bitmap.Config.ARGB_8888);
                Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
                ColorMatrix gray=new ColorMatrix();gray.setSaturation(0);
                gray.postConcat(new ColorMatrix(new float[]{1.45f,0,0,0,-55,0,1.45f,0,0,-55,0,0,1.45f,0,-55,0,0,0,1,0}));
                paint.setColorFilter(new ColorMatrixColorFilter(gray));
                new Canvas(page).drawBitmap(original,null,new Rect(0,0,page.getWidth(),page.getHeight()),paint);
            }
            try{
                api.setImage(page);api.setPageSegMode(pass==0?6:11);
                String raw=api.getUTF8Text();
                String[] result=cameraFields(raw);
                if(result==null)continue;
                int score=api.meanConfidence();
                for(int i:new int[]{0,1,3})if(!result[i].isEmpty())score+=60;
                if(!result[2].isEmpty())score+=12;
                if(score>rank){rank=score;best=result;}
                if(score>=268)break;
            }finally{if(page!=original)page.recycle();}
        }
        return best;
    }
    static String cleanArabic(String s,boolean city){
        if(s.matches(".*(تخزين|المعلومات|الأهمية|الهاتف|\\bالحي\\b|المملكة|المواقع|خارج).*"))return "";
        if(city)s=s.replaceFirst("^.*?(?:المدين[ةه]|[:：])[:： ]*","");
        if(!city && s.contains("المدين"))return "";
        s=s.replaceAll("[^ء-ي ]"," ").replaceAll(" +"," ").trim();
        return s.length()<2 || s.length()>64?"":s;
    }
    ArrayList<String[]> extract(Bitmap original,File base) throws IOException{return extract(original,base,false);}
    ArrayList<String[]> extract(Bitmap original,File base,boolean video) throws IOException{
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
        if(video){
            int dx=offset(p,w,h);
            if(dx!=0)for(int y=0;y<h;y++)System.arraycopy(p,y*w+Math.max(0,dx),p,y*w+Math.max(0,-dx),w-Math.abs(dx));
        }
        ArrayList<int[]> lines=Bands.find(p,w,h);
        if(video&&(lines.size()<4||lines.size()>85))return result;
        com.googlecode.tesseract.android.TessBaseAPI api=new com.googlecode.tesseract.android.TessBaseAPI();
        try{
            String dir=base.getAbsolutePath()+"/";
            if(!api.init(dir,"eng"))throw new IOException();
            String[] nums=new String[lines.size()];
            for(int i=0;i<lines.size();i++)nums[i]=digits(readBand(api,p,w,h,lines.get(i)));
            if(!api.init(dir,"ara_best"))throw new IOException();
            Set<String> seen=new HashSet<>();
            for(int i=1;i+1<lines.size();i++){
                String id=nums[i];
                if(!id.matches(video?"7[0-9]{6}":"7[0-9]{5,6}") || seen.contains(id))continue;
                int y=lines.get(i)[0],gap=lines.get(i+1)[0]-y;
                if(gap<12 || gap>110 || y-lines.get(i-1)[0]>100)continue;
                String cityText=readBand(api,p,w,h,lines.get(i+1));
                String mobile="";
                if(i+2<lines.size() && lines.get(i+2)[0]-y<gap*3 && nums[i+2].matches("05[0-9]{8}"))mobile=nums[i+2];
                if(mobile.isEmpty() && !cityText.contains("مدين"))continue;
                String name=cleanArabic(readBand(api,p,w,h,lines.get(i-1)),false).replaceFirst("^(?:الاسم|اسم المستفيد) +","");
                if(!video&&lines.size()<=7&&(mobile.isEmpty()||name.isEmpty()||!cityText.contains("مدين")))continue;
                result.add(new String[]{name,cleanArabic(cityText,true),id,mobile});
                seen.add(id);
            }
            if(!video&&result.isEmpty()){
                String[] single=readContact(api,original,base);
                if(single!=null)result.add(single);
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
            review.addView(text(n==0?"أعلى":"أسفل",15,GREEN));
            EditText area=new EditText(this);
            area.setGravity(Gravity.TOP|Gravity.RIGHT);area.setTextColor(INK);area.setTextSize(16);
            area.setPadding(dp(12),dp(10),dp(12),dp(10));area.setBackground(fieldBox(false));
            area.setMinLines(2);area.setMaxLines(8);area.setText(blocks[n]);
            area.setHint("—");
            review.addView(area,-1,-2);
            if(n==0)upper=area;else lower=area;
        }
        LinearLayout buttons=line();
        buttons.addView(action("نسخ",PALE,GREEN,v->{
            android.content.ClipboardManager clip=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            clip.setPrimaryClip(privateClip("نص الشاشة",upper.getText()+"\n"+lower.getText()));
        }),new LinearLayout.LayoutParams(0,dp(54),1));
        buttons.addView(action("تعبئة",GREEN,WHITE,v->{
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
            if(!api.init(base.getAbsolutePath()+"/","ara_best+eng"))throw new IOException();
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
    void importMedia(Uri uri,boolean video){
        if(!contentFile(uri)||reading||screen!=7)return;
        final int owner=session;
        reading=true;setBusy(true);note.setText("جارٍ الاستيراد…");
        new Thread(()->{
            ArrayList<String[]> loaded=new ArrayList<>();
            try{
                if(video)loaded.addAll(videoRows(uri));
                else try(InputStream input=getContentResolver().openInputStream(uri);ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                    copyLimited(input,bytes,2*1024*1024);
                    BufferedReader reader=new BufferedReader(new StringReader(bytes.toString("UTF-8")));
                    String s;
                    while(loaded.size()<300&&(s=reader.readLine())!=null){
                        if(s.length()>=300)continue;
                        String[] v=s.split(",",-1);
                        if(v.length==4 && v[2].matches("7[0-9]{5,6}"))loaded.add(v);
                    }
                }
            }catch(Exception|LinkageError|OutOfMemoryError ignored){}
            runOnUiThread(()->{
                reading=false;
                if(isDestroyed()||isFinishing()||screen!=7||session!=owner)return;
                setBusy(false);
                if(loaded.isEmpty()){note.setText("لم تتضح أرقام الزيارات");return;}
                remember();
                Set<String> ids=new HashSet<>();
                for(String[] v:drafts)ids.add(v[2]);
                for(String[] v:loaded)if(ids.add(v[2]))drafts.add(v);
                renderDraft();note.setText("للمراجعة  •  "+drafts.size());
            });
        }).start();
    }
    static int offset(byte[] p,int w,int h){
        int[] votes=new int[w];
        for(int y=4;y<h-4;y++){
            int end=0,last=0,start=0,count=0;
            for(int x=w/2;x<w-w/90;x++){
                int k=y*w+x,d=w/90;
                if((p[k-d]&255)-(p[k]&255)<18||(p[k+d]&255)-(p[k]&255)<18)continue;
                if(x-last>w/48){start=x;count=0;}
                last=x;count++;
                if(count>=10&&x-start>w/19&&x-start<w/4)end=x;
            }
            if(end>w*65/100)for(int x=Math.max(0,end-14);x<Math.min(w,end+15);x++)votes[x]++;
        }
        int best=w*88/100;
        for(int i=w*65/100;i<w;i++)if(votes[i]>votes[best])best=i;
        return votes[best]<20?0:best-w*88/100;
    }
    ArrayList<String[]> videoRows(Uri uri)throws Exception{
        android.media.MediaMetadataRetriever media=new android.media.MediaMetadataRetriever();
        LinkedHashMap<String,String[]> unique=new LinkedHashMap<>();
        Map<String,Integer> votes=new HashMap<>();
        File base=prepareModels(this);
        try{
            media.setDataSource(this,uri);
            long ms=Long.parseLong(media.extractMetadata(9));
            if(ms<=0||ms>Long.MAX_VALUE/48000L)throw new IOException();
            int count=(int)Math.min(48,Math.max(2,ms/375+2));
            for(int i=0;i<count&&!isDestroyed()&&!isFinishing();i++){
                final int n=i+1;runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()&&screen==7&&reading&&note!=null)note.setText("قراءة الفيديو  "+n+" / "+count);});
                Bitmap frame=media.getFrameAtTime(Math.max(0,ms-80)*1000L*i/(count-1),android.media.MediaMetadataRetriever.OPTION_CLOSEST);
                if(frame==null)continue;
                try{
                    String angle=media.extractMetadata(24);
                    if(frame.getWidth()>frame.getHeight()&&("90".equals(angle)||"270".equals(angle))&&Integer.parseInt(media.extractMetadata(18))>Integer.parseInt(media.extractMetadata(19))){
                        Matrix rotate=new Matrix();rotate.postRotate(Integer.parseInt(angle));
                        Bitmap turned=Bitmap.createBitmap(frame,0,0,frame.getWidth(),frame.getHeight(),rotate,true);
                        frame.recycle();frame=turned;
                    }
                    for(String[] v:extract(frame,base,true)){
                        if(!v[2].matches("7[0-9]{6}"))continue;
                        votes.put(v[2],votes.getOrDefault(v[2],0)+1);
                        String[] prev=unique.get(v[2]);
                        if(prev==null)unique.put(v[2],v);
                        else for(int f=0;f<4;f++)if(prev[f].isEmpty())prev[f]=v[f];
                    }
                }catch(RuntimeException ignored){}finally{frame.recycle();}
            }
        }finally{media.release();}
        ArrayList<String[]> selected=new ArrayList<>();
        for(String[] row:unique.values()){
            boolean conflict=false;
            for(String[] other:unique.values()){
                if(other==row||votes.get(other[2])<=votes.get(row[2]))continue;
                int difference=0;
                for(int k=0;k<7;k++)if(row[2].charAt(k)!=other[2].charAt(k))difference++;
                if(difference==1 && !row[3].isEmpty() && row[3].equals(other[3]) && votes.get(row[2])==1){
                    conflict=true;break;
                }
            }
            if(!conflict)selected.add(row);
        }
        return selected;
    }
    void pickSource(boolean lens){
        if(reading)return;
        new android.app.AlertDialog.Builder(this).setItems(lens?new String[]{"قائمة زيارات","شاشة لابتوب"}:new String[]{"صورة قائمة","صورة لابتوب","فيديو","ملف CSV"},(dialog,index)->{
            if(index>=2){
                try{startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType(index==2?"video/*":"*/*"),index==2?74:75);}
                catch(RuntimeException e){note.setText("تعذّر فتح الملفات");}
                return;
            }
            laptop=index==1;
            if(lens)capture();
            else try{startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"),72);}
            catch(RuntimeException e){note.setText("تعذّر فتح الصور");}
        }).show();
    }
    View glyph(int kind,String description,int color,View.OnClickListener click){
        View icon=new View(this){
            protected void onDraw(Canvas c){
                c.translate(getWidth()/2f,getHeight()/2f);
                float scale=dp(kind==0?33:kind>=5?23:28)/32f;c.scale(scale,scale);
                Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.2f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
                Path path=new Path();
                if(kind==5||kind==7||kind==8||kind==9){
                    Paint sheen=new Paint(3);sheen.setShader(new LinearGradient(0,-24,0,3,0x70ffffff,0x0dffffff,Shader.TileMode.CLAMP));
                    c.drawOval(new RectF(-38,-40,26,-3),sheen);
                }
                if(kind==15){
                    path.moveTo(-12,-4);path.lineTo(0,-10);path.lineTo(12,-4);path.lineTo(0,2);path.close();
                    for(int y:new int[]{1,6}){path.moveTo(-12,y);path.lineTo(0,y+6);path.lineTo(12,y);}
                }else if(kind==16){
                    c.drawRoundRect(new RectF(-11,-9,11,11),3,3,p);
                    c.drawLine(-11,-3,11,-3,p);for(int x:new int[]{-5,5})c.drawLine(x,-12,x,-7,p);
                }else if(kind==17){
                    path.moveTo(-9,-12);path.lineTo(-5,-12);path.lineTo(-2,-5);path.lineTo(-5,-2);
                    path.quadTo(-3,3,2,5);path.lineTo(5,2);path.lineTo(12,5);path.lineTo(12,9);
                    path.quadTo(11,15,2,11);path.quadTo(-8,7,-12,-6);path.quadTo(-13,-11,-9,-12);
                }else if(kind==18){
                    path.moveTo(-4,-7);path.lineTo(3,0);path.lineTo(-4,7);
                }else if(kind==5){
                    c.drawCircle(0,-7,5,p);c.drawArc(new RectF(-11,2,11,20),180,180,false,p);
                }else if(kind==6){
                    path.moveTo(0,13);path.cubicTo(-30,-17,30,-17,0,13);c.drawCircle(0,-4,3,p);
                }else if(kind==7){
                    for(int i:new int[]{-5,5}){c.drawLine(-12,i,12,i,p);c.drawLine(i+2,-12,i-2,12,p);}
                }else if(kind==8){
                    c.drawRoundRect(new RectF(-8,-13,8,13),4,4,p);c.drawLine(-2,9,2,9,p);
                }else if(kind==9){
                    for(int i:new int[]{-11,2})for(int j:new int[]{-11,2})c.drawRoundRect(new RectF(i,j,i+9,j+9),2,2,p);
                }else if(kind==10){
                    c.drawArc(new RectF(-11,-11,11,11),-50,288,false,p);path.moveTo(8,-13);path.lineTo(8,-7);path.lineTo(2,-7);
                }else if(kind==12){
                    path.moveTo(0,-12);path.lineTo(-9,-12);path.quadTo(-12,-12,-12,-9);
                    path.lineTo(-12,9);path.quadTo(-12,12,-9,12);path.lineTo(0,12);
                    path.moveTo(-3,0);path.lineTo(13,0);path.moveTo(7,-6);path.lineTo(13,0);path.lineTo(7,6);
                }else if(kind==11){
                    c.drawLine(-9,0,9,0,p);
                }else if(kind==0){
                    path.moveTo(-12,-7);path.lineTo(-7,-7);path.lineTo(-4,-11);path.lineTo(4,-11);path.lineTo(7,-7);path.lineTo(12,-7);
                    path.quadTo(15,-7,15,-4);path.lineTo(15,8);path.quadTo(15,11,12,11);path.lineTo(-12,11);path.quadTo(-15,11,-15,8);path.lineTo(-15,-4);path.quadTo(-15,-7,-12,-7);
                    c.drawCircle(0,1,5,p);
                }else if(kind==1){
                    c.drawRoundRect(new RectF(-12,-12,12,12),4,4,p);c.drawCircle(-5,-5,2,p);
                    path.moveTo(-11,8);path.lineTo(-5,2);path.lineTo(-1,6);path.lineTo(6,-2);path.lineTo(12,4);
                }else if(kind==2){
                    c.drawLine(-11,0,11,0,p);c.drawLine(0,-11,0,11,p);
                }else if(kind==3){
                    path.moveTo(-5,-9);path.lineTo(4,0);path.lineTo(-5,9);
                }else{
                    c.drawLine(-10,-10,-10,10,p);c.drawLine(-4,-10,-4,10,p);
                    c.drawLine(3,-9,10,10,p);
                }
                c.drawPath(path,p);
            }
        };
        icon.setOnClickListener(click);icon.setContentDescription(description);icon.setFocusable(true);
        return icon;
    }
    void dock(FrameLayout root){
        View plus=new View(this){
            final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onDraw(Canvas canvas){
                super.onDraw(canvas);
                float x=getWidth()/2f,y=getHeight()/2f,arm=dp(16);
                ink.setColor(WHITE);ink.setStrokeWidth(dp(5));ink.setStrokeCap(Paint.Cap.ROUND);
                canvas.drawLine(x-arm,y,x+arm,y,ink);
                canvas.drawLine(x,y-arm,x,y+arm,ink);
            }
        };
        plus.setContentDescription("إضافة زيارة");plus.setFocusable(true);
        plus.setOnClickListener(v->{if(!reading)show(2);});
        GradientDrawable coral=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xffffa041,0xfffa6139,0xffdf3056});
        coral.setShape(GradientDrawable.OVAL);
        coral.setStroke(dp(2),0xf5ffffff);
        plus.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x55ffffff),coral,null));
        plus.setElevation(dp(6));
        if(android.os.Build.VERSION.SDK_INT>=28){
            plus.setOutlineSpotShadowColor(0xffba3340);
            plus.setOutlineAmbientShadowColor(0xffab4244);
        }
        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(dp(66),dp(66),Gravity.BOTTOM|Gravity.LEFT);
        pos.setMargins(dp(18),0,0,dp(16));root.addView(plus,pos);
        View library=new View(this){
            final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
            final Path mark=new Path();
            {
                pen.setStyle(Paint.Style.STROKE);pen.setColor(WHITE);pen.setStrokeWidth(2.2f);
                pen.setStrokeJoin(Paint.Join.ROUND);pen.setStrokeCap(Paint.Cap.ROUND);
                mark.moveTo(20,14);mark.quadTo(15,11,9,12);mark.lineTo(9,27);
                mark.quadTo(15,26,20,29);mark.quadTo(25,26,31,27);mark.lineTo(31,12);
                mark.quadTo(25,11,20,14);mark.lineTo(20,29);
            }
            @Override protected void onDraw(Canvas c){
                super.onDraw(c);
                c.save();c.scale(getWidth()/40f,getHeight()/40f);
                c.drawPath(mark,pen);c.restore();
            }
        };
        library.setContentDescription("مكتبتي");library.setTooltipText("مكتبتي");
        library.setFocusable(true);
        library.setOnClickListener(v->{if(!reading&&!leaving)show(3);});
        library.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x44ffffff),panel(0xff4036aa,20),null));
        library.setElevation(dp(1));
        FrameLayout.LayoutParams corner=new FrameLayout.LayoutParams(dp(62),dp(62),Gravity.BOTTOM|Gravity.RIGHT);
        corner.setMargins(0,0,dp(18),dp(16));root.addView(library,corner);
    }
    TextView weekdayView,dateView;
    final String[] weekNames={"الاثنين","الثلاثاء","الأربعاء","الخميس","الجمعة","السبت","الأحد"};
    static final java.time.ZoneId RIYADH=java.time.ZoneId.of("Asia/Riyadh");
    static long businessDay(java.time.ZonedDateTime now){
        java.time.ZonedDateTime local=now.withZoneSameInstant(RIYADH);
        return local.toLocalDate().toEpochDay()+(local.toLocalTime().isBefore(java.time.LocalTime.of(23,59,59))?0:1);
    }
    static boolean inPrimary(JSONObject row){
        return row!=null&&!row.has("deletedId")&&!removedFrom(row,3)&&row.optLong("scheduled")==0&&completed(row)==0;
    }
    static long resolveDay(JSONArray entries,long today,long checked,long pinned){
        long earliest=Long.MAX_VALUE;
        boolean active=false;
        for(int i=0;i<entries.length();i++){
            JSONObject r=entries.optJSONObject(i);
            if(!inPrimary(r))continue;
            active=true;
            if(r.has("primaryDay"))return r.optLong("primaryDay",today);
            if(r.optLong("time")>0)earliest=Math.min(earliest,r.optLong("time"));
        }
        if(active){
            if(pinned!=Long.MIN_VALUE)return pinned;
            if(earliest!=Long.MAX_VALUE)return businessDay(java.time.Instant.ofEpochMilli(earliest).atZone(RIYADH));
        }
        return today;
    }
    static long selectedDay(JSONArray entries,long today,long automatic,long manualOn,long manualDate){
        if(manualOn!=today)return automatic;
        for(int i=0;i<entries.length();i++)if(inPrimary(entries.optJSONObject(i)))return automatic;
        return manualDate;
    }
    long primaryDay(SharedPreferences prefs,long today)throws JSONException{
        JSONArray entries=new JSONArray(localRows(prefs));
        long automatic=resolveDay(entries,today,
            prefs.getLong("checkedDay",prefs.getLong("headingSelectedOn",Long.MIN_VALUE)),
            prefs.getLong("headingDay",Long.MIN_VALUE));
        return selectedDay(entries,today,automatic,prefs.getLong("emptyManualOn",Long.MIN_VALUE),prefs.getLong("emptyManualDate",today));
    }
    static String displayDay(java.time.LocalDate day){
        return day.format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-uuuu",Locale.US)
            .withDecimalStyle(java.time.format.DecimalStyle.STANDARD.withZeroDigit('٠'))).replace("-", "\u200e-\u200e");
    }
    java.time.LocalDate renderedDay;
    java.time.LocalDate chosenDay;
    SharedPreferences visitSession(){return getSharedPreferences("visit_screen_session",MODE_PRIVATE);}
    void forgetVisitDate(){
        SharedPreferences session=visitSession();
        if(session.getInt("task",-1)==getTaskId())session.edit().clear().apply();
    }
    void rememberVisitDate(){
        if(chosenDay==null){forgetVisitDate();return;}
        visitSession().edit().putInt("task",getTaskId()).putString("owner",profile)
            .putLong("day",chosenDay.toEpochDay()).apply();
    }
    void restoreVisitDate(Bundle saved){
        SharedPreferences session=visitSession();
        if(session.getInt("task",-1)==getTaskId()&&profile.equals(session.getString("owner",null))&&session.contains("day")){
            chosenDay=java.time.LocalDate.ofEpochDay(session.getLong("day",0));
        }else if(saved!=null&&saved.containsKey("visitDate")){
            chosenDay=java.time.LocalDate.ofEpochDay(saved.getLong("visitDate"));
            rememberVisitDate();
        }
    }
    @Override protected void onDestroy(){
        loginAttempt++;
        if(accountRequest!=null)accountRequest.cancel();
        if(isFinishing()&&!isChangingConfigurations())forgetVisitDate();
        super.onDestroy();
    }
    boolean manualDay(){
        return chosenDay!=null;
    }
    java.time.LocalDate headingDate(){
        return manualDay()?chosenDay:java.time.LocalDate.now(RIYADH);
    }
    void refreshDay(){
        if(screen!=7||weekdayView==null)return;
        java.time.LocalDate day=headingDate();
        weekdayView.setText(weekNames[day.getDayOfWeek().getValue()-1]+"  ▾");
        dateView.setTextDirection(View.TEXT_DIRECTION_RTL);
        dateView.setText(day.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM uuuu",new Locale("ar")))+"  ▾");
        weekdayView.setContentDescription("تغيير اليوم "+weekdayView.getText());
        dateView.setContentDescription("تغيير التاريخ "+dateView.getText());
    }
    void saveDay(java.time.LocalDate value){
        if(reading){message("انتظر انتهاء القراءة");return;}
        chosenDay=value;
        rememberVisitDate();
        groupPage=0;
        show(7);
    }
    void pickWeekday(){
        java.time.LocalDate today=java.time.LocalDate.now(RIYADH);
        java.time.LocalDate selected=chosenDay==null?today:chosenDay;
        LinearLayout card=column();
        android.app.Dialog dialog=modal(card,224);
        card.setPadding(dp(10),dp(8),dp(10),dp(10));
        card.addView(text("اختر اليوم",18,INK),-1,dp(36));
        for(int n=0;n<7;n++){
            java.time.LocalDate value=today.plusDays(n);
            String name=weekNames[value.getDayOfWeek().getValue()-1];
            boolean active=value.equals(selected);
            int ink=active?PLUM:INK;
            LinearLayout option=line();
            option.setPadding(dp(9),0,dp(9),0);
            if(active)option.setBackground(panel(0xffedeaff,13));
            option.setContentDescription((n==0?"اليوم، ":"")+name+" "+value);
            option.setSelected(active);
            TextView weekday=gridText(name,16,ink,false);
            TextView date=gridText(displayDay(value),16,ink,false);
            date.setTextDirection(View.TEXT_DIRECTION_LTR);
            option.addView(weekday,new LinearLayout.LayoutParams(0,-1,4));
            option.addView(gridText("·",17,n==0?PLUM:SLATE,false),dp(14),-1);
            option.addView(date,new LinearLayout.LayoutParams(0,-1,5));
            option.setOnClickListener(v->{dialog.dismiss();saveDay(value);});
            card.addView(option,-1,dp(44));
        }
        card.addView(new View(this),-1,dp(4));
        card.addView(modalKey("إلغاء",0xffeff1f8,INK,v->dialog.dismiss()),-1,dp(44));
        dialog.show();
    }
    void pickDate(){calendarSheet(headingDate(),false,this::saveDay);}

    void dayHeading(int count){
        LinearLayout hero=line();
        weekdayView=text("",17,INK);dateView=text("",17,INK);
        for(TextView t:new TextView[]{weekdayView,dateView}){
            t.setMaxLines(1);
            t.setAutoSizeTextTypeUniformWithConfiguration(8,17,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(5),0,dp(5),0);
            GradientDrawable bg=panel(0xfff4fcff,25);bg.setStroke(dp(1),WHITE);t.setBackground(bg);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,t==dateView?1.85f:1f);
            if(t==dateView)lp.setMarginStart(dp(6));
            hero.addView(t,lp);
        }
        weekdayView.setOnClickListener(v->pickWeekday());
        dateView.setOnClickListener(v->pickDate());
        LinearLayout pad=line();
        pad.setPadding(dp(5),0,dp(5),0);
        pad.addView(hero,new LinearLayout.LayoutParams(0,-1,1));
        TextView total=text(String.valueOf(count),20,WHITE);
        total.setContentDescription("عدد الزيارات "+count);
        total.setGravity(Gravity.CENTER);
        total.setMaxLines(1);
        total.setAutoSizeTextTypeUniformWithConfiguration(8,20,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
        GradientDrawable badge=new GradientDrawable();
        badge.setShape(GradientDrawable.OVAL);
        badge.setColor(0xff4036aa);
        total.setBackground(badge);
        total.setPadding(dp(4),0,dp(4),0);
        LinearLayout.LayoutParams circle=new LinearLayout.LayoutParams(dp(50),dp(50));
        circle.setMarginStart(dp(9));
        pad.addView(total,circle);
        weekdayView.setOnLongClickListener(v->{pickWeekday();return true;});
        dateView.setOnLongClickListener(v->{pickDate();return true;});
        add(pad,50,6);refreshDay();
    }
    final Runnable dayTick=new Runnable(){
        public void run(){
            if(screen==7&&(rollover()||!headingDate().equals(renderedDay)))show(7);
            refreshDay();
            if(screen==7)refreshLocks();
            java.time.ZonedDateTime now=java.time.ZonedDateTime.now(RIYADH);
            refreshLibrary();
            java.time.ZonedDateTime boundary=now.toLocalDate().atTime(23,58).atZone(RIYADH);
            if(!now.isBefore(boundary))boundary=now.toLocalDate().atTime(23,59).atZone(RIYADH);
            if(!now.isBefore(boundary)&&now.getDayOfMonth()==now.toLocalDate().lengthOfMonth())
                boundary=now.toLocalDate().atTime(23,59,58).atZone(RIYADH);
            if(!now.isBefore(boundary))boundary=now.toLocalDate().atTime(23,59,59).atZone(RIYADH);
            if(!now.isBefore(boundary))boundary=now.toLocalDate().plusDays(1).atStartOfDay(RIYADH);
            long delay=Math.max(0,java.time.Duration.between(reportClock(),boundary).toMillis());
            getWindow().getDecorView().postDelayed(this,delay+1);
        }
    };
    @Override protected void onResume(){
        super.onResume();
        dayTick.run();
    }
    @Override protected void onPause(){clearVisitTap();getWindow().getDecorView().removeCallbacks(dayTick);super.onPause();}
    static java.time.LocalDate scheduledDay(long stamp){
        return java.time.Instant.ofEpochMilli(stamp).atZone(RIYADH).toLocalDate();
    }
    static boolean locked(long stamp,java.time.ZonedDateTime now){
        return stamp>0&&now.isBefore(scheduledDay(stamp).minusDays(1).atTime(23,59).atZone(RIYADH));
    }
    static long noon(java.time.LocalDate target){
        return target.atTime(12,0).atZone(RIYADH).toInstant().toEpochMilli();
    }
    static TreeMap<java.time.LocalDate,JSONArray> groupVisits(JSONArray source,JSONArray primary)throws JSONException{
        TreeMap<java.time.LocalDate,JSONArray> groups=new TreeMap<>();
        for(int i=0;i<source.length();i++){
            JSONObject entry=source.getJSONObject(i);
            if(entry.has("deletedId")||removedFrom(entry,3)||completed(entry)>0)continue;
            long stamp=entry.optLong("scheduled");
            if(stamp<=0)primary.put(entry);
            else groups.computeIfAbsent(scheduledDay(stamp),k->new JSONArray()).put(entry);
        }
        return groups;
    }
    static JSONArray forDay(JSONArray entries,long day,long fallback)throws JSONException{
        JSONArray result=new JSONArray();
        for(int i=0;i<entries.length();i++){
            JSONObject row=entries.getJSONObject(i);
            if(row.has("deletedId")||removedFrom(row,3)||completed(row)>0)continue;
            long stamp=row.optLong("scheduled");
            long assigned=stamp>0?scheduledDay(stamp).toEpochDay():row.optLong("primaryDay",fallback);
            if(assigned==day)result.put(row);
        }
        return result;
    }
    static final int MAX_DAYS=3;
    int groupPage;
    final ArrayList<View> guarded=new ArrayList<>();
    static long checkStamp(JSONObject row,java.time.LocalDate fallback){
        long stamp=executionDay(row);
        if(stamp>0)return stamp;
        return noon(java.time.LocalDate.ofEpochDay(row.optLong("primaryDay",fallback.toEpochDay())));
    }
    static boolean checkLocked(long stamp,java.time.ZonedDateTime now){
        return now.isBefore(scheduledDay(stamp).atStartOfDay(RIYADH));
    }
    void refreshLocks(){
        java.time.ZonedDateTime now=java.time.ZonedDateTime.now(RIYADH);
        for(View view:guarded){
            boolean disabled=view instanceof Button?checkLocked((Long)view.getTag(),now):locked((Long)view.getTag(),now);
            view.setEnabled(!disabled);
            if(view instanceof Button)view.setAlpha(disabled?.38f:1f);
        }
    }
    void guard(View view,long stamp){
        view.setTag(stamp);guarded.add(view);
    }
    android.app.Dialog visitSheet(LinearLayout card,String title,String detail,int tint){
        android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView scroll=new ScrollView(this);scroll.addView(card);
        card.setBackground(panel(0xfff8faff,21));card.setPadding(dp(12),dp(12),dp(12),dp(12));
        View bar=new View(this);bar.setBackground(panel(tint,3));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(46),dp(5));p.gravity=Gravity.CENTER_HORIZONTAL;card.addView(bar,p);
        TextView titleView=text(title,17,tint);titleView.setPadding(0,dp(8),0,dp(5));card.addView(titleView,-1,-2);
        if(!detail.isEmpty()){
            TextView who=text(detail,13,SLATE);who.setPadding(0,0,0,dp(7));card.addView(who,-1,-2);
        }
        dialog.setContentView(scroll);Window w=dialog.getWindow();w.setGravity(Gravity.CENTER);
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));w.setDimAmount(.35f);
        dialog.setCanceledOnTouchOutside(true);dialog.show();
        w.setLayout(Math.min(dp(334),getResources().getDisplayMetrics().widthPixels-dp(32)),-2);
        return dialog;
    }
    void schedulePicker(java.util.function.LongConsumer save){
        calendarSheet(java.time.LocalDate.now(RIYADH),true,day->save.accept(noon(day)));

    }
    void scheduledBanner(java.time.LocalDate day){
        LinearLayout bar=line();
        bar.addView(text("زيارات يوم  ",14,SLATE),-2,-2);
        TextView name=text(weekNames[day.getDayOfWeek().getValue()-1],17,INK);name.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        TextView date=text(displayDay(day),15,INK);date.setTextDirection(View.TEXT_DIRECTION_LTR);
        date.setPadding(dp(10),0,dp(10),0);date.setTextColor(SLATE);
        bar.addView(name,new LinearLayout.LayoutParams(0,-1,1));bar.addView(date,-2,dp(48));
        View.OnLongClickListener edit=v->{
            if(reading||locked(noon(day),java.time.ZonedDateTime.now(RIYADH)))return true;
            schedulePicker(target->askVisit("نقل زيارات اليوم؟","إلى "+displayDay(scheduledDay(target)),"نقل","رجوع",PLUM,()->moveGroup(day,target)));

            return true;
        };
        for(TextView v:new TextView[]{name,date}){v.setOnLongClickListener(edit);guard(v,noon(day));}
        FrameLayout handle=new FrameLayout(this);
        View grip=new View(this);grip.setBackground(panel(0xffabb5cc,3));
        handle.addView(grip,new FrameLayout.LayoutParams(dp(38),dp(4),Gravity.CENTER));
        add(handle,24,0);
        add(bar,56,0);
    }
    void moveGroup(java.time.LocalDate day,long target){
        if(screen!=7||reading||locked(noon(day),java.time.ZonedDateTime.now(RIYADH))||target<=0)return;
        synchronized(DATA){
            try{
                JSONArray all=rows();
                for(int j=0;j<all.length();j++){
                    JSONObject r=all.getJSONObject(j);
                    if(!removedFrom(r,3)&&r.optLong("scheduled")>0&&completed(r)==0&&day.equals(scheduledDay(r.optLong("scheduled"))))
                        r.put("scheduled",target).put("modified",Math.max(System.currentTimeMillis(),r.optLong("modified")+1));
                }
                if(persist(all))show(7);else message("تعذّر الحفظ");
            }catch(JSONException e){message("تعذّر الحفظ");}
        }
    }
    boolean hasScheduledSection;
    void placeScheduledSection(){
        LinearLayout page=body;
        ScrollView scroll=(ScrollView)page.getParent();
        LinearLayout primary=column();
        while(page.getChildCount()>0){
            View child=page.getChildAt(0);
            page.removeViewAt(0);
            primary.addView(child);
        }
        page.setPadding(dp(visitInset()),0,dp(visitInset()),dp(12));
        page.addView(primary,-1,-2);
        FrameLayout space=new FrameLayout(this);
        space.setMinimumHeight(dp(24));
        primary.addView(space,new LinearLayout.LayoutParams(-1,-2,1));
        int reserved=dp(24+56+6);
        scroll.addOnLayoutChangeListener((view,l,t,r,b,ol,ot,or,ob)->{
            int min=Math.max(0,b-t-reserved);
            if(primary.getMinimumHeight()!=min)primary.setMinimumHeight(min);
        });
    }
    void scanTable(){
        highlighted=null;hasScheduledSection=false;
        note=text("",14,GREEN);note.setPadding(0,0,0,0);note.setIncludeFontPadding(false);add(note,-1,0);
        reviewPanel();
        draftArea=new LinearLayout(this);draftArea.setOrientation(LinearLayout.VERTICAL);add(draftArea,-1,0);
        confirm=action("حفظ",GREEN,WHITE,v->saveScan());add(confirm,54,12);
        renderDraft();
        try{
            JSONArray primary=new JSONArray();
            JSONArray visibleRows=rows();
            displayedVisits=visibleRows.toString();
            renderedDay=headingDate();
            long fallback=primaryDay(store(),businessDay(java.time.ZonedDateTime.now(RIYADH)));
            primary=forDay(visibleRows,renderedDay.toEpochDay(),fallback);
            TreeMap<java.time.LocalDate,JSONArray> groups=new TreeMap<>();
            if(!manualDay()){
                groups=groupVisits(visibleRows,new JSONArray());
                groups.remove(renderedDay);
            }
            roomyVisits=visitHeight()>=760&&primary.length()<=3;
            dayHeading(primary.length());
            VisitScroll visitLines=visitsGrid=new VisitScroll();
            drawGrid(primary,visitLines);
            groupPage=Math.min(groupPage,Math.max(0,(groups.size()-1)/MAX_DAYS));
            hasScheduledSection=!groups.isEmpty();
            if(hasScheduledSection)placeScheduledSection();
            int index=0;
            for(Map.Entry<java.time.LocalDate,JSONArray> group:groups.entrySet()){
                if(index++/MAX_DAYS!=groupPage)continue;
                scheduledBanner(group.getKey());
                drawGrid(group.getValue(),visitLines);
            }
            if(groups.size()>MAX_DAYS){
                int pages=(groups.size()+MAX_DAYS-1)/MAX_DAYS;
                add(action("مواعيد أخرى  "+(groupPage+1)+" / "+pages,WHITE,GREEN,v->{
                    if(!reading){groupPage=(groupPage+1)%pages;show(7);}
                }),48,12);
            }
            refreshLocks();
        }catch(JSONException e){note.setText("تعذّر عرض السجل");}
    }
    LinearLayout highlighted;
    View visitIcon(int kind){
        View icon=glyph(kind,"",0xff6744dc,null);icon.setClickable(false);icon.setFocusable(false);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return icon;
    }
    static String visibleValue(String raw){
        String value=raw.trim();
        return value.equals("—")||value.equals("-")||value.equals("null")?"":value;
    }
    class VisitNumber extends TextView{
        final float preferred;
        VisitNumber(String value,int size){
            super(MainActivity.this);
            setText(value);setGravity(Gravity.CENTER);setTextColor(INK);
            setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            setTextDirection(View.TEXT_DIRECTION_LTR);setMaxLines(1);setHorizontallyScrolling(false);
            preferred=size*getResources().getDisplayMetrics().scaledDensity;
            setIncludeFontPadding(false);
        }
        protected void onMeasure(int widthSpec,int heightSpec){
            float width=MeasureSpec.getSize(widthSpec)-getCompoundPaddingLeft()-getCompoundPaddingRight()-dp(6);
            if(width>0){
                Paint metrics=new Paint(getPaint());metrics.setTextSize(preferred);
                float measured=metrics.measureText(getText().toString());
                float size=preferred*Math.min(1f,width/Math.max(measured,1f));
                if(Math.abs(getTextSize()-size)>.01f)setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,size);
            }
            super.onMeasure(widthSpec,heightSpec);
        }
    }
    GradientDrawable visitSurface(boolean active){
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            active?new int[]{0xfff9f8ff,0xffe0dbff}:new int[]{0xffffffff,0xeaf8fbff});
        bg.setCornerRadius(dp(18));bg.setStroke(dp(1),active?GREEN:WHITE);return bg;
    }
    void tintVisit(LinearLayout row,boolean active){
        for(LinearLayout part:new LinearLayout[]{row,(LinearLayout)row.getTag()}){
            part.setSelected(active);
            for(int i=0;i<part.getChildCount();i++){
                View field=part.getChildAt(i);
                if(field instanceof Button)continue;
                GradientDrawable tile=panel(active?0xffe4dfff:0xf2f4f8ff,12);
                tile.setStroke(dp(1),active?GREEN:WHITE);field.setBackground(tile);
            }
        }
    }
    View pendingVisitCell;
    Runnable pendingVisitAction;
    void clearVisitTap(){
        if(pendingVisitCell!=null)pendingVisitCell.removeCallbacks(pendingVisitAction);
        pendingVisitCell=null;pendingVisitAction=null;
    }
    void visitTouch(View cell,HorizontalScrollView pane,LinearLayout row,boolean phone){
        cell.setOnTouchListener(new View.OnTouchListener(){
            float x,y;
            int start;
            boolean drag,moved,held,second;
            long firstUp;
            final int radius=ViewConfiguration.get(MainActivity.this).getScaledDoubleTapSlop();
            final int timeout=ViewConfiguration.getDoubleTapTimeout();
            final Runnable single=()->{
                if(pendingVisitCell!=cell)return;
                clearVisitTap();
                if(phone&&cell.isClickable()&&screen==7&&cell.isShown()&&cell.hasWindowFocus())cell.performClick();
            };
            final int slop=ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();
            final Runnable select=()->{
                if(!moved&&screen==7&&cell.isShown()&&cell.hasWindowFocus()){
                    held=true;
                    if(cell.isLongClickable())cell.performLongClick();
                }
            };
            public boolean onTouch(View v,MotionEvent event){
                float dx=x-event.getRawX(),dy=y-event.getRawY();
                switch(event.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        second=pendingVisitCell==cell&&event.getEventTime()-firstUp<=timeout
                            &&dx*dx+dy*dy<=radius*radius;
                        clearVisitTap();
                        x=event.getRawX();y=event.getRawY();drag=moved=held=false;
                        if(pane!=null)start=pane.getScrollX();
                        v.removeCallbacks(select);
                        v.postDelayed(select,400L);
                        break;
                    case MotionEvent.ACTION_MOVE:
                        if(held)break;
                        if(!moved&&dx*dx+dy*dy>slop*slop){
                            moved=true;v.removeCallbacks(select);
                            drag=pane!=null&&Math.abs(dx)>Math.abs(dy);
                            if(drag)v.getParent().requestDisallowInterceptTouchEvent(true);
                        }
                        if(drag)pane.scrollTo(start+Math.round(dx),0);
                        break;
                    case MotionEvent.ACTION_UP:
                        v.removeCallbacks(select);
                        if(!held&&!moved&&dx*dx+dy*dy<=slop*slop&&screen==7&&v.isShown()&&v.hasWindowFocus()){
                            if(second)markVisit(row);
                            else{
                                firstUp=event.getEventTime();
                                pendingVisitCell=v;pendingVisitAction=single;
                                v.postDelayed(single,timeout);
                            }
                        }
                        break;
                    case MotionEvent.ACTION_POINTER_DOWN:
                    case MotionEvent.ACTION_CANCEL:
                        moved=true;drag=false;v.removeCallbacks(select);break;
                }
                return true;
            }
        });
    }
    void markVisit(LinearLayout row){
        if(highlighted!=null)tintVisit(highlighted,false);
        highlighted=highlighted==row?null:row;
        if(highlighted!=null)tintVisit(row,true);
    }
    void gridCell(LinearLayout part,View field,int width){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width,-1);
        if(part.getChildCount()>0)lp.setMarginStart(dp(4));
        part.addView(field,lp);
    }
    void gridLine(LinearLayout parent,View part,boolean header){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(header?40:56));
        if(!header)lp.topMargin=dp(9);
        parent.addView(part,lp);
    }
    TextView gridText(String value,int size,int color,boolean number){
        TextView t=text(value,size,color);
        t.setMaxLines(1);t.setIncludeFontPadding(false);
        t.setPadding(dp(2),0,dp(2),0);
        if(number){t.setTextDirection(View.TEXT_DIRECTION_LTR);t.setTypeface(Typeface.DEFAULT);}
        t.setAutoSizeTextTypeUniformWithConfiguration(7,size,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
        return t;
    }
    public static class ZiwoFill extends android.accessibilityservice.AccessibilityService {
        static ZiwoFill connected;
        final android.os.Handler timer=new android.os.Handler(android.os.Looper.getMainLooper());
        String target,phone;
        long deadline;
        int attempts,entered,retriedAt,unchanged;
        boolean usingKeys;
        long lastPress;
        int sessionWindow=-1;
        long nextWrite;
        String problem;
        final Runnable expiry=()->{
            if(phone!=null){
                String info=problem;
                clearRequest();
                Toast.makeText(this,info,Toast.LENGTH_LONG).show();
            }
        };
        final Runnable scan=new Runnable(){
            @Override public void run(){
                if(phone==null)return;
                if(android.os.SystemClock.elapsedRealtime()>=deadline){expiry.run();return;}
                try{inspectDialer();}catch(IllegalStateException ignored){}
                if(phone!=null)timer.postDelayed(this,usingKeys?205:260);
            }
        };
        void clearRequest(){
            timer.removeCallbacksAndMessages(null);
            phone=null;target=null;
        }
        void arm(String pkg,String number){
            clearRequest();
            if(!("com.ziwoagent".equals(pkg)||"com.ziwo.appagent".equals(pkg))||
                !number.matches("05[0-9]{8}"))return;
            target=pkg;phone=number;
            deadline=android.os.SystemClock.elapsedRealtime()+15000;
            attempts=0;entered=0;retriedAt=-1;unchanged=0;usingKeys=false;nextWrite=0;lastPress=0;sessionWindow=-1;
            problem="لم تظهر شاشة زيو للخدمة. تحقق من تفعيلها";
            timer.postDelayed(expiry,15000);
            timer.postDelayed(scan,400);
        }
        @Override protected void onServiceConnected(){connected=this;}
        @Override public void onInterrupt(){clearRequest();}
        @Override public void onDestroy(){
            if(connected==this)connected=null;
            clearRequest();super.onDestroy();
        }
        @Override public void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent event){
            if(phone==null||!target.equals(String.valueOf(event.getPackageName())))return;
            if(!usingKeys&&event.getEventType()==android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED){
                timer.removeCallbacks(scan);timer.postDelayed(scan,80);
            }
        }
        boolean visible(AccessibilityNodeInfo n){
            return n.isVisibleToUser()&&n.isEnabled()&&target.equals(String.valueOf(n.getPackageName()));
        }
        String label(AccessibilityNodeInfo n){
            return (n.getHintText()+" "+n.getViewIdResourceName()+" "+n.getContentDescription()).toLowerCase(Locale.ROOT);
        }
        boolean excluded(String l){
            return l.matches("(?s).*(password|login|verification|otp|email|pin_code|message|chat|بحث بالاسم|رمز|مرور|تحقق|بريد|رسالة).*");
        }
        boolean writable(AccessibilityNodeInfo n){
            return visible(n)&&!n.isPassword()&&!excluded(label(n))&&
                n.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_TEXT);
        }
        boolean phoneLabel(String l){
            return l.matches("(?s).*(dial|phone|mobile|enter.{0,12}number|type.{0,8}number|call number|هاتف|جوال|[أا]دخل.{0,8}رقم|رقم الاتصال|رقم الجوال).*");
        }
        String valueOfField(AccessibilityNodeInfo n){
            return n.getText()==null||n.isShowingHintText()?"":n.getText().toString().trim();
        }
        Rect boundsOf(AccessibilityNodeInfo n){
            Rect b=new Rect();n.getBoundsInScreen(b);return b;
        }
        String nodeText(AccessibilityNodeInfo node){
            CharSequence t=node.getText();
            if(t==null||t.length()==0)t=node.getContentDescription();
            return t==null?"":t.toString().trim();
        }
        int keyIndex(String label){
            String k=label.toUpperCase(Locale.ROOT).replaceAll("[\\s,،\\u200e\\u200f]","");
            if(k.equals("*")||k.equals("∗"))return 10;
            if(k.equals("#"))return 11;
            if(k.isEmpty())return -1;
            int digit=Character.digit(k.charAt(0),10);
            if(digit<0)return -1;
            String[] letters={"+","","ABC","DEF","GHI","JKL","MNO","PQRS","TUV","WXYZ"};
            return k.length()==1||k.substring(1).equals(letters[digit])?digit:-1;
        }
        static int firstRow(int a,int b,int c){
            return a+b+c-Math.min(a,Math.min(b,c))-Math.max(a,Math.max(b,c));
        }
        static String numberPart(String text){
            if(text==null||text.length()==0||text.length()>160)return "";
            StringBuilder out=new StringBuilder();
            for(int i=0;i<text.length();i++){
                char ch=text.charAt(i);
                int d=Character.digit(ch,10);
                if(d>=0)out.append(d);
                else if(ch=='+'||ch=='＋'){
                    if(out.length()!=0)return "";
                    out.append('+');
                }else if(Character.isWhitespace(ch)||Character.isSpaceChar(ch)
                    ||Character.getType(ch)==Character.FORMAT||Character.getType(ch)==Character.DASH_PUNCTUATION
                    ||"().,،".indexOf(ch)>=0)continue;
                else if(out.length()>0&&(text.regionMatches(true,i,"Add to Contacts",0,15)
                    ||text.startsWith("إضافة",i)))break;
                else return "";
            }
            return out.toString();
        }
        static String readDisplay(List<String> values,List<Integer> ys,List<Integer> xs,int first,int gap){
            int y=-1,anchor=-1;
            String combined="";
            for(int i=0;i<values.size();i++){
                if(ys.get(i)>=first-gap/2)continue;
                String v=values.get(i);
                if(!v.startsWith("+966"))continue;
                if(y!=-1&&Math.abs(y-ys.get(i))>gap/3)return null;
                y=ys.get(i);
                String suffix=v.substring(4);
                if(!suffix.isEmpty()){
                    if(!combined.isEmpty()&&!combined.equals(suffix))return null;
                    combined=suffix;anchor=xs.get(i);
                }
            }
            if(y==-1)return null;
            TreeMap<Integer,String> parts=new TreeMap<>();
            for(int i=0;i<values.size();i++){
                String v=values.get(i);
                if(Math.abs(ys.get(i)-y)>gap/3||v.startsWith("+")||v.isEmpty())continue;
                String prior=parts.put(xs.get(i),v);
                if(prior!=null&&!prior.equals(v))return null;
            }
            StringBuilder split=new StringBuilder();
            for(String v:parts.values())split.append(v);
            if(combined.isEmpty())return split.toString();
            if(combined.equals(split.toString())&&Math.abs(parts.firstKey()-anchor)<gap/3)return combined;
            if(parts.isEmpty())return combined;
            if(parts.firstKey()<=anchor)return null;
            return combined+split.toString();
        }
        static int resumeOffset(String expected,String shown){
            return shown!=null&&expected.startsWith(shown)?shown.length():-1;
        }
        static int nextDigit(String expected,String shown,int entered){
            if(shown==null||shown.length()!=entered||!expected.startsWith(shown)||entered>=expected.length())return -1;
            return expected.charAt(entered)-'0';
        }
        static boolean retryMissing(int sent,int seen,int retriedAt,int samples,long elapsed){
            return sent==seen+1&&retriedAt!=seen&&samples>=3&&elapsed>=1050;
        }
        void stopFill(String reason){
            clearRequest();
            Toast.makeText(this,reason,Toast.LENGTH_LONG).show();
        }
        void typeNext(AccessibilityNodeInfo[] pads,String shown){
            String expected=phone.substring(1);
            if(shown.equals(expected)){clearRequest();return;}
            if(!usingKeys){
                int offset=resumeOffset(expected,shown);
                if(offset>=0)entered=offset;
            }
            if(!expected.startsWith(shown)||shown.length()>entered){
                stopFill("توقفت التعبئة لأن الخانة تحتوي أرقامًا أخرى");return;
            }
            if(shown.length()!=entered){
                problem="تأكد ظهور "+shown.length()+" من 9 خانات. أعد اختيار نفس الرقم للمتابعة";
                if(!retryMissing(entered,shown.length(),retriedAt,++unchanged,
                        android.os.SystemClock.elapsedRealtime()-lastPress))return;
                retriedAt=shown.length();
                entered=shown.length();
            }
            unchanged=0;
            int digit=nextDigit(expected,shown,entered);
            if(digit<0)return;
            AccessibilityNodeInfo key=pads[digit];
            if(key==null||!key.refresh()||!visible(key)||keyIndex(nodeText(key))!=digit)return;
            Rect labelBox=boundsOf(key);
            for(int depth=0;depth<4&&key!=null;depth++,key=key.getParent()){
                if(!visible(key))return;
                if(!key.isClickable())continue;
                Rect box=boundsOf(key);
                if(!box.contains(labelBox.centerX(),labelBox.centerY()))return;
                for(int i=0;i<12;i++){
                    if(i==digit)continue;
                    Rect other=boundsOf(pads[i]);
                    if(box.contains(other.centerX(),other.centerY()))return;
                }
                String caption=nodeText(key);
                if(!caption.isEmpty()&&keyIndex(caption)!=digit)return;
                if(!key.refresh()||!visible(key)||!key.isClickable()||
                   android.os.SystemClock.elapsedRealtime()>=deadline)return;
                usingKeys=true;
                sessionWindow=key.getWindowId();lastPress=android.os.SystemClock.elapsedRealtime();
                if(!key.performAction(AccessibilityNodeInfo.ACTION_CLICK)){
                    stopFill("زيو لم يسمح باستخدام أزرار الأرقام");return;
                }
                entered++;
                problem="تأكد ظهور "+shown.length()+" من 9 خانات. راجع الرقم في زيو";
                return;
            }
            problem="أزرار زيو غير متاحة للتعبئة";
        }
        void inspectDialer(){
            if(usingKeys&&android.os.SystemClock.elapsedRealtime()-lastPress<180)return;
            if(usingKeys&&android.os.Build.VERSION.SDK_INT>=33)clearCache();
            AccessibilityNodeInfo root=getRootInActiveWindow();
            if(root==null||!target.equals(String.valueOf(root.getPackageName())))return;
            if(usingKeys&&root.getWindowId()!=sessionWindow){stopFill("تغيرت شاشة زيو. أعد المحاولة");return;}
            if(usingKeys&&!root.refresh())return;
            if(attempts==0&&!usingKeys)problem="افتح لوحة أرقام زيو والمس خانة الهاتف الفارغة";
            ArrayDeque<AccessibilityNodeInfo> queue=new ArrayDeque<>();
            ArrayList<AccessibilityNodeInfo> fields=new ArrayList<>();
            queue.add(root);
            int limit=1200,keys=0;
            boolean star=false,hash=false;
            AccessibilityNodeInfo[] pads=new AccessibilityNodeInfo[12];
            ArrayList<AccessibilityNodeInfo> candidates=new ArrayList<>();
            List<String> values=new ArrayList<>();
            List<Integer> ys=new ArrayList<>(),xs=new ArrayList<>();
            while(!queue.isEmpty()){
                if(--limit<0)return;
                AccessibilityNodeInfo n=queue.removeFirst();
                if(usingKeys&&android.os.Build.VERSION.SDK_INT<33&&!n.refresh())return;
                if(visible(n)){
                    if(n.isPassword())return;
                    if(!usingKeys&&writable(n))fields.add(n);
                    String key=nodeText(n);
                    int k=keyIndex(key);
                    if(k>=0){
                        if(k<10)keys|=1<<k;
                        if(k==10)star=true;
                        if(k==11)hash=true;
                        candidates.add(n);
                        if(pads[k]==null||boundsOf(n).centerY()>boundsOf(pads[k]).centerY())pads[k]=n;
                    }
                    String value=numberPart(key);
                    if(n.getContentDescription()!=null){
                        String desc=numberPart(n.getContentDescription().toString());
                        if(value.isEmpty()||desc.startsWith("+966")&&desc.length()>value.length())value=desc;
                    }
                    if(!value.isEmpty()){
                        Rect box=boundsOf(n);
                        values.add(value);xs.add(box.centerX());ys.add(box.centerY());
                    }
                }
                if(n.getChildCount()+queue.size()>limit)return;
                for(int i=0;i<n.getChildCount();i++){
                    AccessibilityNodeInfo child=n.getChild(i);
                    if(child!=null)queue.addLast(child);
                }
            }
            boolean keypad=keys==1023&&(star||hash);
            String shown=null;
            if(keypad&&star&&hash){
                int first=firstRow(boundsOf(pads[1]).centerY(),boundsOf(pads[2]).centerY(),boundsOf(pads[3]).centerY());
                int last=firstRow(boundsOf(pads[10]).centerY(),boundsOf(pads[0]).centerY(),boundsOf(pads[11]).centerY());
                int gap=(last-first)/3;
                if(gap<=0)return;
                Arrays.fill(pads,null);
                for(AccessibilityNodeInfo node:candidates){
                    int k=keyIndex(nodeText(node));
                    if(k<0)continue;
                    int row=k==0||k>=10?3:(k-1)/3;
                    if(Math.abs(boundsOf(node).centerY()-first-row*gap)>gap/3)continue;
                    if(pads[k]==null||node.isClickable())pads[k]=node;
                }
                for(AccessibilityNodeInfo pad:pads)if(pad==null)return;
                shown=readDisplay(values,ys,xs,first,gap);
            }
            if(usingKeys||(shown!=null&&!shown.isEmpty())){
                if(shown!=null)typeNext(pads,shown);
                else problem="تعذّر قراءة الرقم بعد الضغط. راجع خانة زيو";
                return;
            }
            AccessibilityNodeInfo field=null;
            for(AccessibilityNodeInfo n:fields){
                String l=label(n);
                boolean numeric=(n.getInputType()&InputType.TYPE_MASK_CLASS)==InputType.TYPE_CLASS_PHONE;
                if(!keypad&&l.matches("(?s).*(search|بحث).*")&&!phoneLabel(l))continue;
                if(!numeric&&!phoneLabel(l)&&!(keypad&&fields.size()==1))continue;
                if(field!=null){problem="توجد عدة خانات في زيو. افتح لوحة الاتصال فقط";return;}
                field=n;
            }
            if(field==null||(shown!=null&&attempts>0)){
                if(shown!=null&&android.os.SystemClock.elapsedRealtime()>=nextWrite)typeNext(pads,shown);
                else if(shown==null&&!usingKeys)problem="تعذّر قراءة لوحة زيو أو مفتاح +966";
                return;
            }
            if(!field.refresh()||!writable(field))return;
            String value=valueOfField(field);
            String clean=value.replaceAll("[ ()-]","");
            if(phone.equals(localNumber(clean,true))){clearRequest();return;}
            boolean prefix=clean.equals("+966")||clean.equals("966");
            if(!value.isEmpty()&&!prefix){
                problem="خانة زيو تحتوي رقمًا آخر. امسحها وأعد المحاولة";return;
            }
            long now=android.os.SystemClock.elapsedRealtime();
            if(attempts>=3||now<nextWrite||now>=deadline)return;
            if(!field.isFocused()&&attempts==0&&field.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_FOCUS)){
                field.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
                if(!field.refresh()||!writable(field)||!value.equals(valueOfField(field)))return;
            }
            String number=prefix?clean+phone.substring(1):shown!=null?phone.substring(1):phone;
            Bundle args=new Bundle();
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,number);
            nextWrite=now+1300;attempts++;
            boolean accepted=field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args);
            problem=accepted?"لم يؤكد زيو ظهور الرقم. تحقق من الخانة":"زيو لم يقبل التعبئة. اضغط مطولًا على الجوال لنسخه";
        }
    }
    void sendZiwo(String id,String number,Uri tel){
        ZiwoFill service=ZiwoFill.connected;
        if(service!=null)service.arm(id,number);
        for(String action:new String[]{Intent.ACTION_DIAL,Intent.ACTION_VIEW})
            if(openDialTarget(new Intent(action,tel).setPackage(id)))return;
        Intent launch=getPackageManager().getLaunchIntentForPackage(id);
        if(launch!=null&&openDialTarget(launch)){
            if(service==null){
                copyVisitPhone(number);
                message("تم نسخ الرقم للصقه في زيو");
            }else message("جارٍ تعبئة الرقم في زيو");
            return;
        }
        if(service!=null)service.clearRequest();
        message("تعذر فتح ZIWO");
    }
    String ziwoPackage(){
        for(String id:new String[]{"com.ziwoagent","com.ziwo.appagent"})
            if(getPackageManager().getLaunchIntentForPackage(id)!=null)return id;
        return null;
    }
    boolean openDialTarget(Intent intent){
        try{startActivity(intent);return true;}
        catch(ActivityNotFoundException|SecurityException e){return false;}
    }
    static ClipData privateClip(String label,CharSequence value){
        ClipData data=ClipData.newPlainText(label,value);
        {
            android.os.PersistableBundle flags=new android.os.PersistableBundle();
            flags.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE,true);
            data.getDescription().setExtras(flags);
        }
        return data;
    }
    void copyVisitPhone(String number){
        ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(privateClip("رقم الجوال",number));
    }
    void choosePhone(String raw,String person){
        String number=localNumber(raw,true);
        if(number==null||number.isEmpty()){message("تحقق من رقم الجوال");return;}
        Uri tel=Uri.fromParts("tel",number,null);
        String id=ziwoPackage();
        LinearLayout card=column(),options=line();
        android.app.Dialog dialog=visitSheet(card,number,person,INK);
        card.addView(options,-1,-2);
        for(int i=0;i<2;i++){
            boolean ziwo=i==1;
            LinearLayout tile=column();tile.setGravity(Gravity.CENTER);
            tile.setBackground(panel(ziwo?0xffefecff:0xffdff7ef,17));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(104),1);
            lp.setMargins(dp(4),dp(5),dp(4),dp(4));options.addView(tile,lp);
            int tint=ziwo?GREEN:0xff08765c;
            android.graphics.drawable.Drawable icon=null;
            if(ziwo&&id!=null)try{icon=getPackageManager().getApplicationIcon(id);}
            catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
            if(ziwo&&icon==null){
                TextView z=text("Z",24,WHITE);z.setBackground(panel(GREEN,14));tile.addView(z,dp(42),dp(42));
            }else{
                ImageView image=new ImageView(this);
                if(ziwo)image.setImageDrawable(icon);
                else{image.setImageResource(android.R.drawable.ic_menu_call);image.setColorFilter(tint);}
                tile.addView(image,dp(42),dp(42));
            }
            String label=ziwo?"ZIWO":"اتصال عادي";
            TextView caption=text(label,16,tint);caption.setPadding(0,dp(6),0,0);tile.addView(caption,-1,-2);
            tile.setContentDescription(label);
            tile.setOnClickListener(v->{
                dialog.dismiss();
                if(!ziwo){
                    Intent dial=new Intent(Intent.ACTION_DIAL,tel);
                    android.telecom.TelecomManager tm=getSystemService(android.telecom.TelecomManager.class);
                    String pkg=tm==null?null:tm.getDefaultDialerPackage();
                    if(pkg!=null&&openDialTarget(new Intent(dial).setPackage(pkg)))return;
                    if(!openDialTarget(dial))message("تعذر فتح الهاتف");
                    return;
                }
                if(id==null){message("تطبيق ZIWO غير مثبت");return;}
                if(ZiwoFill.connected!=null){sendZiwo(id,number,tel);return;}
                new android.app.AlertDialog.Builder(this)
                    .setTitle("تعبئة رقم زيو")
                    .setMessage("للتعبئة التلقائية، فعّل خدمة «مساعد+ لتعبئة زيو» في إمكانية الوصول ثم ارجع واضغط ZIWO. تفحص الخدمة عناصر شاشة زيو فقط خلال ١٥ ثانية من طلبك لتعبئة خانة الهاتف الفارغة مباشرة أو عبر أزرار الأرقام فقط. لا تبدأ مكالمة ولا تحفظ محتوى الشاشة. يمكنك فتح زيو دون تفعيلها ونسخ الرقم عند الحاجة.")
                    .setPositiveButton("فتح الإعدادات",(d,w)->{
                        if(!openDialTarget(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                            message("افتح إمكانية الوصول من إعدادات الجهاز");
                    })
                    .setNeutralButton("فتح دون الخدمة",(d,w)->sendZiwo(id,number,tel))
                    .setNegativeButton("إلغاء",null).show();
            });
        }
    }
    class VisitScroll {
        final java.util.List<HorizontalScrollView> panes=new java.util.ArrayList<>();
        boolean updating;
        void connect(HorizontalScrollView view){
            panes.add(view);
            view.setOnScrollChangeListener((source,x,y,oldX,oldY)->{
                if(updating)return;
                updating=true;
                try{
                    for(HorizontalScrollView other:panes)
                        if(other!=source&&other.getScrollX()!=x)other.scrollTo(x,0);
                }finally{updating=false;}
            });
        }
    }
    HorizontalScrollView visitPane(LinearLayout content){
        HorizontalScrollView pane=new HorizontalScrollView(this);
        pane.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        pane.setHorizontalScrollBarEnabled(false);
        pane.setHorizontalFadingEdgeEnabled(false);
        pane.setOverScrollMode(View.OVER_SCROLL_NEVER);
        pane.addView(content,new FrameLayout.LayoutParams(-2,-2));
        return pane;
    }
    void bindVisitProgram(TextView cell,JSONObject row,LinearLayout visitRow){
        String value=visibleValue(row.optString("program"));
        cell.setText(value);
        cell.setContentDescription("نوع الزيارة "+value+"، اضغط مطولًا للتعديل");
        cell.setOnLongClickListener(v->{
            if(screen==7&&!reading&&cell.isShown())chooseVisitProgram(cell,row);
            return true;
        });
        visitTouch(cell,null,visitRow,false);
    }
    void chooseVisitProgram(TextView cell,JSONObject source){
        LinearLayout list=column();
        list.setPadding(dp(3),dp(3),dp(3),dp(3));
        list.setBackground(panel(0xffe8ebfc,14));
        PopupWindow menu=new PopupWindow(list,cell.getWidth()+dp(6),ViewGroup.LayoutParams.WRAP_CONTENT,true);
        menu.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        menu.setOutsideTouchable(true);
        menu.setElevation(dp(6));
        for(int i=1;i<=2;i++){
            final String plan=plans[i];
            boolean current=plan.equals(source.optString("program"));
            TextView option=gridText(plan,14,0xff182950,false);
            GradientDrawable tile=panel(current?0xffe4dfff:0xfff4f8ff,12);
            tile.setStroke(dp(1),current?GREEN:WHITE);
            option.setBackground(tile);
            option.setSelected(current);
            option.setFocusable(true);
            option.setOnClickListener(v->{
                menu.dismiss();
                if(!current&&cell.isAttachedToWindow())saveVisitField(cell,source,"program",plan,"نوع الزيارة");
            });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));
            if(i==2)lp.topMargin=dp(3);
            list.addView(option,lp);
        }
        int[] pos=new int[2];
        cell.getLocationInWindow(pos);
        int y=pos[1]+cell.getHeight()+dp(2);
        if(y+dp(105)>cell.getRootView().getHeight()-dp(24))y=pos[1]-dp(107);
        menu.showAtLocation(cell,Gravity.TOP|Gravity.LEFT,Math.max(0,pos[0]-dp(3)),Math.max(0,y));
    }
    void editVisitField(TextView cell,JSONObject source,String key,String title){
        if(screen!=7||reading)return;
        boolean phone=key.equals("phone"),number=key.equals("num");
        String original=visibleValue(source.optString(key));
        LinearLayout card=column();
        android.app.Dialog dialog=visitSheet(card,"تعديل "+title,key.equals("person")?"":source.optString("person"),PLUM);
        EditText input=new EditText(this);
        input.setSingleLine();input.setGravity(Gravity.CENTER);input.setTextSize(17);
        input.setHint(title);input.setTextColor(INK);input.setBackground(panel(WHITE,12));
        if(phone||number){
            input.setInputType(phone?InputType.TYPE_CLASS_PHONE:InputType.TYPE_CLASS_NUMBER);
            input.setTextDirection(View.TEXT_DIRECTION_LTR);
        }
        input.setText(phone?displayPhone(original):original);input.setSelectAllOnFocus(true);
        card.addView(input,-1,dp(54));
        LinearLayout buttons=line();
        Button save=action("حفظ",PLUM,WHITE,v->{
            String value=input.getText().toString().trim();
            if(key.equals("person")&&value.isEmpty()){input.setError("الاسم مطلوب");return;}
            if(phone||number){
                value=localNumber(value,phone);
                if(value==null){input.setError(phone?"أدخل جوالًا يبدأ بـ 05":"رقم الزيارة يبدأ بـ 7");return;}
            }
            if(value.equals(original)||saveVisitField(cell,source,key,value,title))dialog.dismiss();
        });
        buttons.addView(save,new LinearLayout.LayoutParams(0,-1,1));
        if(phone&&!original.isEmpty()){
            buttons.addView(action("نسخ",0xffe9e3ff,PLUM,v->copyVisitPhone(input.getText().toString())),
                new LinearLayout.LayoutParams(0,-1,1));
        }
        buttons.addView(action("إلغاء",0xffeef0f5,INK,v->dialog.dismiss()),new LinearLayout.LayoutParams(0,-1,1));
        card.addView(new View(this),-1,dp(8));card.addView(buttons,-1,dp(48));
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        input.requestFocus();
    }
    boolean saveVisitField(TextView cell,JSONObject source,String key,String value,String title){
        if(screen!=7||reading||!cell.isAttachedToWindow()){message("تغيّرت القائمة، أعد المحاولة");return false;}
        try{
            synchronized(DATA){
                JSONArray all=rows();
                boolean inSync=all.toString().equals(displayedVisits);
                String id=visitKey(source);
                JSONObject item=null;
                for(int j=0;j<all.length();j++){
                    JSONObject candidate=all.getJSONObject(j);
                    if(id.equals(visitKey(candidate))){
                        if(item!=null){message("توجد زيارتان متطابقتان");return false;}
                        item=candidate;
                    }else if(key.equals("num")&&sameRestoreNumber(value,candidate)){
                        message("رقم الزيارة موجود مسبقًا");return false;
                    }
                }
                if(item==null||item.has("deletedId")||removedFrom(item,3)||completed(item)!=0||
                    item.optLong("modified")!=source.optLong("modified")){
                    message("تم تحديث الزيارة، أعد المحاولة");return false;
                }
                long changed=Math.max(System.currentTimeMillis(),item.optLong("modified")+1);
                item.put("originalVisitId",id).put(key,value).put("modified",changed);
                if(!persist(all)){message("تعذّر حفظ التغيير");return false;}
                source.put("originalVisitId",id).put(key,value).put("modified",changed);
                if(inSync)displayedVisits=all.toString();
                String shown=key.equals("phone")?displayPhone(value):value;
                cell.setText(shown);
                cell.setContentDescription(title+" "+shown+"، اضغط مطولًا للتعديل");
                if(key.equals("phone"))cell.setClickable(!shown.isEmpty());
                return true;
            }
        }catch(JSONException e){message("تعذّر حفظ التغيير");return false;}
    }
    void drawGrid(JSONArray saved,VisitScroll visitLines)throws JSONException{
        int width=getResources().getDisplayMetrics().widthPixels-2*dp(visitInset());
        int pinned=Math.min(dp(254),Math.max(dp(145),Math.round(width*.49f)));
        int pane=Math.max(dp(185),width-pinned-dp(4)-2);
        int gap=dp(4),code=Math.round(pane*.26f);
        int phoneWidth=Math.max(dp(96),Math.round(pane*.44f));
        int city=Math.max(dp(64),pane-code-phoneWidth-2*gap);
        int key=dp(49),schedule=dp(70);
        int[] widths={dp(26),pinned-dp(26)-gap,city,phoneWidth+dp(6),code+dp(10),dp(115),key,schedule,key};
        LinearLayout fixed=column(),moving=column();
        LinearLayout table=line();
        HorizontalScrollView details=visitPane(moving);
        visitLines.connect(details);
        table.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        table.addView(fixed,pinned,-2);
        LinearLayout.LayoutParams space=new LinearLayout.LayoutParams(0,-2,1);space.setMarginStart(gap);
        table.addView(details,space);add(table,-1,9);
        LinearLayout labels=line(),keys=line();
        String[] captions={"#","الاسم","المدينة","الجوال","رقم الزيارة","نوع الزيارة","تنفيذ","إعادة جدولة","إلغاء"};
        for(int i=0;i<widths.length;i++)gridCell(i<2?keys:labels,gridText(captions[i],14,0xff273b62,false),widths[i]);
        gridLine(fixed,keys,true);gridLine(moving,labels,true);
        if(saved.length()==0){add(text("لا توجد زيارات",15,SLATE),-1,32);return;}
        for(int j=0;j<saved.length();j++){
            JSONObject r=saved.getJSONObject(j);LinearLayout row=line(),identity=line();row.setTag(identity);
            String phone=displayPhone(visibleValue(r.optString("phone")));
            String[] values={String.valueOf(j+1),visibleValue(r.optString("person")),visibleValue(r.optString("city")),phone,visibleValue(r.optString("num"))};
            for(int k=0;k<5;k++){
                TextView group=gridText(values[k],new int[]{14,16,15,17,17}[k],k==3?0xff4036aa:k==0||k==4?0xff425883:0xff182950,k==3||k==4);
                if(k==1){
                    group.setMaxLines(1);
                    group.setGravity(Gravity.CENTER);
                    group.setAutoSizeTextTypeUniformWithConfiguration(10,17,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
                }
                if(k==3){
                    group.setOnClickListener(v->choosePhone(r.optString("phone"),r.optString("person")));
                    group.setClickable(!phone.isEmpty());
                }
                if(k>0){
                    String fieldKey=k==1?"person":k==2?"city":k==3?"phone":"num";
                    String title=captions[k];
                    group.setContentDescription(title+" "+values[k]+"، اضغط مطولًا للتعديل");
                    group.setOnLongClickListener(v->{editVisitField(group,r,fieldKey,title);return true;});
                }else{
                    group.setContentDescription("الصف "+values[k]+"، اضغط مرتين للتظليل أو إلغائه");
                    group.setOnClickListener(v->markVisit(row)); // Accessibility activation
                }
                visitTouch(group,k<2?details:null,row,k==3);
                if(k==1||k==2||k==4){
                    group.setEllipsize(android.text.TextUtils.TruncateAt.END);

                }
                gridCell(k<2?identity:row,group,widths[k]);
            }
            TextView program=gridText("",14,0xff182950,false);
            bindVisitProgram(program,r,row);
            gridCell(row,program,widths[5]);
            visitButtons(row,r,widths);
            tintVisit(row,false);
            gridLine(fixed,identity,false);
            gridLine(moving,row,false);

        }
    }
    String stateOf(JSONObject r){
        if(r.optLong("scheduled")>0)return new java.text.SimpleDateFormat("dd/MM/yyyy",Locale.US).format(new Date(r.optLong("scheduled")));
        return r.optString("state","");
    }
    boolean changeVisit(JSONObject source,String state,long date){
        if(screen!=7||reading)return false;
        try{
            synchronized(DATA){
                JSONArray all=rows();
                for(int j=0;j<all.length();j++){
                    JSONObject item=all.getJSONObject(j);
                    if(!visitKey(item).equals(visitKey(source)))continue;
                    if(item.optLong("modified")!=source.optLong("modified")){message("تم تحديث الزيارة، أعد المحاولة");show(7);return false;}
                    if(state!=null&&date==0&&checkLocked(checkStamp(item,headingDate()),java.time.ZonedDateTime.now(RIYADH)))return false;
                    if(state==null)all.put(j,removeFrom(item,3));
                    else{
                        long changed=Math.max(System.currentTimeMillis(),item.optLong("modified")+1);
                        if("منفّذة".equals(state)){
                            if(!item.has("primaryDay")&&executionDay(item)<=0)item.put("primaryDay",headingDate().toEpochDay());
                            item.put("completedAt",datedCompletion(item,changed));
                        }
                        item.put("executionDay",0).put("state",state).put("scheduled",date).put("modified",changed);
                    }
                    if(persist(all)){show(7);return true;}else message("تعذّر حفظ التغيير");
                    return false;
                }
            }
        }catch(JSONException e){message("تعذّر تحديث الزيارة");}
        return false;
    }
    void visitAction(JSONObject r,int index){
        if(reading)return;
        if(index==1){schedulePicker(target->changeVisit(r,"مجدولة",target));return;}
        String detail=(r.optString("person")+"  "+r.optString("num")).trim();
        boolean cancel=index==2;
        if(!cancel&&checkLocked(checkStamp(r,headingDate()),java.time.ZonedDateTime.now(RIYADH)))return;
        askVisit(cancel?"هل تم إلغاء الزيارة / تحويلها لآخر / تعذّر الزيارة؟":"تنفيذ الزيارة؟",cancel?"":detail,
            cancel?"نعم":"تنفيذ",cancel?"لا":"رجوع",cancel?ROSE:SEA,
            ()->changeVisit(r,cancel?null:"منفّذة",0),cancel?null:r);

    }
    void visitButtons(LinearLayout box,JSONObject r,int[] widths){
        String[] titles={"تنفيذ","إعادة جدولة","إلغاء"};
        for(int i=0;i<3;i++){
            final int idx=i;
            final int accent=WHITE;
            int fill=new int[]{0xff04775f,0xff5940c5,0xffc32950}[i];
            Button button=action("",fill,accent,v->visitAction(r,idx));
            button.setContentDescription(titles[i]+" "+r.optString("person"));
            button.setTooltipText(titles[i]);button.setElevation(0);button.setMinWidth(0);button.setMinimumWidth(0);
            button.setPadding(0,0,0,0);
            android.graphics.drawable.Drawable symbol=new android.graphics.drawable.Drawable(){
                public void setAlpha(int alpha){}
                public void setColorFilter(ColorFilter f){}
                public int getOpacity(){return PixelFormat.TRANSLUCENT;}
                public void draw(Canvas c){
                    Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(accent);p.setStrokeWidth(2);
                    p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
                    c.save();
                    float side=dp(44);
                    c.translate(getBounds().centerX(),getBounds().centerY());
                    p.setColor(fill);p.setStyle(Paint.Style.FILL);
                    c.drawRoundRect(new RectF(-getBounds().width()/2f,-dp(24),getBounds().width()/2f,dp(24)),dp(13),dp(13),p);
                    p.setStyle(Paint.Style.STROKE);p.setColor(accent);
                    c.scale(side/42f,side/42f);c.translate(-12,-12);
                    if(idx==1){
                        c.drawRoundRect(new RectF(3,5,21,21),3,3,p);c.drawLine(3,10,21,10,p);
                        c.drawLine(8,3,8,7,p);c.drawLine(16,3,16,7,p);
                    }else{
                        
                        if(idx==0){c.drawLine(3,12,10,18,p);c.drawLine(10,18,21,5,p);}
                        else{c.drawLine(5,5,19,19,p);c.drawLine(5,19,19,5,p);}
                    }
                    c.restore();
                }
            };
            button.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x21000000),symbol,panel(WHITE,16)));
            if(i==0)guard(button,checkStamp(r,headingDate()));
            gridCell(box,button,widths[i+6]);
        }
    }
    LinearLayout line(){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);return row;
    }
    final String[] titles={"الاسم","المدينة","رقم الزيارة","رقم الجوال"};
    LinearLayout recordCard(LinearLayout parent,int number){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg=frost(22);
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
        boolean compact=getResources().getConfiguration().screenWidthDp<390||getResources().getConfiguration().fontScale>1.18f;
        LinearLayout line=null;
        for(int i=0;i<4;i++){
            if(i%2==0||compact){line=line();card.addView(line,-1,-2);}
            LinearLayout group=new LinearLayout(this);group.setOrientation(LinearLayout.VERTICAL);
            group.setPadding(dp(3),dp(8),dp(3),dp(2));
            TextView name=text(titles[i]+(edit&&i==0?" *":""),13,0xff605e78);
            name.setGravity(Gravity.RIGHT);group.addView(name);
            if(edit){
                EditText f=new EditText(this);cells[i]=f;f.setTextSize(15);f.setTextColor(INK);
                f.setContentDescription(titles[i]);f.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);
                if(i>=2){f.setInputType(InputType.TYPE_CLASS_NUMBER);f.setTextDirection(View.TEXT_DIRECTION_LTR);}
                f.setText(i==3?displayPhone(values[i]):values[i]);f.setBackground(panel(WHITE,12));f.setMinHeight(dp(52));f.setPadding(dp(7),dp(6),dp(7),dp(6));group.addView(f);
            }else{
                TextView value=text(values[i].isEmpty()?"—":values[i],16,INK);value.setGravity(Gravity.RIGHT);
                value.setTextIsSelectable(true);group.addView(value);
            }
            line.addView(group,new LinearLayout.LayoutParams(0,-2,1));
        }
    }
    void renderDraft(){
        draftArea.removeAllViews();inputs.clear();
        confirm.setVisibility(drafts.isEmpty()?View.GONE:View.VISIBLE);
        for(String[] data:drafts){
            EditText[] cells=new EditText[4];inputs.add(cells);
            LinearLayout card=recordCard(draftArea,drafts.size()>1?inputs.size():0);
            pairs(card,data,cells);
            LinearLayout options=line();Button[] optionsById=new Button[3];
            int current=data.length>4&&plans[2].equals(data[4])?2:1;
            cells[0].setTag(plans[current]);
            for(int n=1;n<=2;n++){
                final int idx=n;
                Button option=optionsById[n]=action(plans[n],WHITE,INK,v->{
                    cells[0].setTag(plans[idx]);paintPlans(optionsById,idx);
                });
                option.setMinWidth(0);option.setMinimumWidth(0);option.setTextSize(13);
                if(n==2)options.addView(new View(this),dp(6),1);
                options.addView(option,new LinearLayout.LayoutParams(0,-2,1));
            }
            paintPlans(optionsById,current);card.addView(options,-1,-2);
            if(drafts.size()>1){
                Button remove=action("استبعاد",PALE,INK,v->{
                    if(reading)return;
                    int pos=inputs.indexOf(cells);remember();if(pos>=0)drafts.remove(pos);
                    renderDraft();note.setText("للمراجعة  •  "+drafts.size());
                });
                remove.setTextSize(13);card.addView(remove,-1,dp(48));
            }
        }
    }
    void saveScan(){
        remember();
        try{
            synchronized(DATA){
            JSONArray all=rows();Set<String> known=new HashSet<>();
            for(int j=0;j<all.length();j++)known.add(digits(all.getJSONObject(j).optString("num")));
            int added=0,skipped=0;
            for(int j=0;j<drafts.size();j++){
                String[] d=drafts.get(j);
                if(d[0].isEmpty()&&d[1].isEmpty()&&d[2].isEmpty()&&d[3].isEmpty())continue;
                if(d[0].isEmpty()){inputs.get(j)[0].setError("الاسم مطلوب");inputs.get(j)[0].requestFocus();return;}
                if(!validFields(inputs.get(j)))return;
                String id=digits(d[2]);
                if(!id.isEmpty()&&!id.matches("7[0-9]{5,6}")){inputs.get(j)[2].setError("رقم الزيارة ٦ أو ٧ خانات يبدأ بـ٧");inputs.get(j)[2].requestFocus();return;}
                if(!id.isEmpty()&&!known.add(id)){skipped++;continue;}
                all.put(new JSONObject().put("originalVisitId",java.util.UUID.randomUUID().toString()).put("primaryDay",headingDate().toEpochDay()).put("person",d[0]).put("city",d[1]).put("phone",displayPhone(d[3])).put("num",id).put("program",d.length>4&&plans[2].equals(d[4])?plans[2]:plans[1]).put("time",System.currentTimeMillis()));
                added++;
            }
            if(added==0){note.setText(skipped>0?"أرقام الزيارات محفوظة مسبقًا":"أدخل بيانات الزيارة");return;}
            if(persist(all)){
                inputs.clear();drafts.clear();upper.setText("");lower.setText("");show(7);
                if(skipped>0)message("تم تجاوز الزيارات المكررة وعددها "+skipped);
                return;
            }
        }}catch(JSONException ignored){}
        note.setText("تعذّر حفظ الزيارات");
    }
    public void onBackPressed(){
        if(screen==7){if(highlighted!=null)markVisit(highlighted);else if(!reading)super.onBackPressed();return;}
        if(menu!=null&&menu.getVisibility()==View.VISIBLE)menu.setVisibility(View.GONE);
        else if(screen==0)super.onBackPressed();
        else if(screen==2)show(7);
        else show(screen>=4?3:screen==3?libraryOrigin:0);
    }
}
