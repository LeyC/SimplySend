import javax.jmdns.JmDNS;
import java.net.*;
import java.io.*;
public class NameTest {
    public static void main(String[] args)throws Exception{
        InetAddress ip=InetAddress.getByAddress("jc",new byte[]{127,0,0,1});
        try(JmDNS dns=JmDNS.create(ip,"jc"); DatagramSocket client=new DatagramSocket(0,ip)){
            if(!dns.getHostName().equals("jc.local."))throw new AssertionError(dns.getHostName());
            Thread.sleep(5700);
            System.out.println("Announced host: "+dns.getHostName());
            byte[] q={0,7,0,0,0,1,0,0,0,0,0,0,2,106,99,5,108,111,99,97,108,0,0,1,(byte)128,1};
            client.setSoTimeout(3500);
            client.send(new DatagramPacket(q,q.length,ip,5353));
            DatagramPacket reply=new DatagramPacket(new byte[1024],1024);
            client.receive(reply);
            byte[] data=reply.getData();
            boolean ok=false;
            for(int i=12;i+3<reply.getLength();i++){
                if(data[i]==127 && data[i+1]==0 && data[i+2]==0 && data[i+3]==1)ok=true;
            }
            if(!ok)throw new AssertionError();
            System.out.println("Local DNS A record resolved to loopback");
        }
    }
}

