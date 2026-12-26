package local.fox.qremote;

import java.io.*;
import java.net.*;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Network {
    static boolean local(String host){
        if(!host.matches("(?:[0-9]{1,3}[.]){3}[0-9]{1,3}"))return false;
        for(String octet:host.split("[.]"))
            if(Integer.parseInt(octet)>255||octet.length()>1&&octet.startsWith("0"))return false;
        return host.matches("(10[.]|192[.]168[.]|172[.](1[6-9]|2[0-9]|3[01])[.]).+");
    }
    static String server(String value){
        URI u=URI.create(value.trim());
        boolean plain="http".equals(u.getScheme());
        if(u.getHost()==null||u.getUserInfo()!=null||u.getFragment()!=null||u.getQuery()!=null||
            !(u.getPath().isEmpty()||u.getPath().equals("/"))||
            !(plain?local(u.getHost()):"https".equals(u.getScheme())))
            throw new IllegalArgumentException("Use HTTPS or a private HTTP address such as http://192.168.1.5:8123");
        return u.getScheme()+"://"+u.getRawAuthority();
    }
    static final class Error extends IOException { Error(String message){super(message);} }
    static String request(String url,String secret,boolean sony,String body)throws IOException{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection(Proxy.NO_PROXY);
        try{
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(4000);c.setReadTimeout(7000);
            c.setUseCaches(false);
            if(!secret.isEmpty())c.setRequestProperty(sony?"X-Auth-PSK":"Authorization",sony?secret:"Bearer "+secret);
            if(body!=null){
                c.setRequestMethod("POST");c.setDoOutput(true);
                boolean xml=body.startsWith("<");
                c.setRequestProperty("Content-Type",xml?"text/xml; charset=UTF-8":"application/json");
                if(xml)c.setRequestProperty("SOAPACTION","\"urn:schemas-sony-com:service:IRCC:1#X_SendIRCC\"");
                byte[] bytes=body.getBytes(UTF_8);
                c.setFixedLengthStreamingMode(bytes.length);
                try(OutputStream out=c.getOutputStream()){out.write(bytes);}
            }
            int status=c.getResponseCode();
            if(status<200||status>299)
                throw new Error(status==401||status==403?"Check access credentials":"Request failed (HTTP "+status+")");
            try(InputStream in=c.getInputStream();ByteArrayOutputStream data=new ByteArrayOutputStream()){
                byte[] buf=new byte[8192];
                for(int n;(n=in.read(buf))!=-1;){
                    if(data.size()+n>16*1024*1024)throw new Error("Response too large");
                    data.write(buf,0,n);
                }
                return data.toString("UTF-8");
            }
        }finally{c.disconnect();}
    }
    static String brand(String packet){
        String s=packet.toLowerCase(Locale.ROOT);
        if(!s.startsWith("http/1.1 200"))return "";
        if(s.contains("samsung")&&(s.contains("mediarenderer")||s.contains("smarttv")||s.contains("smartview")))return "Samsung";
        if(s.contains("bravia")||s.contains("sony")&&s.contains("mediarenderer"))return "Sony";
        if(s.contains("webos")||s.contains("lge-com:service:webos"))return "LG";
        return "";
    }
    interface Found {void found(String brand,String host);}
    static void discover(Found callback)throws IOException{
        try(DatagramSocket socket=new DatagramSocket()){
            socket.setSoTimeout(650);
            for(String target:new String[]{"urn:schemas-upnp-org:device:MediaRenderer:1","ssdp:all"}){
                byte[] p=("M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 2\r\nST: "+target+"\r\n\r\n").getBytes(UTF_8);
                socket.send(new DatagramPacket(p,p.length,InetAddress.getByName("239.255.255.250"),1900));
            }
            long end=System.nanoTime()+3500000000L;
            Set<String> seen=new HashSet<>();
            byte[] data=new byte[8192];
            while(System.nanoTime()<end){
                DatagramPacket p=new DatagramPacket(data,data.length);
                try{socket.receive(p);}catch(SocketTimeoutException e){continue;}
                String host=p.getAddress().getHostAddress(),brand=brand(new String(data,0,p.getLength(),UTF_8));
                if(local(host)&&!brand.isEmpty()&&seen.add(host))callback.found(brand,host);
            }
        }
    }
}
