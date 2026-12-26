package local.fox.qremote;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

final class HttpCheck {
    static Stub connection;
    static final class Stub extends HttpURLConnection {
        final ByteArrayOutputStream body=new ByteArrayOutputStream();
        Stub(URL url){super(url);}
        public void connect(){}
        public void disconnect(){}
        public boolean usingProxy(){return false;}
        public OutputStream getOutputStream(){return body;}
        public int getResponseCode(){return url.getPath().equals("/redirect")?302:200;}
        public InputStream getInputStream(){return new ByteArrayInputStream("[]".getBytes(StandardCharsets.UTF_8));}
    }
    public static void main(String[] args)throws Exception{
        URL.setURLStreamHandlerFactory(protocol->new URLStreamHandler(){
            protected URLConnection openConnection(URL u){throw new AssertionError();}
            protected URLConnection openConnection(URL u,Proxy p){return connection=new Stub(u);}
        });
        String text="{\"command\":\"text:Grüße\"}";
        Network.request("https://ha.example/api/services/remote/send_command","test",false,text);
        if(!"Bearer test".equals(connection.getRequestProperty("Authorization"))||
            !"POST".equals(connection.getRequestMethod())||!text.equals(connection.body.toString("UTF-8")))
            throw new AssertionError("Home Assistant request");
        Network.request("http://192.168.1.5/sony/ircc","sample",true,"<Envelope/>");
        if(connection.getRequestProperty("Authorization")!=null||
            !"sample".equals(connection.getRequestProperty("X-Auth-PSK"))||
            !connection.getRequestProperty("SOAPACTION").contains("X_SendIRCC"))
            throw new AssertionError("Sony headers");
        try{Network.request("https://ha.example/redirect","test",false,null);throw new AssertionError();}
        catch(Network.Error expected){if(connection.getInstanceFollowRedirects())throw new AssertionError();}
    }
}
