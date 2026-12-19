package lan.nearbox;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.*;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.*;
import static lan.nearbox.LanService.*;
import static lan.nearbox.R.string.*;

/** A single on-demand snapshot of this share. No discovery, external requests or saved answers. */
final class ConnectionCheck {
    boolean saver,unknown,wifi,ipv4,ipv6,linkLocal,match,portal,vpn,proxy;
    boolean restricted,unknownName,untrusted,noFolder,denied;
    boolean running,booting,listening,responding,changedPort,changedName,pendingName,failedName;
    boolean wrongCode,busy,wrongHost,otherSubnet,readonly,secure;
    int waitSeconds,verified,idle;
    boolean stopOnExit;
    String url="",alias="",notice="",fingerprint="";
    private void observeNetworks(Context ctx,String bound){
        try{
            ConnectivityManager cm=ctx.getSystemService(ConnectivityManager.class);
            proxy=cm.getDefaultProxy()!=null;
            NetworkCapabilities current=cm.getNetworkCapabilities(cm.getActiveNetwork());
            vpn=current!=null&&current.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
            boolean missing=false;
            for(Network net:cm.getAllNetworks()){
                NetworkCapabilities caps=cm.getNetworkCapabilities(net);
                if(caps==null)continue;
                if(caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN))vpn=true;
                if(!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)||
                    !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN))continue;
                wifi=true;
                LinkProperties props=cm.getLinkProperties(net);
                if(props==null){missing=true;continue;}
                boolean used=false,has4=false,has6=false,local=false;
                for(LinkAddress link:props.getLinkAddresses()){
                    InetAddress a=link.getAddress();
                    if(a.isLoopbackAddress()||a.isAnyLocalAddress())continue;
                    if(a instanceof Inet6Address&&!a.isLinkLocalAddress())has6=true;
                    if(!(a instanceof Inet4Address))continue;
                    if(a.isLinkLocalAddress()){local=true;continue;}
                    if(link.getPrefixLength()<1||link.getPrefixLength()>30)continue;
                    has4=true;
                    if(a.getHostAddress().equals(bound))used=true;
                }
                if(used||bound.isEmpty()){
                    portal|=caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL);
                    proxy|=props.getHttpProxy()!=null;
                }
                if(used){
                    ipv4=true;ipv6=has6;match=true;return;
                }
                ipv4|=has4;ipv6|=has6;linkLocal|=local;
            }
            if(missing&&!match)unknown=true;
        }catch(RuntimeException unavailable){unknown=true;}
    }
    static ConnectionCheck read(Context app,ShareServer s){
        ConnectionCheck r=new ConnectionCheck();
        SharedPreferences prefs=app.getSharedPreferences(PREFS,0);
        android.os.PowerManager power=app.getSystemService(android.os.PowerManager.class);
        r.saver=power!=null&&power.isPowerSaveMode();
        r.idle=prefs.getInt("idle",30);r.stopOnExit=prefs.getBoolean("stopOnExit",false);
        r.running=s!=null;r.booting=!r.running&&starting;
        if(!r.running)r.notice=message;
        r.observeNetworks(app,s==null?"":s.localAddress());
        r.restricted=prefs.getBoolean("restrict",false);
        if(r.restricted&&r.wifi){
            String name=ssid(app);r.unknownName=name.isEmpty();
            r.untrusted=!r.unknownName&&!prefs.getStringSet("nets",Collections.emptySet()).contains(name);
        }
        if(prefs.getBoolean(ALL,false))r.denied=!AllStorage.granted(app);
        else{
            String tree=prefs.getString(TREE,"");
            if(tree.isEmpty())r.noFolder=true;
            else try{new PhoneFiles(app,Uri.parse(tree)).root();}catch(Exception revoked){r.denied=true;}
        }
        if(s!=null){
            r.listening=s.listening();r.responding=r.listening&&!r.networkBlocked()&&s.homeResponds();
            r.url=s.scheme+s.host;r.secure=s.scheme.equals("https://");r.fingerprint=s.fingerprint;
            String name=s.alias;
            r.alias=name.isEmpty()?"":s.scheme+name;
            r.changedName=!name.isEmpty()&&!name.startsWith(prefs.getString("label","jc")+".");
            r.changedPort=s.port()!=prefs.getInt("port",8787);
            r.failedName=name.isEmpty()&&s.nameUnavailable;
            r.pendingName=name.isEmpty()&&!s.nameUnavailable;
            r.wrongCode=!s.lastIssue.isEmpty();r.waitSeconds=s.retrySeconds();
            r.verified=s.centerStatus();r.busy=s.busyListener();r.wrongHost=s.rejectedHost();
            r.otherSubnet=s.outsideSubnet();r.readonly=s.readOnly;
        }
        return r;
    }
    boolean networkBlocked(){return !unknown&&(!wifi||!ipv4||running&&!match);}
    boolean blocked(){
        return !running||networkBlocked()||!listening||!responding||denied||noFolder;
    }
    boolean ipConfirmed(){return (verified&1)!=0;}
    List<Integer> findings(){
        List<Integer> out=new ArrayList<>();
        if(!unknown){
            if(!wifi)out.add(fix_wifi);
            else if(!ipv4)out.add(linkLocal?fix_dhcp:ipv6?fix_v6:fix_no4);
            else if(running&&!match)out.add(fix_changed);
        }
        if(denied)out.add(fix_access);
        else if(noFolder)out.add(fix_folder);
        if(unknownName)out.add(fix_network_name);
        else if(untrusted)out.add(fix_trust);
        if(portal)out.add(fix_portal);
        if(running){
            if(!listening)out.add(fix_listener);
            else if(busy)out.add(fix_busy);
            if(listening&&!responding&&!networkBlocked()&&!busy)out.add(fix_home);
            if(waitSeconds>0)out.add(fix_wait);
            else if(wrongCode)out.add(fix_code);
            if(otherSubnet)out.add(fix_subnet);
            if(wrongHost)out.add(fix_host);
            if(changedPort)out.add(fix_port);
            if(changedName)out.add(fix_rename);
            if(failedName)out.add(fix_no_name);
            else if(pendingName)out.add(fix_pending);
            else if(verified==1)out.add(fix_ip_only);
            else if(verified==2)out.add(fix_alias_only);
        }else if(out.isEmpty())out.add(booting?fix_starting:fix_off);
        if(vpn||proxy)out.add(vpn&&proxy?fix_both:vpn?fix_vpn:fix_proxy);
        if(unknown)out.add(fix_unknown);
        return out;
    }
}
