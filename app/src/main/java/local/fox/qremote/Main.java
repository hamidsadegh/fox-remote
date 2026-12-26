package local.fox.qremote;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class Main extends Activity {
    Palette theme;
    int BG,PANEL,LIGHT,MINT,MUTED;
    ImageButton power;
    boolean pauseNext=true;
    SharedPreferences prefs;
    Board root;
    TextView status,hint;
    EditText input;
    Session link;
    Profile selected;
    List<Profile> devices;
    FrameLayout shell;
    Settings panel;
    Orbit pad;

    int generation;
    int wakeTries;
    boolean active;
    final Runnable retry=()->{if(active && (link==null || !link.ready))connect();};
    boolean swipe;
    String ip;
    int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int r){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));return d;
    }
    class Board extends ViewGroup {
        final Map<String,View> items=new LinkedHashMap<>();
        Geometry layout;
        Board(){
            super(Main.this);
            setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{theme.top,BG,theme.base}));
            setFocusableInTouchMode(true);
        }
        void put(String id,View child){items.put(id,child);addView(child);}
        @Override protected void onMeasure(int ws,int hs){
            int w=MeasureSpec.getSize(ws),h=MeasureSpec.getSize(hs);
            float density=getResources().getDisplayMetrics().density;
            layout=new Geometry(Math.max(260,Math.round((w-getPaddingLeft()-getPaddingRight())/density)),
                Math.max(50,Math.round((h-getPaddingTop()-getPaddingBottom())/density)));
            for(Map.Entry<String,View> entry:items.entrySet()){
                View v=entry.getValue();
                int[] b=layout.boxes.get(entry.getKey());
                v.setVisibility(b==null?INVISIBLE:VISIBLE);
                if(b!=null)v.measure(MeasureSpec.makeMeasureSpec(dp(b[2]),MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(dp(b[3]),MeasureSpec.EXACTLY));
            }
            setMeasuredDimension(w,h);
        }
        @Override protected void onLayout(boolean change,int l,int t,int r,int b){
            for(Map.Entry<String,View> entry:items.entrySet()){
                int[] rect=layout.boxes.get(entry.getKey());
                if(rect==null)continue;
                int x=getPaddingLeft()+dp(rect[0]),y=getPaddingTop()+dp(rect[1]);
                entry.getValue().layout(x,y,x+dp(rect[2]),y+dp(rect[3]));
            }
        }
    }
    TextView label(String name,int size,int color){
        TextView t=new TextView(this);t.setText(name);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(Gravity.CENTER);t.setMaxLines(1);t.setEllipsize(TextUtils.TruncateAt.END);
        t.setIncludeFontPadding(false);t.setTypeface(Typeface.create("sans-serif-medium",0));
        t.setAutoSizeTextTypeUniformWithConfiguration(11,size,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        return t;
    }
    android.graphics.drawable.Drawable icon(String id,int color,int size){
        android.graphics.drawable.Drawable d=getDrawable(getResources().getIdentifier(id,"drawable",getPackageName())).mutate();
        d.setTint(color);d.setBounds(0,0,dp(size),dp(size));return d;
    }
    void style(View v,int color,int radius){
        GradientDrawable tile=shape(color,radius);
        if(color==PANEL){
            tile.setColors(new int[]{theme.tile,theme.base});
            tile.setStroke(dp(1),theme.line);
        }
        v.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x428de5ff),tile,shape(Color.WHITE,radius)));
    }
    void action(String id,View v,String desc,Runnable run){
        v.setContentDescription(desc);v.setTooltipText(desc);
        v.setOnClickListener(t->{t.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);run.run();});
        root.put(id,v);
    }
    TextView button(String id,String name,String desc,Runnable run){
        TextView v=label(name,14,LIGHT);
        style(v,PANEL,16);action(id,v,desc,run);return v;
    }
    void iconButton(String id,String desc,String code,boolean clear){
        ImageButton b=new ImageButton(this);b.setImageDrawable(icon(id,LIGHT,24));
        b.setScaleType(ImageView.ScaleType.CENTER);b.setPadding(0,0,0,0);
        style(b,clear?Color.TRANSPARENT:PANEL,80);
        action(id,b,desc,code==null?this::settings:()->key(code));
    }
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=getSharedPreferences("tv",MODE_PRIVATE);
        devices=Profile.saved(prefs);
        for(Profile device:devices)
            if(selected==null||device.id().equals(prefs.getString("active","")))selected=device;
        if(selected!=null)Profile.store(prefs,devices,selected);
        try{theme=Palette.valueOf(prefs.getString("theme","MODERN"));}
        catch(IllegalArgumentException ex){theme=Palette.MODERN;}
        pauseNext=state==null||state.getBoolean("pauseNext",true);
        shell=new FrameLayout(this);
        setContentView(shell);
        render();
        if(selected==null){Profile.store(prefs,devices,null);settings();}
    }
    void render(){
        boolean retrying=wakeTries>0;
        String draft=input==null?"":input.getText().toString();
        String previous=status==null?"Connecting…":status.getText().toString();
        if(root!=null){
            root.removeCallbacks(retry);
            shell.removeView(root);
        }
        ip=selected==null?"":selected.host;
        boolean samsung=selected!=null&&selected.pointer();
        swipe=!samsung||prefs.getBoolean("swipe",false);
        BG=theme.bg;PANEL=theme.base;MINT=theme.accent;LIGHT=theme.ink;
        MUTED=theme==Palette.CLASSIC?0xffd0bfae:0xffadbed0;
        root=new Board();
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        if(android.os.Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            shell.setOnApplyWindowInsetsListener((v,i)->{
                android.graphics.Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime()|WindowInsets.Type.displayCutout());
                v.setPadding(in.left,in.top,in.right,in.bottom);return i;
            });
        }
        shell.addView(root,0,new FrameLayout.LayoutParams(-1,-1));
        shell.requestApplyInsets();
        if(retrying)root.postDelayed(retry,2500);
        LinearLayout device=new LinearLayout(this);device.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark=new ImageView(this);mark.setImageDrawable(icon("fox",MINT,36));
        device.addView(mark,dp(36),dp(36));
        LinearLayout info=new LinearLayout(this);info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(10),0,0,0);
        TextView title=label((selected==null?"Add TV":selected.name)+"  ⌄",20,LIGHT);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        status=label(previous,12,link!=null&&link.ready?MINT:MUTED);status.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        info.addView(title,-1,dp(26));info.addView(status,-1,dp(18));device.addView(info,-1,-2);
        device.setOnClickListener(v->settings());root.put("device",device);
        iconButton("settings","TV settings",null,true);
        power=new ImageButton(this);
        power.setImageDrawable(icon("power",0xffff908d,23));
        power.setScaleType(ImageView.ScaleType.CENTER);power.setPadding(0,0,0,0);
        powerColor(0);
        action("power",power,"TV power",this::power);
        input=new EditText(this);input.setSingleLine();input.setHint("Search or type");
        input.setHintTextColor(MUTED);input.setTextColor(LIGHT);input.setTextSize(15);input.setBackground(shape(PANEL,16));
        input.setCompoundDrawables(icon("search",MUTED,18),null,null,null);
        input.setCompoundDrawablePadding(dp(7));
        input.setPadding(dp(11),0,dp(5),0);input.setImeOptions(EditorInfo.IME_ACTION_GO|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setId(0x10001);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4096)});
        input.setOnEditorActionListener((v,a,e)->{open();return true;});
        input.setSelectAllOnFocus(true);root.put("input",input);
        TextView open=button("open","Open","Search or open a website",this::open);
        style(open,theme.tile,16);open.setTextColor(MINT);
        button("send","Send","Type in the selected TV field",this::type);
        hint=label("",12,LIGHT);touchpad();mode(swipe);
        GradientDrawable bg=shape(0xff101928,26);
        bg.setColors(new int[]{theme.top,theme.bg,theme.base});
        bg.setOrientation(GradientDrawable.Orientation.TL_BR);bg.setStroke(dp(1),theme.line);
        pad.setBackground(bg);pad.setClipToOutline(true);
        if(samsung)root.put("mode",new ModeSwitch(this));
        else root.put("mode",label(selected==null?"Add a TV":selected.kind==Profile.Kind.PLAYER?"Playback controls":selected.kind.label,14,MINT));
        root.put("volume",new Volume(this));
        iconButton("back","Back","RETURN",false);
        iconButton("home","Home","HOME",false);
        iconButton("mute","Mute","MUTE",false);
        TextView ok=button("ok","OK","Select on TV",()->key("ENTER"));
        ok.setTextSize(20);ok.setTextColor(BG);style(ok,MINT,80);
        ok.setAutoSizeTextTypeUniformWithConfiguration(13,20,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        ImageButton media=new ImageButton(this);
        media.setImageDrawable(icon("media",LIGHT,24));media.setPadding(0,0,0,0);
        media.setScaleType(ImageView.ScaleType.CENTER);style(media,PANEL,80);
        action("media",media,"Play or pause. Hold to choose.",()->{
            if(selected!=null&&selected.kind==Profile.Kind.PLAYER&&link instanceof Bridge)
                playback(((Bridge)link).playing);
            else playback(pauseNext);
        });
        media.setTooltipText(null);
        media.setOnLongClickListener(v->{
            new AlertDialog.Builder(this).setTitle("Playback").setItems(
                new String[]{"Play","Pause"},(d,which)->playback(which==1)).show();
            return true;
        });
        input.setText(draft);
        boolean nav=selected!=null&&selected.kind!=Profile.Kind.PLAYER;
        if(!nav){
            hint.setText("Choose a remote for navigation");
            pad.setOnTouchListener(null);pad.setOnClickListener(null);
        }
        for(String id:new String[]{"ok","home","back","pad"})enable(id,nav);
        enable("input",selected!=null&&(selected.keyboard()||selected.browser()));
        enable("open",selected!=null&&selected.browser());
        enable("send",selected!=null&&selected.keyboard());
        if(selected!=null&&!selected.browser()&&selected.keyboard()){
            input.setHint("Type on TV");input.setOnEditorActionListener((v,a,e)->{type();return true;});
        }
        if(link!=null)powerColor(link.ready?(link.off?-1:1):link.stopped?-1:0);
        root.requestFocus();
    }
    void enable(String id,boolean yes){
        View view=root.items.get(id);view.setEnabled(yes);view.setAlpha(yes?1:.35f);
    }
    void mode(boolean useSwipes){
        swipe=useSwipes;if(selected!=null&&selected.pointer())prefs.edit().putBoolean("swipe",swipe).apply();
        pad.swipe=swipe;pad.invalidate();
        pad.setContentDescription(swipe?"Swipe for directions, tap to select":"Slide pointer, tap to click");
        hint.setTextColor(swipe?theme.alt:MINT);
        hint.setText(swipe?"Swipe to navigate   ·   Tap for OK":"Slide to move   ·   Tap to click");
    }
    void touchpad(){
        pad=new Orbit(this);
        pad.setContentDescription("TV touchpad");
        hint.setPadding(dp(8),0,dp(8),dp(9));
        pad.addView(hint,new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
        root.put("pad",pad);
        pad.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);if(swipe)key("ENTER");else mouse("LeftClick",0,0);});
        pad.setOnTouchListener(new View.OnTouchListener(){
            float x,y;boolean moved,cancel;long last;
            public boolean onTouch(View v,MotionEvent e){
                int a=e.getActionMasked();
                pad.touch(e.getX(),e.getY(),a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL);
                if(a==MotionEvent.ACTION_DOWN){
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    pad.direction=-1;x=e.getX();y=e.getY();moved=cancel=false;last=0;hint.setAlpha(0.35f);return true;
                }
                if(e.getPointerCount()>1||a==MotionEvent.ACTION_CANCEL)cancel=true;
                float dx=e.getX()-x,dy=e.getY()-y;
                if(!cancel && (a==MotionEvent.ACTION_MOVE||a==MotionEvent.ACTION_UP)){
                    if(Math.hypot(dx,dy)>dp(4))moved=true;
                    if(moved && swipe && Math.max(Math.abs(dx),Math.abs(dy))>=dp(24)){
                        pad.direction=Math.abs(dx)>Math.abs(dy)?(dx>0?0:2):(dy>0?1:3);
                        key(new String[]{"RIGHT","DOWN","LEFT","UP"}[pad.direction]);x=e.getX();y=e.getY();
                        pad.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    }else if(moved&&!swipe&&(e.getEventTime()-last>=24||a==MotionEvent.ACTION_UP)){
                        float density=getResources().getDisplayMetrics().density;
                        float scale=(1.25f+Math.min(3.5f,(float)Math.hypot(dx,dy)/(6*density)))/density;
                        if(dx!=0||dy!=0)mouse("Move",Math.round(dx*scale),Math.round(dy*scale));
                        x=e.getX();y=e.getY();last=e.getEventTime();
                    }
                }
                if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
                    hint.setAlpha(1);v.getParent().requestDisallowInterceptTouchEvent(false);
                    if(!cancel&&!moved&&e.getEventTime()-e.getDownTime()<450)v.performClick();
                }
                return true;
            }
        });
    }
    @Override protected void onSaveInstanceState(Bundle state){
        state.putBoolean("pauseNext",pauseNext);
        super.onSaveInstanceState(state);
    }
    void playback(boolean pause){
        if(link==null||!link.ready){toast("Connect to the TV first");return;}
        key(pause?"PAUSE":"PLAY");
        pauseNext=!pause;
    }
    void powerColor(int state){
        int color=state>0?0xffff5d67:state<0?0xff4ce09a:theme.tile;
        power.setImageDrawable(icon("power",state==0?LIGHT:0xff11131c,24));
        style(power,color,48);
        String label=state>0?"Turn TV off":state<0?"Wake TV":"Checking TV";
        power.setContentDescription(label);power.setTooltipText(label);
    }
    void power(){
        if(selected==null){settings();return;}
        if(link instanceof Bridge && !link.ready && selected.ha()){connect();return;}
        if(link!=null&&!link.ready&&!link.stopped&&!(link instanceof Bridge)){toast("Checking TV connection");return;}
        if(link!=null && link.ready){
            wakeTries=0;root.removeCallbacks(retry);
            key("POWER");
            return;
        }
        final String host=ip, mac=prefs.getString("mac:"+ip,"");
        if(mac.isEmpty()){
            toast("Set the TV’s MAC address to wake it.");
            settings();return;
        }
        powerColor(0);status.setText("Sending wake signal…");
        new Thread(()->{
            try{
                Wake.send(host,mac);
                runOnUiThread(()->{
                    if(!active||!host.equals(ip)||link.ready)return;
                    wakeTries=5;root.removeCallbacks(retry);
                    status.setText("Waking TV…");
                    root.postDelayed(retry,2500);
                });
            }catch(Exception e){
                runOnUiThread(()->{if(active){toast("Could not send wake signal. Check Wi-Fi.");connect();}});
            }
        },"tv-wake").start();
    }
    void settings(){
        if(panel!=null)return;
        ((Volume)root.items.get("volume")).cancelSteps();
        dismissKeyboard();
        panel=new Settings(this);
        panel.show();
    }
    void closePanel(){
        if(panel==null)return;
        dismissKeyboard();
        shell.removeView(panel);
        panel=null;
        root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    }
    @Override public void onBackPressed(){
        if(panel!=null)panel.back();else super.onBackPressed();
    }
    void select(Profile device){
        closePanel();
        if(input!=null)input.setText("");
        wakeTries=0;pauseNext=true;
        selected=device;
        Profile.store(prefs,devices,device);
        render();connect();
        if(selected==null)settings();
    }
    void connect(){
        root.removeCallbacks(retry);
        powerColor(0);
        int current=++generation;if(link!=null)link.close();
        link=null;
        if(selected==null){status.setText("No TV selected");return;}
        status.setText("Connecting…");
        Session.Status report=s->runOnUiThread(()->{
            if(generation!=current)return;
            if(link.ready){wakeTries=0;root.removeCallbacks(retry);}
            if(link.stopped && wakeTries>0 && s.startsWith("TV unavailable")){
                wakeTries--;
                root.postDelayed(retry,3000);
                status.setText("Waking TV…");
            }else status.setText(s.startsWith("Connected")?"●  "+selected.kind.label+" connected":s);
            powerColor(link.ready?(link.off?-1:1):(link.stopped&&wakeTries==0||link instanceof Bridge&&!selected.ha())?-1:0);
            status.setTextColor(link.ready ? MINT : MUTED);
        });
        link=selected.pointer()?new Link(prefs,ip,report):new Bridge(selected,prefs,report);
        link.start();
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        int code=e.getKeyCode();
        if(link!=null && link.ready && (code==KeyEvent.KEYCODE_VOLUME_UP||code==KeyEvent.KEYCODE_VOLUME_DOWN)){
            if(e.getAction()==KeyEvent.ACTION_DOWN && e.getRepeatCount()%3==0)
                key(code==KeyEvent.KEYCODE_VOLUME_UP?"VOLUP":"VOLDOWN");
            return true;
        }
        return super.dispatchKeyEvent(e);
    }
    @Override public void onDestroy(){
        if(panel!=null)panel.cancel();
        super.onDestroy();
    }
    @Override public void onStart(){super.onStart();active=true;connect();}
    @Override public void onStop(){
        active=false;wakeTries=0;root.removeCallbacks(retry);
        ((Volume)root.items.get("volume")).cancelSteps();
        generation++;if(link!=null)link.close();super.onStop();
    }
    static JSONObject obj(Object... items){
        JSONObject o=new JSONObject();
        try{for(int i=0;i<items.length;i+=2)o.put((String)items[i],items[i+1]);}
        catch(JSONException e){throw new IllegalArgumentException(e);}
        return o;
    }
    boolean connected(){
        if(selected==null){settings();return false;}
        if(link==null||link.stopped){connect();toast("Reconnecting. Retry when connected.");return false;}
        return link.ready;
    }
    void key(String code){if(connected())link.key(code);}
    void mouse(String cmd,int x,int y){if(connected())link.mouse(cmd,x,y);}
    void dismissKeyboard(){
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);
        root.requestFocus();
    }
    void type(){
        String s=input.getText().toString();
        if(s.isEmpty()){toast("Enter text first");return;}
        if(!connected())return;
        link.type(s);
        dismissKeyboard();
    }
    void open(){
        String s=input.getText().toString().trim();
        if(s.isEmpty())s="https://www.google.com/";
        else if(!s.matches("(?i)https?://.+")){
            if(s.contains(".")&&!s.matches(".*\\s.*")&&!s.contains("://"))s="https://"+s;
            else s="https://www.google.com/search?q="+Uri.encode(s);
        }
        if(!connected())return;
        link.open(s);
        dismissKeyboard();
    }
}
