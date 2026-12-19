package lan.nearbox;

import android.content.Context;
import android.net.wifi.WifiManager;
import javax.jmdns.JmDNS;
import javax.jmdns.impl.JmDNSImpl;
import android.os.SystemClock;
import java.net.InetAddress;
import java.util.Locale;
import java.util.concurrent.*;

final class LocalName {
    // Serialize teardown and startup so quick restarts don't conflict on the same interface.
    private static final ExecutorService jobs=Executors.newSingleThreadExecutor();
    private volatile JmDNS mdns;
    private WifiManager.MulticastLock lock;
    private volatile boolean closed,failed;
    private long started;
    static final long TIMEOUT_MS=9000;
    void start(Context ctx,InetAddress ip,ShareServer server){
        started=SystemClock.elapsedRealtime();
        jobs.execute(()->{
            try{
                if(closed)return;
                WifiManager wifi=ctx.getApplicationContext().getSystemService(WifiManager.class);
                if(wifi!=null){
                    lock=wifi.createMulticastLock("nearbox:mdns");
                    lock.setReferenceCounted(false);lock.acquire();
                }
                mdns=JmDNS.create(InetAddress.getByAddress(server.label,ip.getAddress()),server.label);
            }catch(Exception | LinkageError e){failed=true;release();}
        });
    }
    // JmDNS exposes a candidate immediately. Publish it only after probing and announcing.
    static String published(JmDNS instance,ShareServer server){
        if(!(instance instanceof JmDNSImpl)||!((JmDNSImpl)instance).isAnnounced())return "";
        String name=instance.getHostName().toLowerCase(Locale.US).replaceFirst("\\.$","");
        if(!name.matches("[a-z0-9-]+\\.local"))return "";
        if(!server.fingerprint.isEmpty()&&!name.equals(server.label+".local"))return "";
        return name+":"+server.port();
    }
    void refresh(ShareServer server){
        if(closed)return;
        JmDNS instance=mdns;
        String previous=server.alias;
        String alias=published(instance,server);
        if(alias.isEmpty()&&!previous.isEmpty())started=SystemClock.elapsedRealtime();
        server.alias=alias;
        server.announcing=instance instanceof JmDNSImpl&&((JmDNSImpl)instance).isAnnouncing();
        server.nameUnavailable=alias.isEmpty()&&(failed||SystemClock.elapsedRealtime()-started>=TIMEOUT_MS);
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
