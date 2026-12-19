package lan.nearbox;

import android.app.*;
import android.content.*;
import android.net.*;
import android.os.*;
import java.io.*;
import java.net.*;
import java.util.*;

public final class LanService extends Service implements SharedPreferences.OnSharedPreferenceChangeListener {
    static volatile ShareServer active;
    static volatile boolean starting;
    static final int WIFI=0,FILES=1,LISTENER=2,HOME=3;
    static volatile int stage=WIFI;
    private boolean preparing;
    private void stage(int step){if(!closed)stage=step;}
    private final Runnable pollName=new Runnable(){
        public void run(){
            if(closed||server==null)return;
            localName.refresh(server);
            if(server.alias.isEmpty()&&!server.nameUnavailable)ui.postDelayed(this,200);
        }
    };
    static volatile String message="";
    static final String STOP="lan.nearbox.stop";
    static final String PREFS="local", TREE="tree";
    static final String ALL="allStorage";
    private boolean all;
    static void defaults(Context c,SharedPreferences p){
        if(!p.contains("deviceId")){
            boolean fresh=!p.contains(TREE)&&!p.contains(ALL)&&!p.contains("label")&&!p.contains("port");
            boolean pad=c.getResources().getConfiguration().smallestScreenWidthDp>=600;
            SharedPreferences.Editor ed=p.edit().putString("deviceId",UUID.randomUUID().toString());
            if(fresh&&pad)ed.putString("label","pad").putInt("port",8888);
            ed.apply();
        }
    }
    static String ssid(Context ctx){
        try{
            if(ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return "";
            android.net.wifi.WifiManager wifi=ctx.getApplicationContext().getSystemService(android.net.wifi.WifiManager.class);
            String net=wifi.getConnectionInfo().getSSID();
            if(net!=null&&!net.equalsIgnoreCase("<unknown ssid>")){
                if(net.length()>1&&net.startsWith("\"")&&net.endsWith("\""))net=net.substring(1,net.length()-1);
                return net;
            }
        }catch(Exception ignored){}
        return "";
    }
    static boolean trusted(Context ctx,SharedPreferences p){
        String name=ssid(ctx);
        return !name.isEmpty()&&p.getStringSet("nets",Collections.emptySet()).contains(name);
    }
    static String device(SharedPreferences p){return p.getString("device",Build.MODEL==null?"Android":Build.MODEL);}

    private final LocalName localName=new LocalName();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private volatile boolean closed;
    private Network network;
    private ShareServer server;
    private int idle;
    private boolean stopOnExit;
    private final Runnable speedTick=new Runnable(){
        public void run(){
            if(closed||server==null)return;
            server.sample();ui.postDelayed(this,1000);
        }
    };
    private void refreshTile(){
        try{android.service.quicksettings.TileService.requestListeningState(this,new ComponentName(this,QuickTile.class));}catch(Exception ignored){}
    }
    private static final String CHANNEL="sharing";
    @Override public void onCreate(){
        super.onCreate();
        getSharedPreferences(PREFS,0).registerOnSharedPreferenceChangeListener(this);
    }
    @Override public void onSharedPreferenceChanged(SharedPreferences prefs,String key){
        if(Lang.KEY.equals(key))refreshLanguage();
    }
    @Override public void onConfigurationChanged(android.content.res.Configuration c){
        super.onConfigurationChanged(c);refreshLanguage();
    }
    private void refreshLanguage(){
        if(!closed && server!=null){foreground();refreshTile();}
    }

    private void foreground(){
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,Lang.text(LanService.this, R.string.msg_local_file_sharing),NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Home.class),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,LanService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE);
        startForeground(1,new Notification.Builder(this,CHANNEL)
            .setSmallIcon(R.drawable.arrows).setContentTitle(all?Lang.text(LanService.this, R.string.msg_simply_send_sharing_all_accessible_storage):Lang.text(LanService.this, R.string.msg_simply_send_sharing_a_folder))
            .setContentText(Lang.text(LanService.this, R.string.msg_tap_for_the_address_and_pairing)).setOngoing(true).setContentIntent(open)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .addAction(new Notification.Action.Builder(null,Lang.text(LanService.this, R.string.msg_stop_sharing),stop).build()).build());
    }
    private LinkAddress wifi(){
        ConnectivityManager cm=getSystemService(ConnectivityManager.class);
        for(Network n:cm.getAllNetworks()){
            if(network!=null && !network.equals(n))continue;
            NetworkCapabilities cap=cm.getNetworkCapabilities(n);
            if(cap==null || !cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
               || !cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN))continue;
            LinkProperties props=cm.getLinkProperties(n);
            if(props==null)continue;
            for(LinkAddress link:props.getLinkAddresses()){
                InetAddress a=link.getAddress();
                if(a instanceof Inet4Address && !a.isLoopbackAddress() && !a.isLinkLocalAddress() &&
                    link.getPrefixLength()>0 && link.getPrefixLength()<=30){
                    network=n;return link;
                }
            }
        }
        return null;
    }
    private final Runnable check=new Runnable(){
        @Override public void run(){
            if(closed)return;
            if(all && !AllStorage.granted(LanService.this)){finish(Lang.text(LanService.this, R.string.msg_sharing_stopped_because_storage_access_was));return;}
            localName.refresh(server);
            if(stopOnExit&&server.pulse!=0&&server.transfers.get()==0&&
               System.nanoTime()-Math.max(server.pulse,server.lastUse)>90000000000L){
                finish(Lang.text(LanService.this, R.string.msg_sharing_stopped_after_90_seconds_without));return;
            }
            LinkAddress addr=null;
            try {addr=wifi();}catch(Exception ignored){}
            if(addr==null || server.stopped || !server.host.startsWith(addr.getAddress().getHostAddress()+":")){
                finish(Lang.text(LanService.this, R.string.msg_sharing_stopped_because_the_network_changed));return;
            }
            if(idle>0&&server.transfers.get()==0 && System.nanoTime()-server.lastUse>idle*60000000000L){
                finish(Lang.text(LanService.this, R.string.msg_sharing_stopped_after)+idle+Lang.text(LanService.this, R.string.msg_minutes_of_inactivity));return;
            }
            ui.postDelayed(this,3000);
        }
    };
    @Override public int onStartCommand(Intent i,int flags,int startId){
        if(i==null || STOP.equals(i.getAction())){finish("");return START_NOT_STICKY;}
        if(server!=null || preparing || closed)return START_NOT_STICKY;
        preparing=true;stage=WIFI;starting=true;
        all=getSharedPreferences(PREFS,0).getBoolean(ALL,false);
        try {foreground();}catch(Exception e){finish(Lang.text(LanService.this, R.string.msg_cannot_start_the_sharing_service_check));return START_NOT_STICKY;}
        String saved=getSharedPreferences(PREFS,0).getString(TREE,"");
        new Thread(()->{
            try{
                LinkAddress a=wifi();
                if(a==null){ui.post(()->finish(Lang.text(LanService.this, R.string.msg_connect_to_wi_fi_with_an)));return;}
                SharedPreferences config=getSharedPreferences(PREFS,0);defaults(this,config);
                if((config.getBoolean("restrict",false)||"auto".equals(i.getAction()))&&!trusted(this,config)){
                    ui.post(()->finish(Lang.text(LanService.this, R.string.msg_this_network_is_untrusted_or_unavailable)));return;
                }
                stage(FILES);
                Map<String,byte[]> web=new HashMap<>();
                for(String file:new String[]{"index.html","app.js","style.css","tools.js","tools.css","plus.js","plus.css","hash.js","manifest.webmanifest","manifest-en.webmanifest","celadon.png","language.js","language.css","hub.js","hub.css","queue.js"}){
                    try(InputStream in=getAssets().open(file)){
                        ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] block=new byte[8192];int n;
                        while((n=in.read(block))!=-1)buf.write(block,0,n);
                        web.put(file.equals("index.html")?"/":"/"+file,buf.toByteArray());
                    }
                }
                ShareServer.Storage files=all?AllStorage.open(this):new PhoneFiles(this,Uri.parse(saved));
                SharedPreferences prefs=getSharedPreferences(PREFS,0);
                String label=prefs.getString("label","jc");idle=prefs.getInt("idle",30);
                stopOnExit=prefs.getBoolean("stopOnExit",false);
                files.root();
                if(closed)return;
                stage(LISTENER);
                LocalTls tls=prefs.getBoolean("tls",false)?new LocalTls(getNoBackupFilesDir(),label,a.getAddress()):null;
                ShareServer ready=new ShareServer(a.getAddress(),a.getPrefixLength(),files,web,
                    prefs.getInt("port",8787),tls==null?null:tls.context,new PhoneState(this));
                ready.readOnly=prefs.getBoolean("readonly",false);ready.deviceName=device(prefs);
                ready.label=label;if(tls!=null)ready.fingerprint=tls.fingerprint;
                if(closed){ready.close();return;}
                try{
                    ready.start();stage(HOME);
                    ready.checkHome(tls);
                }catch(Exception failed){
                    ready.close();
                    ui.post(()->{if(!closed)finish(Lang.text(LanService.this,R.string.prep_check_failed));});return;
                }
                ui.post(()->{
                    if(closed || server!=null){ready.close();return;}
                    server=ready;active=ready;starting=false;ui.postDelayed(check,3000);
                    ui.postDelayed(speedTick,1000);
                    int expiry=prefs.getInt("retention",0);
                    if(!ready.readOnly)new Thread(()->{
                        ready.upgradeTrash();
                        if(expiry>0)ready.expireTrash(expiry);
                    },"NearBox trash maintenance").start();
                    refreshTile();
                    localName.start(getApplicationContext(),a.getAddress(),ready);
                    pollName.run();
                });
            }catch(Exception e){ui.post(()->{if(!closed)finish(Lang.text(LanService.this, R.string.msg_cannot_start_sharing_check_wi_fi));});}
        },"NearBox start").start();
        return START_NOT_STICKY;
    }
    private void finish(String msg){
        if(closed)return;
        message=msg;shutdown();stopSelf();
    }
    private void shutdown(){
        closed=true;stage=WIFI;ui.removeCallbacks(pollName);ui.removeCallbacks(check);ui.removeCallbacks(speedTick);
        if(server!=null){server.close();server.sample();server=null;}
        localName.stop();
        active=null;starting=false;stopForeground(STOP_FOREGROUND_REMOVE);
        refreshTile();
    }
    @Override public void onTimeout(int startId,int type){finish(Lang.text(LanService.this, R.string.msg_the_system_time_limit_was_reached));}
    @Override public void onDestroy(){getSharedPreferences(PREFS,0).unregisterOnSharedPreferenceChangeListener(this);shutdown();super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
