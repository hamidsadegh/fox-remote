package local.fox.qremote;

import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

final class Profile {
    enum Kind {
        SAMSUNG("Samsung Tizen"), SONY("Sony BRAVIA"), ANDROID("Android / Google TV"),
        LG("LG webOS"), HA_SAMSUNG("Samsung TV"), PLAYER("Media player");
        final String label;
        Kind(String s){label=s;}
    }
    final String name,host,entity;
    final Kind kind;
    Profile(String name,String host,Kind kind,String entity){
        this.name=name.trim().isEmpty()?kind.label:name.trim();
        this.host=host;this.kind=kind;this.entity=entity;
    }
    String id(){return kind.name()+"|"+host+"|"+entity;}
    boolean ha(){return kind!=Kind.SAMSUNG&&kind!=Kind.SONY;}
    boolean pointer(){return kind==Kind.SAMSUNG;}
    boolean keyboard(){return kind!=Kind.PLAYER&&kind!=Kind.HA_SAMSUNG;}
    boolean browser(){return pointer()||kind==Kind.LG||kind==Kind.ANDROID;}
    String detail(){return kind.label+"  ·  "+(ha()?entity:host);}
    static List<Profile> saved(SharedPreferences prefs){
        List<Profile> result=new ArrayList<>();
        try{
            JSONArray list=new JSONArray(prefs.getString("devices","[]"));
            for(int i=0;i<list.length();i++){
                JSONObject p=list.getJSONObject(i);
                result.add(new Profile(p.getString("name"),p.getString("host"),
                        Kind.valueOf(p.getString("kind")),p.optString("entity")));
            }
        }catch(JSONException|IllegalArgumentException ignored){}
        // A pre-profile install may only have a pairing pin for its original TV.
        if (result.isEmpty() && !prefs.contains("devices")) {
            String address = prefs.getString("ip", "");
            if (Network.local(address)) {
                result.add(new Profile("Samsung TV", address, Kind.SAMSUNG, ""));
            } else {
                for (String key : prefs.getAll().keySet()) {
                    if (key.startsWith("pin:") && Network.local(key.substring(4))) {
                        result.add(new Profile("Samsung TV", key.substring(4), Kind.SAMSUNG, ""));
                    }
                }
            }
        }
        return result;
    }
    static void store(SharedPreferences prefs,List<Profile> list,Profile selected){
        JSONArray a=new JSONArray();
        for(Profile p:list)a.put(Main.obj("name",p.name,"host",p.host,"kind",p.kind.name(),"entity",p.entity));
        prefs.edit().putString("devices",a.toString()).putString("active",selected==null?"":selected.id()).apply();
    }
}
