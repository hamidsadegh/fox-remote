package local.fox.qremote;

import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Base64;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.concurrent.*;
import javax.net.ssl.*;
import static java.nio.charset.StandardCharsets.UTF_8;

// One connection per foreground session. Only the writer thread sends frames.
final class Link extends Session {

    final SharedPreferences prefs;
    final String ip;
    final Status status;
    final SecureRandom rng = new SecureRandom();
    final ExecutorService writer = Executors.newSingleThreadExecutor();
    volatile Socket socket;

    OutputStream out;

    Link(SharedPreferences p, String host, Status s) {
        prefs=p; ip=host; status=s;
    }
    void close() {
        stopped=true; ready=false;
        writer.shutdownNow();
        Socket old=socket;
        if(old!=null&&!old.isClosed())new Thread(()->{
            try{old.close();}catch(IOException ignored){}
        },"tv-close").start();
    }
    void key(String code){
        send(Main.obj("method","ms.remote.control","params",Main.obj("Cmd","Click","DataOfCmd","KEY_"+code,
            "Option","false","TypeOfRemote","SendRemoteKey")));
    }
    void mouse(String action,int x,int y){
        send(Main.obj("method","ms.remote.control","params",Main.obj("Cmd",action,"Position",
            Main.obj("x",x,"y",y,"Time","0"),"TypeOfRemote","ProcessMouseDevice")));
    }
    void type(String text){
        send(Main.obj("method","ms.channel.emit","params",Main.obj("event","custom.remote.textReceived","to","broadcast")));
        send(Main.obj("method","ms.remote.control","params",Main.obj("Cmd",b64(text.getBytes(UTF_8)),
             "DataOfCmd","base64","TypeOfRemote","SendInputString")));
    }
    void open(String url){
        send(Main.obj("method","ms.channel.emit","params",Main.obj("event","ed.apps.launch","to","host",
            "data",Main.obj("appId","org.tizen.browser","action_type","NATIVE_LAUNCH","metaTag",url))));
    }
    void send(JSONObject packet) {
        if(!ready || stopped)return;
        try { writer.execute(()->{
            try { if(ready) frame(1,packet.toString().getBytes(UTF_8)); }
            catch(IOException e){ close(); status.show("Disconnected · tap to retry"); }
        }); } catch(RejectedExecutionException ignored) { /* closed between check and enqueue */ }
    }
    static String b64(byte[] data){return Base64.encodeToString(data,Base64.NO_WRAP);}
    static String line(InputStream in) throws IOException {
        StringBuilder s=new StringBuilder();
        while(s.length()<8192){
            int c=in.read();
            if(c<0)throw new EOFException();
            if(c==10)return s.toString().trim();
            if(c!=13)s.append((char)c);
        }
        throw new IOException("Header too long");
    }
    void learnMac(SSLContext ctx,String key){
        if(prefs.contains("mac:"+ip))return;
        new Thread(()->{
            HttpsURLConnection http=null;
            try{
                http=(HttpsURLConnection)new URL("https://"+ip+":8002/api/v2/").openConnection(Proxy.NO_PROXY);
                http.setInstanceFollowRedirects(false);
                http.setSSLSocketFactory(ctx.getSocketFactory());
                http.setHostnameVerifier((host,session)->{
                    try{return ip.equals(host)&&key.equals(b64(session.getPeerCertificates()[0].getPublicKey().getEncoded()));}
                    catch(SSLException e){return false;}
                });
                http.setConnectTimeout(2500);http.setReadTimeout(3000);
                if(http.getResponseCode()!=200 || !key.equals(b64(http.getServerCertificates()[0].getPublicKey().getEncoded())))return;
                ByteArrayOutputStream data=new ByteArrayOutputStream();
                try(InputStream in=http.getInputStream()){
                    byte[] buf=new byte[4096];
                    for(int n;(n=in.read(buf))!=-1;){
                        if(data.size()+n>65536)return;
                        data.write(buf,0,n);
                    }
                }
                JSONObject dev=new JSONObject(data.toString("UTF-8")).getJSONObject("device");
                boolean wifi="wireless".equalsIgnoreCase(dev.optString("networkType"));
                String mac=Wake.normalize(dev.optString(wifi?"wifiMac":"wiredMac"));
                if(!stopped&&!mac.isEmpty()&&!prefs.contains("mac:"+ip))
                    prefs.edit().putString("mac:"+ip,mac).apply();
            }catch(Exception ignored){ /* Manual MAC entry remains available. */ }
            finally{if(http!=null)http.disconnect();}
        },"tv-info").start();
    }
    void start(){
        new Thread(()->{
            String reason="TV unavailable · tap to retry";
            try {
                status.show("Connecting to "+ip+"…");
                // Samsung uses a self-signed certificate. Pin the first paired key
                // and verify it before sending any saved token on later connections.
                SSLContext ctx=SSLContext.getInstance("TLS");
                ctx.init(null,new TrustManager[]{new X509TrustManager(){
                    public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
                    public void checkClientTrusted(X509Certificate[] c,String a){throw new UnsupportedOperationException();}
                    public void checkServerTrusted(X509Certificate[] c,String a){}
                }},rng);
                SSLSocket tls=(SSLSocket)ctx.getSocketFactory().createSocket();
                socket=tls;
                if(stopped)return;
                tls.connect(new InetSocketAddress(ip,8002),5000);
                tls.setSoTimeout(50000);
                tls.setTcpNoDelay(true);
                tls.startHandshake();
                String key=b64(tls.getSession().getPeerCertificates()[0].getPublicKey().getEncoded());
                String pinned=prefs.getString("pin:"+ip,null);
                if(pinned!=null && !key.equals(pinned)){reason="TV key changed · check TV settings";return;}
                String token=pinned==null?"":prefs.getString("token:"+ip,"");
                String path="/api/v2/channels/samsung.remote.control?name="+Uri.encode(b64("Fox Remote".getBytes(UTF_8)));
                if(!token.isEmpty())path+="&token="+Uri.encode(token);
                byte[] nonce=new byte[16];rng.nextBytes(nonce);
                String challenge=b64(nonce);
                out=tls.getOutputStream();
                out.write(("GET "+path+" HTTP/1.1\r\nHost: "+ip+":8002\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: "+challenge+"\r\nSec-WebSocket-Version: 13\r\n\r\n").getBytes(UTF_8));
                out.flush();
                DataInputStream in=new DataInputStream(new BufferedInputStream(tls.getInputStream()));
                if(!line(in).contains(" 101 "))return;
                String accept=b64(MessageDigest.getInstance("SHA-1").digest((challenge+"258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(UTF_8)));
                boolean verified=false;
                for(String h;!(h=line(in)).isEmpty();)
                    if(h.equalsIgnoreCase("Sec-WebSocket-Accept: "+accept))verified=true;
                if(!verified)return;
                status.show("Choose Allow on the TV if prompted");
                ByteArrayOutputStream text=new ByteArrayOutputStream();
                while(!stopped){
                    int first=in.readUnsignedByte(),op=first&15,n=in.readUnsignedByte();
                    if(n>=128 || op==8)break;
                    long size=n==126?in.readUnsignedShort():n==127?in.readLong():n;
                    if(size<0 || size>1048576-text.size())break;
                    byte[] data=new byte[(int)size]; in.readFully(data);
                    if(op==9){
                        writer.execute(()->{try{frame(10,data);}catch(IOException e){close();}});
                        continue;
                    }
                    if(op!=1 && op!=0)continue;
                    text.write(data);
                    if((first&128)==0)continue;
                    String payload=text.toString("UTF-8");text.reset();
                    if(!payload.startsWith("{"))continue;
                    JSONObject msg=new JSONObject(payload);
                    String event=msg.optString("event");
                    if(event.equals("ms.channel.connect")){
                        JSONObject d=msg.optJSONObject("data");
                        String next=d==null?"":d.optString("token","");
                        SharedPreferences.Editor edit=prefs.edit().putString("pin:"+ip,key);
                        if(!next.isEmpty())edit.putString("token:"+ip,next);
                        if(stopped)return;
                        edit.apply();
                        tls.setSoTimeout(0);
                        ready=true;
                        reason="Disconnected · tap to retry";
                        status.show("Connected  ·  "+ip);
                        learnMac(ctx,key);
                    } else if(event.equals("ms.channel.unauthorized")||event.equals("ms.channel.timeOut")){
                        prefs.edit().remove("token:"+ip).apply();
                        reason="Pairing failed · tap to retry";break;
                    } else if(event.equals("ms.error"))status.show("Command declined · try swipe mode");
                }
            }catch(Exception e){android.util.Log.w("FoxRemote",e.getClass().getSimpleName());}
            finally{boolean report=!stopped;close();if(report)status.show(reason);}
        },"tv-reader").start();
    }
    void frame(int op,byte[] data)throws IOException{
        int n=data.length;
        if(n>65535)throw new IOException();
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        bytes.write(128|op);
        if(n<126)bytes.write(128|n);
        else{bytes.write(254);bytes.write(n>>8);bytes.write(n);}
        byte[] mask=new byte[4];rng.nextBytes(mask);
        bytes.write(mask);
        for(int i=0;i<n;i++)bytes.write(data[i]^mask[i%4]);
        out.write(bytes.toByteArray());out.flush();
    }
}
