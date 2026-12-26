package local.fox.qremote;

import android.content.SharedPreferences;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;
import static local.fox.qremote.Main.obj;

final class Bridge extends Session {
    final Profile p;
    final Status status;
    final SharedPreferences prefs;
    private String secret;
    private final Map<String,String> ir=new HashMap<>();
    private final ScheduledThreadPoolExecutor worker=new ScheduledThreadPoolExecutor(1);
    volatile boolean muted,playing;

    Bridge(Profile profile,SharedPreferences prefs,Status status){
        this.p=profile;this.prefs=prefs;this.status=status;
    }
    private interface Job{void run() throws Exception;}
    private void run(Job job,boolean connecting){
        if(stopped)return;
        try{
            job.run();
        }catch(Exception e){
            if(stopped)return;
            if(connecting)ready=false;
            String message=e instanceof Network.Error?e.getMessage():connecting?"Unavailable · retry in settings":"Command unavailable";
            status.show(message);
        }
    }
    private void submit(Job job){
        if(!ready||stopped||worker.getQueue().size()>=9)return;
        try{worker.execute(()->run(job,false));}catch(RejectedExecutionException ignored){}
    }
    @Override void start(){
        worker.scheduleWithFixedDelay(()->run(()->{
            if(secret==null)secret=Vault.get(prefs,p.id());
            if(p.ha()){
                JSONObject state=new JSONObject(Network.request(p.host+"/api/states/"+p.entity,secret,false,null));
                String value=state.getString("state");
                if(value.equals("unavailable")||value.equals("unknown"))throw new Network.Error("Unavailable in Home Assistant");
                off=value.equals("off")||value.equals("standby");playing=value.equals("playing");
                muted=state.getJSONObject("attributes").optBoolean("is_volume_muted");
            }else{
                off="standby".equals(rpc("system","getPowerStatus",new JSONArray()).getJSONObject(0).getString("status"));
                if(!off&&ir.isEmpty()){
                    JSONArray buttons=rpc("system","getRemoteControllerInfo",new JSONArray()).getJSONArray(1);
                    for(int i=0;i<buttons.length();i++){
                        JSONObject b=buttons.getJSONObject(i);
                        ir.put(b.getString("name").toLowerCase(Locale.ROOT),b.getString("value"));
                    }
                }
            }
            if(!stopped){ready=true;status.show(off?"Standby":"Connected");}
        },true),0,12,TimeUnit.SECONDS);
    }
    @Override void close(){stopped=true;ready=false;worker.shutdownNow();}
    private JSONArray rpc(String service,String method,JSONArray args)throws Exception{
        String body=obj("id",1,"method",method,"params",args,"version","1.0").toString();
        JSONObject response=new JSONObject(Network.request("http://"+p.host+"/sony/"+service,secret,true,body));
        if(response.has("error"))throw new Network.Error("TV rejected "+method);
        return response.getJSONArray("result");
    }
    private void sonyKey(String key)throws Exception{
        if(key.equals("POWER")){
            rpc("system","setPowerStatus",new JSONArray().put(obj("status",off)));
            return;
        }
        String k=Commands.sony(key);
        String code=ir.get(k);
        if(code==null)code=ir.get("dpad"+k);
        if(code==null&&key.equals("ENTER"))code=ir.get("enter");
        if(code==null||!code.matches("[A-Za-z0-9+/=]+"))throw new Network.Error("Key unavailable on this TV");
        String xml="<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\"><s:Body>"+
            "<u:X_SendIRCC xmlns:u=\"urn:schemas-sony-com:service:IRCC:1\"><IRCCCode>"+code+"</IRCCCode></u:X_SendIRCC></s:Body></s:Envelope>";
        Network.request("http://"+p.host+"/sony/ircc",secret,true,xml);
    }
    private void service(String path,JSONObject data)throws Exception{
        if(stopped)return;
        data.put("entity_id",p.entity);
        Network.request(p.host+"/api/services/"+path,secret,false,data.toString());
    }
    @Override void key(String k){
        submit(()->{
            if(!p.ha())sonyKey(k);
            else if(k.equals("POWER"))service(p.entity.split("[.]")[0]+(off?"/turn_on":"/turn_off"),obj());
            else if(p.kind==Profile.Kind.ANDROID)service("remote/send_command",obj("command",Commands.android(k)));
            else if(p.kind==Profile.Kind.HA_SAMSUNG)service("remote/send_command",obj("command","KEY_"+k));
            else if(p.kind==Profile.Kind.LG)service("webostv/button",obj("button",Commands.lg(k)));
            else switch(k){
                case "VOLUP":service("media_player/volume_up",obj());break;
                case "VOLDOWN":service("media_player/volume_down",obj());break;
                case "MUTE":service("media_player/volume_mute",obj("is_volume_muted",!muted));muted=!muted;break;
                case "PLAY":case "PAUSE":service("media_player/media_"+k.toLowerCase(Locale.ROOT),obj());playing=k.equals("PLAY");break;
                default:throw new Network.Error("This entity has no navigation keys");
            }
            if(k.equals("POWER")){off=!off;status.show(off?"Standby":"Connected");}
        });
    }
    @Override void type(String s){
        submit(()->{
            if(p.kind==Profile.Kind.ANDROID)service("remote/send_command",obj("command","text:"+s));
            else if(p.kind==Profile.Kind.LG)service("webostv/command",obj("command","com.webos.service.ime/insertText",
                "payload",obj("text",s,"replace",false)));
            else if(!p.ha())rpc("appControl","setTextForm",new JSONArray().put(s));
        });
    }
    @Override void open(String url){
        submit(()->{
            if(p.kind==Profile.Kind.LG)service("webostv/command",obj("command","system.launcher/open","payload",obj("target",url)));
            else if(p.kind==Profile.Kind.ANDROID)service("remote/turn_on",obj("activity",url));
        });
    }
}
