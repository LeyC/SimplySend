package lan.nearbox;

import android.content.Context;
import android.net.wifi.WifiManager;
import javax.jmdns.JmDNS;
import java.net.InetAddress;
import java.util.Locale;
import java.util.concurrent.*;

final class LocalName {
    // Serialize teardown and startup so quick restarts don't conflict on the same interface.
    private static final ExecutorService jobs=Executors.newSingleThreadExecutor();
    private volatile JmDNS mdns;
    private WifiManager.MulticastLock lock;
    private volatile boolean closed;
    void start(Context ctx,InetAddress ip,ShareServer server){
        jobs.execute(()->{
            try{
                if(closed)return;
                WifiManager wifi=ctx.getApplicationContext().getSystemService(WifiManager.class);
                if(wifi!=null){
                    lock=wifi.createMulticastLock("nearbox:mdns");
                    lock.setReferenceCounted(false);lock.acquire();
                }
                mdns=JmDNS.create(InetAddress.getByAddress(server.label,ip.getAddress()),server.label);
                refresh(server);
            }catch(Exception | LinkageError e){release();}
        });
    }
    void refresh(ShareServer server){
        JmDNS instance=mdns;
        if(instance==null || closed)return;
        String name=instance.getHostName().toLowerCase(Locale.US).replaceFirst("\\.$","");
        if(name.matches("[a-z0-9-]+\\.local"))server.alias=name+":"+server.port();
    }
    void stop(){closed=true;jobs.execute(this::release);}
    private void release(){
        try{if(mdns!=null)mdns.close();}catch(Exception ignored){}finally{
            mdns=null;
            if(lock!=null && lock.isHeld())lock.release();
            lock=null;
        }
    }
}
