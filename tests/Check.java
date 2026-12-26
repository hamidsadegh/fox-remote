package local.fox.qremote;
import java.util.*;
class Check {
 static void check(int w,int h,boolean full){
    Map<String,int[]> all=new Geometry(w,h).boxes;
    if(full && all.size()!=14)throw new AssertionError(w+"x"+h+" "+all.keySet());
    if(full){
        int[] pad=all.get("pad"),mode=all.get("mode");
        if(pad[2]<Math.min(w-32,w>h?950:580) || mode[0]<pad[0] || mode[1]<pad[1]
            || mode[0]+mode[2]>pad[0]+pad[2] || mode[1]+mode[3]>pad[1]+pad[3])
            throw new AssertionError("Touchpad layout "+w+"x"+h);
    }
    if(!all.keySet().containsAll(Arrays.asList("input","open","send")))throw new AssertionError("Keyboard");
    List<int[]> hits=new ArrayList<>();
    for(String name:all.keySet()){
      int[] b=all.get(name);
      int x=b[0],y=b[1],r=x+b[2],d=y+b[3];
      if(r>w||d>h||x<0||y<0||r<=x||d<=y)throw new AssertionError(name+" "+w+"x"+h);
      if(full && Math.min(b[2],b[3])<48)throw new AssertionError(name+" "+w+"x"+h+" "+Arrays.toString(b));
      for(int[] a:hits)if(x<a[0]+a[2]&&r>a[0]&&y<a[1]+a[3]&&d>a[1])throw new AssertionError("Overlap "+name+" "+w+"x"+h);
      if(!name.equals("pad"))hits.add(b);
    }
 }
 public static void main(String[] args){
    Tuner tuner=new Tuner();
    tuner.start(100,0);
    if(tuner.move(95,50)!=0||tuner.move(92,100)!=1||tuner.move(92,110)!=0||tuner.move(100,200)!=-1)
        throw new AssertionError("Volume direction or jitter");
    tuner.start(100,0);
    if(tuner.move(68,30)!=8||tuner.move(68,31)!=0||tuner.move(84,46)!=-4)
        throw new AssertionError("Fast travel, release or change of direction");
    if(!Network.brand("HTTP/1.1 200 OK\r\nSERVER: Samsung SmartTV").equals("Samsung")||
       !Network.brand("HTTP/1.1 200 OK\r\nSERVER: BRAVIA").equals("Sony")||
       !Network.brand("HTTP/1.1 200 OK\r\nSERVER: WebOS").equals("LG")||
       !Network.brand("HTTP/1.1 200 OK\r\nSERVER: Samsung printer").isEmpty())
        throw new AssertionError("Discovery filtering");
    for(String invalid:new String[]{"http://example.org","http://10.1.1.1@example.org","http://127.0.0.1",
            "http://192.168.01.01","http://172.32.0.1","http://10.0.0.300","https://user@example.com","https://example.com/api?token"})
        try{Network.server(invalid);throw new AssertionError("Accepted "+invalid);}catch(IllegalArgumentException expected){}
    if(!Network.server("http://192.168.1.8:8123/").equals("http://192.168.1.8:8123")||
       !Network.server("https://example.org/").equals("https://example.org"))throw new AssertionError();
    if(!Commands.android("ENTER").equals("DPAD_CENTER")||!Commands.sony("ENTER").equals("confirm")
            ||!Commands.android("UP").equals("DPAD_UP")||!Commands.lg("RETURN").equals("BACK"))
        throw new AssertionError("Remote key mapping");
    String mac="10:20:30:aB:cd:EF";
    byte[] data=Wake.packet(mac);
    if(data.length!=102 || !Wake.normalize("00:00:00:00:00:00").equals(""))throw new AssertionError();
    for(int i=0;i<102;i++)if((data[i]&255)!=(i<6?255:new int[]{16,32,48,171,205,239}[i%6]))throw new AssertionError();
    for(int w=320;w<=900;w+=5)for(int h=72;h<=960;h+=3)
        check(w,h,h>=462 || w>=530&&h>=270);
    for(Map.Entry<String,int[]> e:new Geometry(390,768).boxes.entrySet())
        System.out.println(e.getKey()+" "+Arrays.toString(e.getValue()));
 }
}
