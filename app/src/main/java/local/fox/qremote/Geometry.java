package local.fox.qremote;

import java.util.LinkedHashMap;
import java.util.Map;

/** Android system bar and keyboard insets have already been subtracted. */
final class Geometry {
    final Map<String,int[]> boxes=new LinkedHashMap<>();
    private void box(String id,int x,int y,int w,int h){
        boxes.put(id,new int[]{x,y,w,h});
    }
    Geometry(int width,int height){
        boolean wide=width>=530 && width>height;
        int edge=height<330?5:width<360?10:16;
        int gap=height<510?6:12;
        int w=Math.min(width-edge*2,wide?950:580);
        int x=(width-w)/2,y=edge,bottom=height-edge,h=bottom-y;
        int field=Math.min(56,Math.max(48,h/12));
        boolean split=wide&&h>=242;
        int bar=split?Math.min(420,w-245):w;
        int action=Math.min(72,Math.max(48,(bar-132)/2));
        int end=x+w;
        int inputY=split?y:bottom-field;
        box("input",end-bar,inputY,bar-action*2-12,field);
        box("open",end-action*2-6,inputY,action,field);
        box("send",end-action,inputY,action,field);
        if(!split)bottom-=field+gap;
        if(split||h>=360){
            int head=split?w-bar-gap:w;
            box("device",x,y,head-102,field);
            box("settings",x+head-100,y+(field-48)/2,48,48);
            box("power",x+head-48,y+(field-48)/2,48,48);
            y+=field+gap;
        }
        int available=bottom-y;
        boolean flat=split||available<244;
        int controls=flat?Math.min(84,Math.max(48,available-118)):
            Math.min(154,Math.max(112,h/5));
        if(available>=controls+gap+106){
            keys(x,bottom-controls,w,controls,flat);
            bottom-=controls+gap;
        }else if(available>=48 && available<106){
            keys(x,bottom-48,w,48,true);
            return;
        }
        if(bottom-y<106)return;
        box("pad",x,y,w,bottom-y);
        int toggle=Math.min(226,w-16);
        box("mode",x+(w-toggle)/2,y+7,toggle,48);
    }

    private void keys(int x,int y,int w,int h,boolean flat){
        if(flat){
            int step=w/6, size=Math.min(Math.min(h,step-2),64);
            String[] ids={"back","home","ok","media","mute","volume"};
            for(int i=0;i<6;i++){
                int hh=i==5?h:size;
                box(ids[i],x+i*step+(step-size)/2,y+(h-hh)/2,size,hh);
            }
            return;
        }
        int volume=Math.min(76,w/5);
        int span=w-volume-10;
        int ok=Math.min(102,span/3);
        int size=Math.min((h-8)/2,(span-ok)/2-8);
        int mid=x+span/2;
        int l=x+((span-ok)/2-size)/2;
        int r=x+span-(l-x)-size;
        box("back",l,y,size,size);
        box("home",l,y+h-size,size,size);
        box("ok",mid-ok/2,y+(h-ok)/2,ok,ok);
        box("media",r,y,size,size);
        box("mute",r,y+h-size,size,size);
        box("volume",x+w-volume,y,volume,h);
    }
}
