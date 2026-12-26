package local.fox.qremote;

import java.net.*;
import java.util.Arrays;
import java.util.Locale;
import java.io.IOException;

final class Wake {
    static String normalize(String value) {
        String hex=value.replaceAll("[:. -]","").toUpperCase(Locale.ROOT);
        if(!hex.matches("[A-F0-9]{12}") || hex.equals("000000000000")
                || (Integer.parseInt(hex.substring(0,2),16)&1)!=0) return "";
        return hex.replaceAll("(..)(?!$)","$1:");
    }

    static byte[] packet(String value){
        String address=normalize(value);
        if(address.isEmpty())throw new IllegalArgumentException("Invalid MAC");
        byte[] data=new byte[102];
        Arrays.fill(data,0,6,(byte)255);
        String[] parts=address.split(":");
        for(int i=6;i<data.length;i++) data[i]=(byte)Integer.parseInt(parts[i%6],16);
        return data;
    }

    static void send(String ip, String address) throws IOException {
        byte[] data=packet(address);
        InetAddress tv=InetAddress.getByName(ip);
        try(DatagramSocket socket=new DatagramSocket()){
            socket.setBroadcast(true);
            InetAddress broadcast=InetAddress.getByName("255.255.255.255");
            try(DatagramSocket route=new DatagramSocket()){
                route.connect(tv,9);
                NetworkInterface net=NetworkInterface.getByInetAddress(route.getLocalAddress());
                if(net!=null)for(InterfaceAddress iface:net.getInterfaceAddresses()){
                    if(iface.getAddress().equals(route.getLocalAddress()) && iface.getBroadcast()!=null)
                        broadcast=iface.getBroadcast();
                }
            }
            DatagramPacket p=new DatagramPacket(data,data.length,broadcast,9);
            for(int i=0;i<3;i++)socket.send(p);
        }
    }
}
