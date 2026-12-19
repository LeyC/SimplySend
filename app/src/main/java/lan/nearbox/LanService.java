package lan.nearbox;

import android.app.*;
import android.content.*;
import android.net.*;
import android.os.*;
import java.io.*;
import java.net.*;
import java.util.*;

public final class LanService extends Service {
    static volatile ShareServer active;
    static volatile boolean starting;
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
    static String device(SharedPreferences p){return p.getString("device",Build.MODEL==null?"安卓设备":Build.MODEL);}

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
    private void foreground(){
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"局域网共享",NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Home.class),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,LanService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE);
        startForeground(1,new Notification.Builder(this,CHANNEL)
            .setSmallIcon(R.drawable.arrows).setContentTitle(all?"近传 · 正在共享全部共享存储":"近传 · 正在共享文件夹")
            .setContentText("点击查看地址和配对码").setOngoing(true).setContentIntent(open)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .addAction(new Notification.Action.Builder(null,"停止共享",stop).build()).build());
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
            if(all && !AllStorage.granted(LanService.this)){finish("存储权限已撤销，共享已停止");return;}
            localName.refresh(server);
            if(stopOnExit&&server.pulse!=0&&server.transfers.get()==0&&
               System.nanoTime()-Math.max(server.pulse,server.lastUse)>90000000000L){
                finish("电脑已断开 90 秒，自动停止共享");return;
            }
            LinkAddress addr=null;
            try {addr=wifi();}catch(Exception ignored){}
            if(addr==null || server.stopped || !server.host.startsWith(addr.getAddress().getHostAddress()+":")){
                finish("网络已变化，共享已停止");return;
            }
            if(idle>0&&server.transfers.get()==0 && System.nanoTime()-server.lastUse>idle*60000000000L){
                finish("已空闲 "+idle+" 分钟，自动停止共享");return;
            }
            ui.postDelayed(this,3000);
        }
    };
    @Override public int onStartCommand(Intent i,int flags,int startId){
        if(i==null || STOP.equals(i.getAction())){finish("");return START_NOT_STICKY;}
        if(server!=null || closed)return START_NOT_STICKY;
        all=getSharedPreferences(PREFS,0).getBoolean(ALL,false);
        try {foreground();}catch(Exception e){finish("无法启动前台服务，请检查应用权限");return START_NOT_STICKY;}
        String saved=getSharedPreferences(PREFS,0).getString(TREE,"");
        new Thread(()->{
            try{
                LinkAddress a=wifi();
                if(a==null){ui.post(()->finish("请连接有 IPv4 地址的 Wi-Fi 后重试"));return;}
                SharedPreferences config=getSharedPreferences(PREFS,0);defaults(this,config);
                if((config.getBoolean("restrict",false)||"auto".equals(i.getAction()))&&!trusted(this,config)){
                    ui.post(()->finish("当前 Wi-Fi 不在可信列表或无法识别，请检查定位权限和共享设置"));return;
                }
                Map<String,byte[]> web=new HashMap<>();
                for(String file:new String[]{"index.html","app.js","style.css","tools.js","tools.css","plus.js","plus.css","hash.js","manifest.webmanifest","nearbox.svg","hub.js","hub.css","queue.js"}){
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
                LocalTls tls=prefs.getBoolean("tls",false)?new LocalTls(getNoBackupFilesDir(),label,a.getAddress()):null;
                ShareServer ready=new ShareServer(a.getAddress(),a.getPrefixLength(),files,web,
                    prefs.getInt("port",8787),tls==null?null:tls.context,new PhoneState(this));
                ready.readOnly=prefs.getBoolean("readonly",false);ready.deviceName=device(prefs);
                ready.label=label;if(tls!=null)ready.fingerprint=tls.fingerprint;
                ui.post(()->{
                    if(closed || server!=null){ready.close();return;}
                    server=ready;server.start();active=ready;starting=false;ui.postDelayed(check,3000);
                    ui.postDelayed(speedTick,1000);
                    int expiry=prefs.getInt("retention",0);if(expiry>0&&!ready.readOnly)new Thread(()->ready.expireTrash(expiry),"NearBox expiry").start();
                    refreshTile();
                    localName.start(getApplicationContext(),a.getAddress(),ready);
                });
            }catch(Exception e){ui.post(()->finish("启动失败，请检查 Wi-Fi、局域网和存储权限"));}
        },"NearBox start").start();
        return START_NOT_STICKY;
    }
    private void finish(String msg){
        if(closed)return;
        message=msg;shutdown();stopSelf();
    }
    private void shutdown(){
        closed=true;ui.removeCallbacks(check);ui.removeCallbacks(speedTick);
        if(server!=null){server.close();server.sample();server=null;}
        localName.stop();
        active=null;starting=false;stopForeground(STOP_FOREGROUND_REMOVE);
        refreshTile();
    }
    @Override public void onTimeout(int startId,int type){finish("已达到系统后台时限，请重新开启");}
    @Override public void onDestroy(){shutdown();super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
