package local.fox.qremote;

import android.content.*;
import android.net.nsd.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

final class Settings extends ScrollView {
    private final Main a;
    private LinearLayout body;
    private int page,epoch;
    private boolean scanning;
    private final List<String[]> found=new ArrayList<>();
    private boolean scanned;
    private String discoveryMessage="Searching your network…";

    Settings(Main host){
        super(host);a=host;
        setFillViewport(true);setClickable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setVerticalScrollBarEnabled(false);
    }
    void show(){
        a.root.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        a.shell.addView(this,new FrameLayout.LayoutParams(-1,-1));
        main();
    }
    private NsdManager.DiscoveryListener listener;
    private void stopDiscovery(){
        if(listener==null)return;
        try{a.getSystemService(NsdManager.class).stopServiceDiscovery(listener);}
        catch(RuntimeException ignored){}
        listener=null;
    }
    void cancel(){epoch++;stopDiscovery();}
    void back(){if(page==0)a.closePanel();else main();}
    @Override protected void onDetachedFromWindow(){cancel();super.onDetachedFromWindow();}
    private int dp(int n){return a.dp(n);}
    private void begin(String title,int page){
        this.page=page;epoch++;
        removeAllViews();
        setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a.theme.top,a.BG,a.theme.base}));
        body=new LinearLayout(a);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18),dp(10),dp(18),dp(30));body.setFocusableInTouchMode(true);
        addView(body,new ScrollView.LayoutParams(-1,-2));
        LinearLayout row=row();
        TextView heading=a.label(title,23,a.LIGHT);heading.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        row.addView(heading,new LinearLayout.LayoutParams(0,dp(54),1));
        TextView done=tile(page==0?"Done":"Back",this::back);
        row.addView(done,dp(82),dp(48));
        body.requestFocus();scrollTo(0,0);
        if(a.panel==this)((android.view.inputmethod.InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(getWindowToken(),0);
    }
    private LinearLayout row(){
        LinearLayout r=new LinearLayout(a);r.setGravity(Gravity.CENTER_VERTICAL);append(r,-2);return r;
    }
    private void append(View v,int h){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,h<0?-2:dp(h));
        lp.setMargins(0,dp(4),0,dp(4));body.addView(v,lp);
    }
    private TextView copy(String text,int color,int size){
        TextView v=new TextView(a);v.setTextColor(color);v.setTextSize(size);v.setText(text);
        v.setLineSpacing(dp(2),1);v.setPadding(dp(5),dp(5),dp(5),dp(5));append(v,-2);return v;
    }
    private void note(String text){copy(text,a.MUTED,14);}
    private void section(String text){
        TextView t=copy(text,a.MINT,13);t.setTypeface(Typeface.DEFAULT_BOLD);t.setLetterSpacing(.08f);
        t.setPadding(dp(4),dp(14),0,dp(2));
    }
    private TextView tile(String label,Runnable task){
        TextView t=a.label(label,15,a.LIGHT);a.style(t,a.PANEL,17);
        t.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);task.run();});
        return t;
    }
    private void primary(String text,Runnable task){
        TextView t=tile(text,task);a.style(t,a.MINT,18);t.setTextColor(a.BG);append(t,52);
    }
    private void item(String title,String detail,Runnable task){
        LinearLayout card=new LinearLayout(a);card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16),dp(11),dp(16),dp(11));a.style(card,a.PANEL,18);
        TextView name=a.label(title,16,a.LIGHT),desc=a.label(detail,13,a.MUTED);
        for(TextView t:new TextView[]{name,desc})t.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        card.addView(name,-1,dp(24));card.addView(desc,-1,dp(21));
        card.setOnClickListener(v->task.run());append(card,-2);
    }
    private EditText field(String hint,String initial,boolean secret){
        EditText f=new EditText(a);f.setSingleLine();f.setTextSize(15);f.setHint(hint);
        f.setTextColor(a.LIGHT);f.setHintTextColor(a.MUTED);
        f.setInputType(InputType.TYPE_CLASS_TEXT|(secret?InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        f.setSaveEnabled(false);f.setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO);
        f.setText(initial);f.setPadding(dp(14),0,dp(14),0);f.setBackground(a.shape(a.theme.tile,16));append(f,54);return f;
    }
    private void main(){
        begin("Settings",0);
        section("APPEARANCE");
        LinearLayout themes=row();
        for(Palette p:Palette.values()){
            TextView t=tile((p==a.theme?"✓  ":"")+p.name,()->{
                if(p==a.theme)return;
                a.prefs.edit().putString("theme",p.name()).apply();
                a.theme=p;a.render();a.root.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
                main();
            });
            GradientDrawable bg=a.shape(p.tile,17);
            bg.setStroke(dp(p==a.theme?2:1),p==a.theme?p.accent:p.line);
            t.setBackground(bg);t.setTextColor(p.accent);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(55),1);
            lp.setMargins(dp(2),0,dp(2),0);themes.addView(t,lp);
        }
        section("YOUR TVS");
        for(Profile p:a.devices){
            LinearLayout r=row();
            LinearLayout tile=new LinearLayout(a);tile.setOrientation(LinearLayout.VERTICAL);
            a.style(tile,a.PANEL,17);tile.setPadding(dp(12),dp(8),dp(12),dp(8));
            TextView t=a.label((p==a.selected?"●  ":"")+p.name,16,p==a.selected?a.MINT:a.LIGHT);
            TextView detail=a.label(p.kind.label+(p.ha()?"  ·  Home Assistant":"  ·  "+p.host),12,a.MUTED);
            for(TextView v:new TextView[]{t,detail})v.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            tile.addView(t,-1,dp(24));tile.addView(detail,-1,dp(19));
            tile.setOnClickListener(v->a.select(p));r.addView(tile,new LinearLayout.LayoutParams(0,dp(59),1));
            TextView edit=tile("Edit",()->edit(p));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(66),dp(52));
            lp.leftMargin=dp(6);r.addView(edit,lp);
        }
        if(a.devices.isEmpty())note("Choose a device below to start.");
        section("ADD A TV");
        item("Home Assistant","Import TVs and remotes from your server",this::homeAssistant);
        item("Add by IP address","Samsung Tizen or Sony BRAVIA",()->direct(null,"",""));
        section("NEARBY");
        for(String[] pair:found){
            String brand=pair[0],ip=pair[1];
            boolean via=brand.equals("LG")||brand.equals("Android TV");
            item(brand+"  ·  "+ip,via?"Choose its Home Assistant entity":"Review and add",
                ()->{if(via)homeAssistant();else direct(null,brand,ip);});
        }
        if(!scanned&&!scanning)scan();
        note(discoveryMessage);
        if(!scanning)append(tile("Search again",()->{found.clear();scanned=false;main();}),48);
        try {
            String version = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName;
            note("Fox Remote  ·  " + version);
        } catch (android.content.pm.PackageManager.NameNotFoundException ignored) {}
    }
    private void scan(){
        scanning=true;discoveryMessage="Searching your network…";
        listener=new NsdManager.DiscoveryListener(){
            public void onServiceFound(NsdServiceInfo info){
                String name=info.getServiceName();
                a.runOnUiThread(()->{
                    if(listener!=this||name==null||found.size()>=64)return;
                    for(String[] pair:found)if(pair[1].equals(name))return;
                    found.add(new String[]{"Android TV",name});
                });
            }
            public void onDiscoveryStarted(String type){}
            public void onDiscoveryStopped(String type){}
            public void onServiceLost(NsdServiceInfo info){}
            public void onStartDiscoveryFailed(String type,int code){}
            public void onStopDiscoveryFailed(String type,int code){}
        };
        try{a.getSystemService(NsdManager.class).discoverServices("_androidtvremote2._tcp",NsdManager.PROTOCOL_DNS_SD,listener);}
        catch(RuntimeException ignored){listener=null;}
        new Thread(()->{
            String result="No new TVs found. Check Wi-Fi or add a TV manually.";
            try{
                Network.discover((brand,ip)->a.runOnUiThread(()->{
                    if(a.panel!=this||found.size()>=64)return;
                    for(Profile p:a.devices)if(!p.ha()&&p.host.equals(ip))return;
                    found.add(new String[]{brand,ip});
                }));
            }catch(Exception e){result="Discovery unavailable. Add your TV by IP address.";}
            final String last=result;
            a.runOnUiThread(()->{
                if(a.panel!=this)return;
                stopDiscovery();scanning=false;scanned=true;discoveryMessage=found.isEmpty()?last:"Search complete";
                if(page==0){
                    int y=getScrollY();main();post(()->scrollTo(0,y));
                }
            });
        },"discovery").start();
    }
    private void edit(Profile p){
        if(!p.ha()){direct(p,p.kind==Profile.Kind.SONY?"Sony":"Samsung",p.host);return;}
        begin("Edit TV",1);note(p.detail());
        EditText name=field("Display name",p.name,false);
        primary("Save",()->save(p,new Profile(value(name),p.host,p.kind,p.entity)));
        item("Reconnect Home Assistant","Update the server or access token",this::homeAssistant);
        remove(p);
    }
    private void remove(Profile p){
        TextView forget=tile("Forget TV",()->{
            begin("Forget TV?",1);note("Remove "+p.name+" and its saved credentials from this phone?");
            primary("Forget "+p.name,()->{
                a.devices.remove(p);
                SharedPreferences.Editor e=a.prefs.edit().remove("auth:"+p.id());
                if(p.pointer())e.remove("pin:"+p.host).remove("token:"+p.host);
                if(!p.ha())e.remove("mac:"+p.host);
                e.apply();
                a.select(p!=a.selected?a.selected:a.devices.isEmpty()?null:a.devices.get(0));
            });
        });forget.setTextColor(0xffff9189);append(forget,48);
    }
    private String value(EditText v){return v.getText().toString().trim();}
    private void save(Profile old,Profile p){
        if(old!=null&&!old.id().equals(p.id())){
            a.prefs.edit().remove("auth:"+old.id()).apply();
            a.devices.remove(old);
        }
        a.devices.removeIf(v->v.id().equals(p.id()));a.devices.add(p);a.select(p);
    }
    private void direct(Profile old,String brand,String address){
        begin(old==null?"Add TV":"Edit TV",1);
        if(brand.isEmpty()){
            item("Samsung Tizen","Pair with Allow on the TV",()->direct(null,"Samsung",address));
            item("Sony BRAVIA","IP control with a pre-shared key",()->direct(null,"Sony",address));return;
        }
        Profile.Kind kind=brand.equals("Sony")?Profile.Kind.SONY:Profile.Kind.SAMSUNG;
        section(kind.label.toUpperCase(Locale.ROOT));
        EditText name=field("Display name",old==null?brand+" TV":old.name,false);
        EditText ip=field("TV IPv4 address",address,false);
        section("WAKE-ON-LAN");
        EditText mac=field("MAC address (optional)",a.prefs.getString("mac:"+address,""),false);
        if(kind==Profile.Kind.SONY)note("Enable IP control on your TV. Sony sends the pre-shared key over local HTTP. Use a trusted network.");
        EditText key=kind==Profile.Kind.SONY?field(old==null?"TV pre-shared key":"Leave blank to keep key","",true):null;
        primary("Save and connect",()->{
            String host=value(ip),normalized=Wake.normalize(value(mac));
            if(!Network.local(host)){ip.setError("Use a private IPv4 address");return;}
            if(!value(mac).isEmpty()&&normalized.isEmpty()){mac.setError("Check MAC address");return;}
            Profile p=new Profile(value(name),host,kind,"");
            if(key!=null){
                if(value(key).isEmpty()&&!a.prefs.contains("auth:"+p.id())){key.setError("Enter your TV key");return;}
                try{if(!value(key).isEmpty())Vault.put(a.prefs,p.id(),value(key));}
                catch(Exception ex){key.setError("Could not save key securely");return;}
            }
            SharedPreferences.Editor editor=a.prefs.edit();
            if(normalized.isEmpty())editor.remove("mac:"+host);else editor.putString("mac:"+host,normalized);
            editor.apply();save(old,p);
        });
        if(old!=null){
            if(old.pointer())append(tile("Reset pairing",()->{
                a.prefs.edit().remove("pin:"+old.host).remove("token:"+old.host).apply();a.select(old);
            }),48);
            remove(old);
        }
    }
    private void homeAssistant(){
        begin("Home Assistant",2);
        note("Connect to your server to choose a media player or remote. Use your profile’s Security tab to create a long-lived access token.");
        EditText url=field("https://home.example.org",a.prefs.getString("ha_url",""),false);
        EditText token=field("Access token","",true);
        note("HTTPS is recommended. A private HTTP address sends your token without encryption.");
        TextView state=copy("",a.MINT,14);
        if(!value(url).isEmpty())token.setHint("Blank uses saved token for this server");
        primary("Find entities",()->{
            String host;
            try{host=Network.server(value(url));}
            catch(IllegalArgumentException ex){url.setError("Use https://host or http://private-ip:8123");return;}
            String typed=value(token);
            String reuse=null;
            for(Profile p:a.devices)if(p.ha()&&p.host.equals(host))reuse=p.id();
            if(typed.isEmpty()&&reuse==null){token.setError("Enter a token");return;}
            if(typed.contains("\n")||typed.contains("\r")){token.setError("Check token");return;}
            final String saved=reuse;
            int request=++epoch;
            state.setText("Reading devices…");
            new Thread(()->{
                try{
                    String secret=typed.isEmpty()?Vault.get(a.prefs,saved):typed;
                    if(secret.isEmpty())throw new Network.Error("Enter a token");
                    JSONArray all=new JSONArray(Network.request(host+"/api/states",secret,false,null));
                    TreeMap<String,String> entities=new TreeMap<>();
                    for(int i=0;i<all.length();i++){
                        JSONObject entry=all.getJSONObject(i);
                        String id=entry.optString("entity_id");
                        if(!id.matches("(media_player|remote)[.][a-z0-9_]+"))continue;
                        JSONObject attr=entry.optJSONObject("attributes");
                        entities.put(id,attr==null?id:attr.optString("friendly_name",id));
                    }
                    a.runOnUiThread(()->{
                        if(a.panel!=this||epoch!=request)return;
                        if(entities.isEmpty()){state.setText("No remote or media player entities found.");return;}
                        chooseEntity(host,secret,entities);
                    });
                }catch(Exception e){
                    a.runOnUiThread(()->{
                        if(epoch==request)state.setText(e instanceof Network.Error?e.getMessage():"Check server address, certificate and token.");
                    });
                }
            },"ha-import").start();
        });
    }
    private void chooseEntity(String host,String token,Map<String,String> entities){
        begin("Choose a device",3);
        note("For Android TV or Samsung, use a remote entity. For LG webOS, choose its media player.");
        EditText filter=field("Filter devices","",false);
        Map<View,String> rows=new HashMap<>();
        for(Map.Entry<String,String> e:entities.entrySet()){
            String id=e.getKey(),name=e.getValue();
            item(name,id,()->{
                begin("Control profile",4);
                note(name+"  ·  "+id);
                if(id.startsWith("remote.")){
                    item("Android / Google TV","Swipe, keyboard and app links",()->importDevice(host,token,id,name,Profile.Kind.ANDROID));
                    item("Samsung TV","Samsung remote key commands",()->importDevice(host,token,id,name,Profile.Kind.HA_SAMSUNG));
                }else{
                    item("LG webOS","WebOS buttons, keyboard and browser",()->importDevice(host,token,id,name,Profile.Kind.LG));
                    item("Media player","Power, playback, volume and mute",()->importDevice(host,token,id,name,Profile.Kind.PLAYER));
                }
                append(tile("Choose another device",()->chooseEntity(host,token,entities)),48);
            });
            rows.put(body.getChildAt(body.getChildCount()-1),(name+" "+id).toLowerCase(Locale.ROOT));
        }
        filter.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable s){
                String query=s.toString().toLowerCase(Locale.ROOT);
                for(Map.Entry<View,String> r:rows.entrySet())r.getKey().setVisibility(r.getValue().contains(query)?VISIBLE:GONE);
            }
        });
    }
    private void importDevice(String host,String token,String id,String name,Profile.Kind kind){
        Profile p=new Profile(name,host,kind,id);
        try{
            Vault.put(a.prefs,p.id(),token);
        }catch(Exception ex){a.toast("Could not save credentials securely");return;}
        a.prefs.edit().putString("ha_url",host).apply();
        save(null,p);
    }
}
