package lan.nearbox;

import android.content.Context;
import android.net.*;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.*;
import static org.junit.Assert.*;
import static lan.nearbox.R.string.*;

/** Feed Android network objects through the real observation path, with no external connectivity. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class ConnectionCheckTest {
    private Context app;
    private ShadowConnectivityManager cm;
    private Network wifi;
    private LinkProperties links;

    private Network setup(int id,int kind,int transport){
        Network n=ShadowNetwork.newInstance(id);
        cm.addNetwork(n,ShadowNetworkInfo.newInstance(NetworkInfo.DetailedState.CONNECTED,kind,0,true,true));
        NetworkCapabilities caps=ShadowNetworkCapabilities.newInstance();
        Shadows.shadowOf(caps).addTransportType(transport);
        if(transport==NetworkCapabilities.TRANSPORT_WIFI)
            Shadows.shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN);
        cm.setNetworkCapabilities(n,caps);
        return n;
    }
    private ConnectionCheck observe(String... addresses)throws Exception{
        List<LinkAddress> addrs=new ArrayList<>();
        for(String address:addresses)addrs.add(LinkAddress.class.getConstructor(String.class).newInstance(address));
        links.setLinkAddresses(addrs);
        cm.setLinkProperties(wifi,links);
        return ConnectionCheck.read(app,null);
    }
    @Test public void networkChanges()throws Exception{
        app=RuntimeEnvironment.getApplication();
        ConnectivityManager manager=app.getSystemService(ConnectivityManager.class);
        cm=Shadows.shadowOf(manager);cm.clearAllNetworks();
        assertTrue(ConnectionCheck.read(app,null).findings().contains(fix_wifi));
        wifi=setup(55,ConnectivityManager.TYPE_WIFI,NetworkCapabilities.TRANSPORT_WIFI);
        links=new LinkProperties();
        assertTrue(observe().findings().contains(fix_no4));
        assertTrue(observe("169.254.2.1/16").findings().contains(fix_dhcp));
        assertTrue(observe("2001:db8::2/64").findings().contains(fix_v6));
        ConnectionCheck dual=observe("192.0.2.10/24","2001:db8::2/64");
        assertTrue(dual.wifi&&dual.ipv4&&dual.ipv6);assertFalse(dual.networkBlocked());
        links.setHttpProxy(ProxyInfo.buildDirectProxy("proxy.example",8080));
        NetworkCapabilities caps=manager.getNetworkCapabilities(wifi);
        Shadows.shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL);
        cm.setNetworkCapabilities(wifi,caps);
        ConnectionCheck proxied=observe("192.0.2.10/24");
        assertTrue(proxied.findings().containsAll(Arrays.asList(fix_portal,fix_proxy)));
        setup(56,ConnectivityManager.TYPE_VPN,NetworkCapabilities.TRANSPORT_VPN);
        ConnectionCheck both=observe("192.0.2.10/24");
        assertTrue(both.findings().contains(fix_both));
        links.setHttpProxy(null);
        assertTrue(observe("192.0.2.10/24").findings().contains(fix_vpn));
    }
}
