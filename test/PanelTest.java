package lan.nearbox;

import android.app.Dialog;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowDialog;

import static org.junit.Assert.*;
import static lan.nearbox.AndroidTest.find;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="zh-rCN-w420dp-h900dp-normal-long-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PanelTest {
    private static Dialog dialog(){Dialog d=ShadowDialog.getLatestDialog();assertTrue(d!=null&&d.isShowing());return d;}
    private static View root(Dialog d){return ((ViewGroup)d.findViewById(android.R.id.content)).getChildAt(0);}
    private static View home(Home h){return ((ScrollView)((ViewGroup)h.findViewById(android.R.id.content)).getChildAt(0)).getChildAt(0);}
    private static void measure(View page,int w,int height){
        page.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height,height==0?View.MeasureSpec.UNSPECIFIED:View.MeasureSpec.AT_MOST));
        page.layout(0,0,w,page.getMeasuredHeight());
    }
    private static Rect position(View page,TextView t){
        Rect rect=new Rect(0,0,t.getWidth(),t.getHeight());
        ((ViewGroup)page).offsetDescendantRectToMyCoords(t,rect);
        return rect;
    }
    private static TextView text(View container,String query){
        TextView t=find(container,query);assertNotNull(query,t);return t;
    }
    private static void click(View container,String query){
        View v=text(container,query);
        while(!v.isClickable()&&v.getParent() instanceof View)v=(View)v.getParent();
        if(v instanceof Switch){
            boolean old=((Switch)v).isChecked();
            v.performClick();assertEquals(!old,((Switch)v).isChecked());
        }else assertTrue("Click "+query,v.performClick());
    }
    private static void shot(Home h,String name,boolean modal)throws Exception{
        View screen=home(h);int w=h.dp(h.getResources().getConfiguration().screenWidthDp),height=h.dp(h.getResources().getConfiguration().screenHeightDp);
        measure(screen,w,0);screen.jumpDrawablesToCurrentState();
        Bitmap b=Bitmap.createBitmap(w,height,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);c.drawColor(h.back);screen.draw(c);
        if(modal){
            Dialog d=dialog();View p=root(d);
            int width=d.getWindow().getAttributes().width;
            measure(p,width,height);int ph=p.getMeasuredHeight();
            assertTrue("Captured height "+ph+" / "+height,ph>120&&ph<height);
            c.drawColor(h.night?0x99000000:0x5e000000);c.translate((w-width)/2f,(height-ph)/2f);
            android.graphics.Path rounded=new android.graphics.Path();
            rounded.addRoundRect(0,0,width,ph,h.dp(26),h.dp(26),android.graphics.Path.Direction.CW);c.clipPath(rounded);
            p.jumpDrawablesToCurrentState();p.draw(c);
        }
        try(OutputStream out=new FileOutputStream("ui400-"+name+".png")){b.compress(Bitmap.CompressFormat.PNG,100,out);}
        b.recycle();
    }
    private SharedPreferences prepare(boolean night){
        Context ctx=RuntimeEnvironment.getApplication();SharedPreferences p=ctx.getSharedPreferences("local",0);
        String tree=android.provider.DocumentsContract.buildTreeDocumentUri(PhoneFiles.LOCAL,"primary:Documents").toString();
        p.edit().putInt("theme",night?2:1).putString("tree",tree).putString("label","jc").putInt("port",8787).putString("device","Android").commit();
        ctx.getSharedPreferences("v2",0).edit().clear().commit();
        return p;
    }
    private void samples(Home h){
        PhoneState st=new PhoneState(h);
        st.put("history","12-18 16:45  接收  旅行短片.mp4\n12-18 16:32  发送  海边日落.jpg\n12-18 16:10  接收  露营清单.xlsx\n12-17 20:12  解压  旅行资料.zip\n12-17 16:04  还原  游记.md");
        st.sample(54L*1024*1024,170L*1024*1024);
        SharedPreferences.Editor ed=h.getSharedPreferences("v2",0).edit();
        Calendar day=Calendar.getInstance();
        for(int i=0;i<4;i++){
            day.add(Calendar.DATE,-1);
            String k="traffic"+new java.text.SimpleDateFormat("yyyyMMdd",Locale.US).format(day.getTime());
            ed.putLong(k+"R",(340L-69*i)*1024*1024).putLong(k+"T",(43L+48*i)*1024*1024);
        }
        ed.commit();
        assertEquals(224L*1024*1024,st.usage(true).today[0]+st.usage(true).today[1]);
        assertEquals(5,st.usage(true).days.size());
    }
    private static String request(ShareServer s,String hostname,String path,String content)throws Exception{
        try(java.net.Socket socket=new java.net.Socket("127.0.0.1",s.port())){
            socket.setSoTimeout(2500);
            String header=(content==null?"GET":"POST")+" "+path+" HTTP/1.1\r\nHost: "+hostname+
                (path.startsWith("/presence")?"\r\nOrigin: null":"")+"\r\nConnection: close\r\nContent-Length: "+(content==null?0:content.length())+"\r\n\r\n";
            socket.getOutputStream().write((header+(content==null?"":content)).getBytes("UTF-8"));
            return new String(socket.getInputStream().readAllBytes(),"UTF-8");
        }
    }
    private static String challenge(ShareServer s,String hostname)throws Exception{
        String response=request(s,hostname,"/presence",null);
        assertTrue(response.startsWith("HTTP/1.1 200"));assertTrue(response.contains("Cache-Control: no-store"));
        return new org.json.JSONObject(response.split("\r\n\r\n")[1]).getString("check");
    }
    private static void acknowledge(ShareServer s,String hostname)throws Exception{
        String ticket=challenge(s,hostname);
        String reply=request(s,hostname,"/presence/confirm",ticket);
        assertTrue(reply.contains("\"confirmed\":true"));
        assertTrue(request(s,hostname,"/presence/confirm",ticket).startsWith("HTTP/1.1 403"));
    }
    @Test public void namePublishedOnlyAfterAnnouncement()throws Exception{
        String label="jc8s7";
        java.net.InetAddress ip=java.net.InetAddress.getByAddress(label,new byte[]{127,0,0,1});
        try(ShareServer server=new ShareServer(ip,8,new Fixture(),new HashMap<>());
            javax.jmdns.JmDNS dns=javax.jmdns.JmDNS.create(ip,label)){
            assertEquals("",LocalName.published(dns,server));
            javax.jmdns.impl.JmDNSImpl instance=(javax.jmdns.impl.JmDNSImpl)dns;
            assertTrue(instance.waitForAnnounced(15000));
            assertEquals(label+".local:"+server.port(),LocalName.published(dns,server));
            server.fingerprint="test";server.label="other";
            assertEquals("",LocalName.published(dns,server));
        }
    }
    @Test public void verifyWebAndChecks()throws Exception{
        Map<String,byte[]> web=new HashMap<>();
        web.put("/","<script src=\"/app.js\"></script>".getBytes());web.put("/app.js","one".getBytes());
        String first;
        try(ShareServer s=new ShareServer(java.net.InetAddress.getByName("127.0.0.1"),8,new Fixture(),web)){
            s.start();s.checkHome(null);s.alias="jc.local:"+s.port();
            long before=s.lastUse;
            assertTrue(s.homeResponds());assertFalse(s.rejectedHost());
            assertTrue(request(s,"wrong.local:"+s.port(),"/",null).startsWith("HTTP/1.1 4"));
            assertTrue(s.rejectedHost());assertFalse(s.busyListener());
            String page=request(s,s.host,"/",null);
            assertTrue(page.contains("Cache-Control: no-store"));first=page.split("src=\"")[1].split("\"")[0];
            assertTrue(first.startsWith("/app.js?v="));
            assertTrue(request(s,s.host,first,null).contains("immutable"));
            assertTrue(request(s,s.host,"/app.js",null).contains("Cache-Control: no-store"));
            String ticket=challenge(s,s.host);assertEquals(0,s.centerStatus());
            assertTrue(request(s,s.alias,"/presence/confirm",ticket).startsWith("HTTP/1.1 403"));
            assertEquals(0,s.centerStatus());
            acknowledge(s,s.host);assertEquals(1,s.centerStatus());
            acknowledge(s,s.alias);assertEquals(3,s.centerStatus());
            s.alias="other.local:"+s.port();assertEquals(1,s.centerStatus());
            assertEquals(before,s.lastUse);assertTrue(s.devices.isEmpty());assertEquals(0,s.pulse);
        }
        web.put("/app.js","two".getBytes());
        try(ShareServer s=new ShareServer(java.net.InetAddress.getByName("127.0.0.1"),8,new Fixture(),web)){
            s.start();assertEquals(0,s.centerStatus());
            assertFalse(request(s,s.host,"/",null).contains(first));
            assertFalse(request(s,s.host,first,null).contains("immutable"));
        }
    }
    private static ConnectionCheck sampleCheck(){
        ConnectionCheck c=new ConnectionCheck();
        c.running=c.listening=c.responding=c.wifi=c.ipv4=c.ipv6=c.match=true;
        c.url="http://192.168.1.66:8787";c.alias="http://jc.local:8787";
        return c;
    }
    private static void shown(Home h,int id){
        text(root(dialog()),h.getString(id).split("\n",2)[0]);
    }
    private static TextView exact(View v,String label){
        if(v instanceof TextView&&label.contentEquals(((TextView)v).getText()))return (TextView)v;
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++){
                TextView child=exact(group.getChildAt(i),label);
                if(child!=null)return child;
            }
        }
        return null;
    }
    private static void choose(Home h,int id){
        String label=h.getString(id);
        View v=exact(root(dialog()),label);
        assertNotNull(label,v);
        while(!v.isClickable()&&v.getParent() instanceof View)v=(View)v.getParent();
        assertTrue("Tap "+label,v.performClick());
    }
    private static void awaitCheck(Home h)throws Exception{
        for(int n=0;n<300;n++){
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            if(exact(root(dialog()),h.getString(R.string.help_recheck))!=null)return;
            Thread.sleep(10);
        }
        fail("Check did not complete");
    }
    private static void swipe(View view,int from,int to,int end){
        long start=android.os.SystemClock.uptimeMillis();
        for(int i=0;i<=5;i++){
            MotionEvent event=MotionEvent.obtain(start,start+16*i,i==0?MotionEvent.ACTION_DOWN:i==5?end:MotionEvent.ACTION_MOVE,180,from+(to-from)*Math.min(i,4)/4f,0);
            view.dispatchTouchEvent(event);event.recycle();
        }
    }
    private static void refreshPreview(Home h,View page,String key)throws Exception{
        View scroll=(View)page.getParent();
        int w=h.dp(h.getResources().getConfiguration().screenWidthDp),height=h.dp(h.getResources().getConfiguration().screenHeightDp);
        measure(scroll,w,height);
        long start=android.os.SystemClock.uptimeMillis();
        int[] actions={MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP};
        for(int i=0;i<3;i++){
            MotionEvent ev=MotionEvent.obtain(start,start+i*32,actions[i],w/2,h.dp(i==0?66:185),0);
            scroll.dispatchTouchEvent(ev);ev.recycle();
            if(i==1){
                assertTrue(page.getTranslationY()>=h.dp(50));
                Bitmap b=Bitmap.createBitmap(w,height,Bitmap.Config.ARGB_8888);
                scroll.draw(new Canvas(b));
                try(OutputStream out=new FileOutputStream("ui400-"+key+"pull.png")){b.compress(Bitmap.CompressFormat.PNG,100,out);}
                b.recycle();
            }
        }
        measure(page,w,0);
    }
    @Test public void pullRefreshGesture(){
        prepare(false);
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();
            View page=home(h);RefreshScroll scroll=(RefreshScroll)page.getParent();
            measure(scroll,h.dp(400),h.dp(480));
            View old=((ViewGroup)page).getChildAt(0);
            swipe(scroll,100,145,MotionEvent.ACTION_UP);
            assertSame(old,((ViewGroup)page).getChildAt(0));
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(500,java.util.concurrent.TimeUnit.MILLISECONDS);
            swipe(scroll,100,500,MotionEvent.ACTION_CANCEL);
            assertSame(old,((ViewGroup)page).getChildAt(0));
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(500,java.util.concurrent.TimeUnit.MILLISECONDS);
            swipe(scroll,100,510,MotionEvent.ACTION_UP);
            assertNotSame(old,((ViewGroup)page).getChildAt(0));
            assertTrue(scroll.performAccessibilityAction(R.id.refresh_home,null));
            assertNull(Shadows.shadowOf(h).getNextStoppedService());
        }
    }
    @Test public void connectionFindings(){
        ConnectionCheck c=sampleCheck();
        assertTrue(c.findings().isEmpty());assertFalse(c.blocked());
        c.ipv4=false;assertTrue(c.blocked());assertEquals(List.of(R.string.fix_v6),c.findings());
        c.linkLocal=true;assertTrue(c.findings().contains(R.string.fix_dhcp));
        c.wifi=false;assertTrue(c.findings().contains(R.string.fix_wifi));
        c.unknown=true;assertFalse(c.findings().contains(R.string.fix_wifi));
        c=sampleCheck();c.match=false;assertTrue(c.findings().contains(R.string.fix_changed));
        c=sampleCheck();c.portal=c.vpn=c.proxy=c.changedName=c.changedPort=c.wrongHost=c.otherSubnet=true;
        c.waitSeconds=19;c.wrongCode=true;c.verified=1;
        assertTrue(c.findings().containsAll(Arrays.asList(R.string.fix_portal,R.string.fix_both,
            R.string.fix_rename,R.string.fix_port,R.string.fix_host,R.string.fix_subnet,
            R.string.fix_wait,R.string.fix_ip_only)));
        assertFalse(c.findings().contains(R.string.fix_code));
        c.waitSeconds=0;c.denied=true;c.busy=true;
        assertTrue(c.findings().containsAll(Arrays.asList(R.string.fix_access,R.string.fix_busy,R.string.fix_code)));
        c=sampleCheck();c.failedName=true;c.listening=false;
        assertTrue(c.findings().containsAll(Arrays.asList(R.string.fix_listener,R.string.fix_no_name)));
    }
    @Test public void guidedChecks()throws Exception{
        prepare(false);
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();
            click(home(h),h.getString(R.string.msg_diagnostics));choose(h,R.string.help_title);
            awaitCheck(h);shown(h,R.string.help_off);choose(h,R.string.help_recheck);
            awaitCheck(h);dialog().dismiss();
            ConnectionCheck c=sampleCheck();c.ipv4=false;
            new ConnectionHelp(h).show(c);shown(h,R.string.fix_v6);
            assertNull(find(root(dialog()),h.getString(R.string.sym_timeout)));dialog().dismiss();
            c=sampleCheck();c.vpn=true;c.readonly=true;c.saver=true;c.verified=1;
            new ConnectionHelp(h).show(c);shown(h,R.string.fix_vpn);
            choose(h,R.string.sym_short);shown(h,R.string.help_pc);
            assertNull(find(root(dialog()),h.getString(R.string.help_try_ip)));
            choose(h,R.string.help_back);choose(h,R.string.sym_timeout);choose(h,R.string.ans_public);
            shown(h,R.string.fix_public);choose(h,R.string.help_restart);
            choose(h,R.string.sym_more);assertNull(find(root(dialog()),h.getString(R.string.sym_phone)));
            choose(h,R.string.sym_upload);shown(h,R.string.fix_readonly);choose(h,R.string.help_back);
            choose(h,R.string.sym_sleep);shown(h,R.string.fix_battery);choose(h,R.string.help_restart);
            choose(h,R.string.help_details);shown(h,R.string.fact_battery);dialog().dismiss();
            c=sampleCheck();c.secure=true;c.fingerprint="12:34";c.waitSeconds=12;
            new ConnectionHelp(h).show(c);shown(h,R.string.fix_wait);choose(h,R.string.sym_tls);
            text(root(dialog()),"12:34");choose(h,R.string.help_restart);
            choose(h,R.string.sym_short);choose(h,R.string.ans_ip_no);choose(h,R.string.ans_home);
            choose(h,R.string.ans_v6);shown(h,R.string.fix_pc_v6);dialog().dismiss();
        }
    }
    @Test public void previewLight()throws Exception{preview(false,false);}
    @Test public void previewDark()throws Exception{preview(true,false);}
    @Test @Config(qualifiers="en-rUS-w360dp-h740dp-normal-long-port-xhdpi") public void englishSmall()throws Exception{preview(true,true);}
    @Test @Config(qualifiers="fr-rFR-w360dp-h740dp-normal-long-port-xhdpi") public void localefr()throws Exception{preview(true,true);}
    @Test @Config(qualifiers="de-rDE-w360dp-h740dp-normal-long-port-xhdpi") public void localede()throws Exception{preview(true,true);}
    @Test @Config(qualifiers="es-rES-w360dp-h740dp-normal-long-port-xhdpi") public void localees()throws Exception{preview(true,true);}
    @Test @Config(qualifiers="ja-rJP-w360dp-h740dp-normal-long-port-xhdpi") public void localeja()throws Exception{preview(true,true);}
    @Test @Config(qualifiers="ko-rKR-w360dp-h740dp-normal-long-port-xhdpi") public void localeko()throws Exception{preview(true,true);}
    private void preview(boolean night,boolean en)throws Exception{
        prepare(night).edit().putStringSet("nets",new HashSet<>(Arrays.asList("Home_5G","Studio"))).commit();
        String key=en?org.robolectric.RuntimeEnvironment.getApplication().getResources().getConfiguration().getLocales().get(0).getLanguage()+"-":night?"dark-":"light-";
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();View page=home(h);samples(h);
            assertEquals(8,Lang.choices(h).length);
            if(en){
                assertEquals(key.substring(0,2),h.getString(R.string.lang_code).equals("日本語")?"ja":h.getString(R.string.lang_code).equals("한국어")?"ko":h.getString(R.string.lang_code).toLowerCase(Locale.ROOT));
                assertTrue(h.getString(R.string.fix_wait,12).contains("12"));
                assertTrue(h.getString(R.string.wifi_delete_hint,"Données").contains("Données"));
                assertEquals("01-01 10:30  "+h.getString(R.string.lang_received)+"  测试.txt",Lang.history(h,"01-01 10:30  接收  测试.txt"));
            }
            shot(h,key+"off",false);
            h.folderGuide();shot(h,key+"guide",true);
            click(footer(root(dialog())),h.getString(R.string.msg_cancel));
            assertNull(Shadows.shadowOf(h).getNextStartedActivity());
            Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
            Rect expected=position(page,text(page,h.getString(R.string.msg_start_sharing)));
            assertTrue(expected.height()>=h.dp(48));
            int[] ids={R.string.msg_sharing_settings,R.string.msg_transfer_log,R.string.msg_data_usage_2,R.string.msg_language,R.string.msg_diagnostics};
            String[] names={"settings","history","traffic","language","diagnostics"};
            for(int i=0;i<names.length;i++){
                click(page,i==3?h.getString(R.string.lang_code)+" ▾":h.getString(i==0?R.string.msg_settings:ids[i]));
                shot(h,key+names[i],true);View panel=root(dialog());
                text(panel,h.getString(ids[i]));
                if(i==0){
                    TextView save=text(panel,h.getString(R.string.msg_save));
                    assertTrue(position(panel,save).bottom<=panel.getHeight());
                    TextView appearance=text(panel,h.getString(R.string.msg_appearance));
                    assertTrue(position(panel,appearance).top>0);
                }
                if(i==1)text(panel,"海边日落.jpg");
                if(i==2)text(panel,"224.0 MB");
                dialog().dismiss();
            }
            click(page,h.getString(R.string.msg_trusted_wi_fi));shot(h,key+"wifi",true);dialog().dismiss();
            ctl.pause();
            try(ShareServer s=new ShareServer(java.net.InetAddress.getByName("127.0.0.1"),8,new Fixture(),new HashMap<>())){
                LanService.starting=true;LanService.stage=LanService.HOME;ctl.resume();
                text(page,"50%");shot(h,key+"checking",false);ctl.pause();
                LanService.starting=false;LanService.stage=LanService.WIFI;
                LanService.active=s;s.start();ctl.resume();
                text(page,"70%");assertNull(find(page,"jc.local:8787"));
                text(page,h.getString(R.string.prep_hint));
                text(page,"http://127.0.0.1").setText("http://192.168.1.66:8787");
                text(page,s.code.substring(0,3)+" "+s.code.substring(3)).setText("382 617");
                shot(h,key+"preparing",false);
                assertEquals(expected,position(page,text(page,h.getString(R.string.msg_stop_sharing))));
                ctl.pause();s.announcing=true;ctl.resume();text(page,"85%");
                ctl.pause();s.nameUnavailable=true;ctl.resume();
                text(page,h.getString(R.string.prep_failed));text(page,"100%");
                text(page,"http://127.0.0.1").setText("http://192.168.1.66:8787");
                text(page,s.code.substring(0,3)+" "+s.code.substring(3)).setText("382 617");
                shot(h,key+"fallback",false);ctl.pause();
                s.nameUnavailable=false;s.announcing=false;s.alias="jc.local:8787";ctl.resume();
                text(page,h.getString(R.string.prep_wait));text(page,"100%");
                text(page,"http://127.0.0.1").setText(h.getString(R.string.msg_backup)+"http://192.168.1.66:8787");
                text(page,s.code.substring(0,3)+" "+s.code.substring(3)).setText("382 617");
                shot(h,key+"ready",false);
                ConnectionCheck demo=sampleCheck();
                new ConnectionHelp(h).show(demo);
                shot(h,key+"help",true);
                choose(h,R.string.sym_empty);shot(h,key+"proxy",true);
                choose(h,R.string.ans_tun);shot(h,key+"advice",true);
                choose(h,R.string.help_back);shown(h,R.string.help_pc);dialog().dismiss();
                demo.vpn=true;demo.changedPort=true;demo.verified=1;
                new ConnectionHelp(h).show(demo);shot(h,key+"auto",true);dialog().dismiss();
                click(page,h.getString(R.string.help_title));awaitCheck(h);
                shown(h,R.string.help_details);dialog().dismiss();
                ctl.pause();
                acknowledge(s,s.host);acknowledge(s,s.alias);
                s.devices.put("demo","192.168.1.12");
                s.notes.add("旅行记录 · Summer");s.received.set(8);
                for(int i=0;i<60;i++){s.chart[0][i]=(long)((11+Math.sin(i*.22)*3+Math.sin(i*.69)*1.9)*1048576);s.chart[1][i]=(long)((4+Math.cos(i*.46)*2)*1048576);}
                s.rates="接收 14.6 MB/s   ·   发送 4.1 MB/s";ctl.resume();
                text(page,s.code.substring(0,3)+" "+s.code.substring(3)).setText("382 617");
                text(page,"http://127.0.0.1").setText(h.getString(R.string.msg_backup)+"http://192.168.1.66:8787");
                text(page,h.getString(R.string.prep_both));shot(h,key+"on",false);
                ctl.pause();
                Shadows.shadowOf(RuntimeEnvironment.getApplication()).denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
                ctl.resume();
                text(page,h.getString(R.string.sharing_without_notice));
                text(page,s.code.substring(0,3)+" "+s.code.substring(3)).setText("382 617");
                text(page,"http://127.0.0.1").setText(h.getString(R.string.msg_backup)+"http://192.168.1.66:8787");
                shot(h,key+"notice",false);
                click(page,h.getString(R.string.sharing_without_notice));
                Intent settings=Shadows.shadowOf(h).getNextStartedActivity();
                assertEquals(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS,settings.getAction());
                assertEquals(h.getPackageName(),settings.getStringExtra(android.provider.Settings.EXTRA_APP_PACKAGE));
                ctl.pause();Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
                ctl.resume();
                assertNull(find(page,h.getString(R.string.sharing_without_notice)));
                assertSame(s,LanService.active);
                h.getSharedPreferences("local",0).edit().putInt("port",s.port()).commit();
                click(page,h.getString(R.string.msg_diagnostics));text(root(dialog()),h.getString(R.string.prep_both));
                text(root(dialog()),"http://127.0.0.1").setText("http://192.168.1.66:8787");
                shot(h,key+"linked",true);dialog().dismiss();
                refreshPreview(h,page,key);
                assertSame(s,LanService.active);text(page,s.code.substring(0,3)+" "+s.code.substring(3)).setText("382 617");
                text(page,"http://127.0.0.1").setText(h.getString(R.string.msg_backup)+"http://192.168.1.66:8787");
                assertEquals(expected,position(page,text(page,h.getString(R.string.msg_stop_sharing))));
                assertNull(find(page,h.getString(R.string.msg_start_sharing)));
                click(page,h.getString(R.string.msg_devices));shot(h,key+"devices",true);dialog().dismiss();
                click(page,h.getString(R.string.msg_shared_text));shot(h,key+"notes",true);dialog().dismiss();
                s.transfers.incrementAndGet();
                click(page,h.getString(R.string.msg_stop_sharing));
                shot(h,key+"stop",true);
                click(root(dialog()),h.getString(R.string.msg_keep_transferring));
                assertNull(Shadows.shadowOf(h).getNextStoppedService());
                click(page,h.getString(R.string.msg_stop_sharing));click(root(dialog()),h.getString(R.string.msg_stop_sharing));
                assertNotNull(Shadows.shadowOf(h).getNextStoppedService());
                ctl.pause();s.alias="";s.fingerprint="AA:BB:CC:DD";s.readOnly=true;ctl.resume();
                measure(page,h.dp(h.getResources().getConfiguration().screenWidthDp),0);
                assertEquals(expected,position(page,text(page,h.getString(R.string.msg_stop_sharing))));
                click(page,h.getString(R.string.msg_view_https_fingerprint));
                text(root(dialog()),"AA:BB:CC:DD");dialog().dismiss();
            }finally{LanService.active=null;}
        }
    }
    @Test @Config(qualifiers="zh-rCN-w1000dp-h640dp-land-xhdpi")
    public void tabletPanels()throws Exception{
        SharedPreferences prefs=prepare(false);
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();View page=home(h);
            click(page,"共享设置");Dialog form=dialog();View box=root(form);
            assertTrue(form.getWindow().getAttributes().width<=h.dp(536));
            measure(box,h.dp(536),h.dp(345));
            Rect save=position(box,text(box,"保存"));
            assertTrue(save.bottom<=box.getHeight()&&save.height()>=h.dp(48));
            click(box,"应用外观");click(root(dialog()),"深色");click(box,"空闲自动停止");
            click(root(dialog()),"空闲 15 分钟");click(box,"取消");
            assertEquals(1,prefs.getInt("theme",-1));assertEquals(30,prefs.getInt("idle",30));
            click(page,"可信 Wi-Fi");
            Dialog network=dialog();
            assertNotNull(find(root(network),"Wi-Fi"));
            network.dismiss();
            Intent mock=new Intent().setData(android.net.Uri.parse("content://test.local/settings"));
            h.onActivityResult(41,android.app.Activity.RESULT_OK,mock);
            text(root(dialog()),"导入简传设置");click(root(dialog()),"取消");
            ctl.pause();
            try(ShareServer server=new ShareServer(java.net.InetAddress.getByName("127.0.0.1"),8,new Fixture(),new HashMap<>())){
                LanService.active=server;ctl.resume();
                click(page,"文本中转");click(root(dialog()),"发送文字");
                Dialog compose=dialog();LinearLayout v=(LinearLayout)root(compose);
                ScrollView scroll=(ScrollView)v.getChildAt(1);
                EditText input=(EditText)((LinearLayout)scroll.getChildAt(0)).getChildAt(0);
                View submit=v.getChildAt(2);click(submit,"发送");assertTrue(compose.isShowing());
                input.setText("test 123");click(submit,"发送");assertFalse(compose.isShowing());
                assertEquals("test 123",server.notes.get(0));
                click(page,"文本中转");click(root(dialog()),"清空");
                assertTrue(server.notes.isEmpty());
                click(page,"管理设备");text(root(dialog()),"还没有已配对的电脑");dialog().dismiss();
            }finally{LanService.active=null;}
        }
    }
    private static EditText inputField(View v){
        if(v instanceof EditText)return (EditText)v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){
            EditText field=inputField(((ViewGroup)v).getChildAt(i));
            if(field!=null)return field;
        }
        return null;
    }
    private static View footer(View root){
        ViewGroup group=(ViewGroup)root;
        return group.getChildAt(group.getChildCount()-1);
    }
    @Test public void manageNetworksWithoutLocation(){
        SharedPreferences p=prepare(false);
        p.edit().putStringSet("nets",new HashSet<>(Arrays.asList("Garden","Office"))).putBoolean("restrict",true).commit();
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();View page=home(h);
            click(page,"可信 Wi-Fi");View manager=root(dialog());
            text(manager,"读取 Wi-Fi 名称");click(manager,"编辑");
            Dialog edit=dialog();View form=root(edit);EditText field=inputField(form);
            assertEquals("Garden",field.getText().toString());
            field.setText("Office");click(form,"完成");text(form,"已在可信列表中");assertTrue(edit.isShowing());
            field.setText("   ");click(form,"完成");text(form,"名称不能为空");assertTrue(edit.isShowing());
            field.setText("Garden_5G");click(form,"完成");text(manager,"Garden_5G");
            click(manager,"取消");assertTrue(p.getStringSet("nets",null).contains("Garden"));
            click(page,"可信 Wi-Fi");manager=root(dialog());
            click(manager,"编辑");form=root(dialog());inputField(form).setText("Studio");click(form,"完成");
            click(manager,"删除");click(footer(root(dialog())),"取消");text(manager,"Office");
            click(manager,"删除");click(footer(root(dialog())),"删除");assertNull(find(manager,"Office"));
            click(manager,"保存");assertEquals(Collections.singleton("Studio"),p.getStringSet("nets",null));
            click(page,"可信 Wi-Fi");manager=root(dialog());
            click(manager,"删除");click(footer(root(dialog())),"删除");click(manager,"保存");
            click(footer(root(dialog())),"保存");
            assertTrue(p.getStringSet("nets",null).isEmpty());assertTrue(p.getBoolean("restrict",false));
            assertFalse(LanService.trusted(h,p));
            click(page,"可信 Wi-Fi");manager=root(dialog());click(manager,"手动添加");
            form=root(dialog());inputField(form).setText("工作室");click(form,"完成");click(manager,"保存");
            assertEquals(Collections.singleton("工作室"),p.getStringSet("nets",null));
        }
    }
    @Test public void legacyHistoryRequiresExplicitSelection(){
        prepare(false);
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();samples(h);click(home(h),"传输记录");click(root(dialog()),"旅行短片.mp4");
            View pick=root(dialog());text(pick,"请选择原文件");click(footer(pick),"选择文件");
            Intent choose=Shadows.shadowOf(h).getNextStartedActivity();
            assertEquals(Intent.ACTION_OPEN_DOCUMENT,choose.getAction());
            assertTrue(choose.getBooleanExtra(Intent.EXTRA_LOCAL_ONLY,false));
            h.onActivityResult(42,android.app.Activity.RESULT_CANCELED,null);
            assertNull(Shadows.shadowOf(h).getNextStartedActivity());
        }
    }
    public static class DocumentStore extends ContentProvider {
        File file;
        final String id="primary:Documents/paper.pdf";
        @Override public boolean onCreate(){return true;}
        @Override public android.database.Cursor query(android.net.Uri uri,String[] columns,String sel,String[] args,String order){
            android.database.MatrixCursor cursor=new android.database.MatrixCursor(columns);
            if(file.exists()&&id.equals(android.provider.DocumentsContract.getDocumentId(uri)))
                cursor.addRow(new Object[]{id,file.getName(),"application/pdf",file.length(),file.lastModified()});
            return cursor;
        }
        @Override public String getType(android.net.Uri uri){return "application/pdf";}
        @Override public android.os.ParcelFileDescriptor openFile(android.net.Uri uri,String mode)throws FileNotFoundException{
            assertEquals("r",mode);assertEquals(id,android.provider.DocumentsContract.getDocumentId(uri));
            return android.os.ParcelFileDescriptor.open(file,android.os.ParcelFileDescriptor.MODE_READ_ONLY);
        }
        @Override public android.net.Uri insert(android.net.Uri uri,ContentValues v){throw new UnsupportedOperationException();}
        @Override public int update(android.net.Uri uri,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
        @Override public int delete(android.net.Uri uri,String s,String[] a){throw new UnsupportedOperationException();}
    }
    @Test public void singleFolderHistoryAndRevocation()throws Exception{
        SharedPreferences p=prepare(false);
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();PhoneState st=new PhoneState(h);
            DocumentStore docs=Robolectric.setupContentProvider(DocumentStore.class,PhoneFiles.LOCAL);
            docs.file=new File(h.getCacheDir(),"paper.pdf");
            try(OutputStream out=new FileOutputStream(docs.file)){out.write(57);}
            var fs=new PhoneFiles(h,android.net.Uri.parse(p.getString("tree","")));
            ShareServer.Entry e=fs.stat(new ShareServer.Entry(docs.id,"",false,0,0));
            String row="12-18 14:00  发送  paper.pdf";
            st.record("documents",row,fs,e);
            var uri=HistoryProvider.link(HistoryProvider.parse(st.get(HistoryProvider.INDEX)).getJSONObject(0),row);
            assertNotNull(uri);assertEquals("application/pdf",HistoryProvider.validate(h,uri));
            HistoryProvider provider=Robolectric.setupContentProvider(HistoryProvider.class,"lan.nearbox.history");
            try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(provider.openFile(uri,"r"))){assertEquals(57,in.read());}
            try{provider.openFile(uri.buildUpon().appendPath("other").build(),"r");fail("unexpected path");}
            catch(FileNotFoundException expected){}
            p.edit().putString("tree","").commit();
            try{provider.openFile(uri,"r");fail("tree no longer selected");}
            catch(FileNotFoundException expected){}
        }
    }
    @Implements(android.os.Environment.class)
    public static class StorageAccess extends org.robolectric.shadows.ShadowEnvironment {
        @Implementation public static boolean isExternalStorageManager(){return true;}
    }
    private static void waitUntil(java.util.function.BooleanSupplier condition)throws Exception{
        for(int i=0;i<260;i++){
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            if(condition.getAsBoolean())return;
            Thread.sleep(10);
        }
        fail("History action did not complete");
    }
    private static void verifyInstaller(Home h,android.net.Uri uri)throws Exception{
        waitUntil(()->Shadows.shadowOf(h).peekNextStartedActivity()!=null);
        Intent view=Shadows.shadowOf(h).getNextStartedActivity();
        assertEquals(Intent.ACTION_VIEW,view.getAction());assertEquals(uri,view.getData());
        assertEquals("application/vnd.android.package-archive",view.getType());
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION,view.getFlags());
        assertEquals(1,view.getClipData().getItemCount());
        assertEquals(uri,view.getClipData().getItemAt(0).getUri());
        assertNull(Shadows.shadowOf(h).getNextStartedActivity());
    }
    @Test @Config(shadows=StorageAccess.class) public void installApkLight()throws Exception{apkFlow(false,false);}
    @Test @Config(shadows=StorageAccess.class) public void installApkDark()throws Exception{apkFlow(true,false);}
    @Test @Config(shadows=StorageAccess.class,qualifiers="en-rUS-w360dp-h740dp-normal-long-port-xhdpi")
    public void installApkEnglish()throws Exception{apkFlow(true,true);}
    @Test @Config(shadows=StorageAccess.class,qualifiers="fr-rFR-w360dp-h740dp-normal-long-port-xhdpi") public void apkfr()throws Exception{apkFlow(true,true);}
    @Test @Config(shadows=StorageAccess.class,qualifiers="de-rDE-w360dp-h740dp-normal-long-port-xhdpi") public void apkde()throws Exception{apkFlow(true,true);}
    @Test @Config(shadows=StorageAccess.class,qualifiers="es-rES-w360dp-h740dp-normal-long-port-xhdpi") public void apkes()throws Exception{apkFlow(true,true);}
    @Test @Config(shadows=StorageAccess.class,qualifiers="ja-rJP-w360dp-h740dp-normal-long-port-xhdpi") public void apkja()throws Exception{apkFlow(true,true);}
    @Test @Config(shadows=StorageAccess.class,qualifiers="ko-rKR-w360dp-h740dp-normal-long-port-xhdpi") public void apkko()throws Exception{apkFlow(true,true);}
    private void apkFlow(boolean night,boolean en)throws Exception{
        prepare(night).edit().putBoolean(LanService.ALL,true).commit();
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();var pm=Shadows.shadowOf(h.getPackageManager());
            pm.setCanRequestPackageInstalls(false);
            var volume=new org.robolectric.shadows.StorageVolumeBuilder("primary",h.getCacheDir(),
                "Internal",android.os.Process.myUserHandle(),"mounted").setIsPrimary(true).setIsEmulated(true).build();
            Shadows.shadowOf(h.getSystemService(android.os.storage.StorageManager.class)).addStorageVolume(volume);
            DiskFiles fs=AllStorage.open(h);PhoneState st=new PhoneState(h);
            String file="Sample.APK";
            ShareServer.Entry apk=fs.create(fs.root(),file,false);
            try(OutputStream out=fs.write(apk)){out.write(1);}
            String row="12-19 14:32  接收  "+file;
            st.record("all",row,fs,apk);
            var uri=HistoryProvider.link(HistoryProvider.parse(st.get(HistoryProvider.INDEX)).getJSONObject(0),row);
            HistoryProvider provider=Robolectric.setupContentProvider(HistoryProvider.class,"lan.nearbox.history");
            assertEquals(HistoryProvider.APK,provider.getType(uri));
            assertNotEquals(HistoryProvider.APK,HistoryProvider.mime("sample.apk.txt"));
            click(home(h),h.getString(R.string.msg_transfer_log));Dialog log=dialog();
            click(root(log),file);
            waitUntil(()->ShadowDialog.getLatestDialog()!=log);
            Dialog ask=dialog();text(root(ask),h.getString(R.string.install_title));
            shot(h,(en?h.getResources().getConfiguration().getLocales().get(0).getLanguage()+"-":night?"dark-":"light-")+"apk",true);
            click(footer(root(ask)),h.getString(R.string.msg_cancel));
            assertNull(Shadows.shadowOf(h).getNextStartedActivity());
            for(int attempt=0;attempt<3;attempt++){
                pm.setCanRequestPackageInstalls(false);
                Dialog before=ShadowDialog.getLatestDialog();
                click(root(log),file);
                waitUntil(()->ShadowDialog.getLatestDialog()!=before);
                choose(h,R.string.install_open_settings);
                Intent settings=Shadows.shadowOf(h).getNextStartedActivity();
                assertEquals(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,settings.getAction());
                assertEquals("package:"+h.getPackageName(),settings.getDataString());
                pm.setCanRequestPackageInstalls(attempt!=0);
                if(attempt==2)try(OutputStream out=fs.write(apk)){out.write(new byte[]{2,3});}
                h.onActivityResult(43,attempt==0?Home.RESULT_OK:Home.RESULT_CANCELED,null);
                if(attempt==1){
                    verifyInstaller(h,uri);
                    h.onActivityResult(43,Home.RESULT_OK,null);
                    assertNull(Shadows.shadowOf(h).getNextStartedActivity());
                    click(root(log),file);verifyInstaller(h,uri);
                }else{
                    int expected=attempt==0?R.string.install_not_allowed:R.string.history_missing;
                    waitUntil(()->h.getString(expected).equals(org.robolectric.shadows.ShadowToast.getTextOfLatestToast()));
                    assertNull(Shadows.shadowOf(h).getNextStartedActivity());
                }
            }
        }
    }
    @Test @Config(shadows=StorageAccess.class) public void fileHistoryChooserAndReadGrant()throws Exception{
        SharedPreferences p=prepare(false);p.edit().putBoolean(LanService.ALL,true).commit();
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();
            var volume=new org.robolectric.shadows.StorageVolumeBuilder("primary",h.getCacheDir(),
                "Internal",android.os.Process.myUserHandle(),"mounted").setIsPrimary(true).setIsEmulated(true).build();
            Shadows.shadowOf(h.getSystemService(android.os.storage.StorageManager.class)).addStorageVolume(volume);
            DiskFiles fs=AllStorage.open(h);PhoneState st=new PhoneState(h);
            ShareServer.Entry a=fs.create(fs.root(),"a",true),b=fs.create(fs.root(),"b",true);
            ShareServer.Entry first=fs.create(a,"report.pdf",false),other=fs.create(b,"report.pdf",false);
            try(OutputStream out=fs.write(first)){out.write(12);}
            try(OutputStream out=fs.write(other)){out.write(34);}
            String row="12-18 14:00  接收  report.pdf";
            st.record("A",row,fs,first);st.record("B",row,fs,other);
            assertFalse(st.get("history").contains(h.getCacheDir().getName()));
            var data=HistoryProvider.parse(st.get(HistoryProvider.INDEX));
            var old=HistoryProvider.link(data.getJSONObject(1),row);
            var uri=HistoryProvider.link(data.getJSONObject(0),row);
            assertNotEquals(old,uri);assertFalse(uri.toString().contains(first.id));
            HistoryProvider provider=Robolectric.setupContentProvider(HistoryProvider.class,"lan.nearbox.history");
            try(android.database.Cursor c=provider.query(uri,null,null,null,null)){
                assertTrue(c.moveToFirst());assertEquals("report.pdf",c.getString(0));assertEquals(1,c.getLong(1));
            }
            assertEquals("application/pdf",HistoryProvider.validate(h,uri));
            try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(provider.openFile(old,"r"))){assertEquals(12,in.read());}
            try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(provider.openFile(uri,"r"))){assertEquals(34,in.read());}
            try{provider.openFile(uri,"rw");fail("must be read only");}catch(FileNotFoundException expected){}
            click(home(h),"传输记录");click(root(dialog()),"report.pdf");
            Intent chosen=null;
            for(int i=0;i<150&&chosen==null;i++){
                Thread.sleep(12);Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
                chosen=Shadows.shadowOf(h).getNextStartedActivity();
            }
            assertNotNull(chosen);assertEquals(Intent.ACTION_CHOOSER,chosen.getAction());
            Intent view=chosen.getParcelableExtra(Intent.EXTRA_INTENT);
            assertEquals(Intent.ACTION_VIEW,view.getAction());assertEquals(uri,view.getData());assertEquals("application/pdf",view.getType());
            assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION,view.getFlags());
            assertEquals(uri,view.getClipData().getItemAt(0).getUri());
            assertEquals(row,st.webHistory("B",false));
            assertEquals("",st.webHistory("B",true));
            assertEquals(row,st.webHistory("A",false));
            assertNull(provider.getType(uri));
            assertEquals(old,HistoryProvider.link(HistoryProvider.parse(st.get(HistoryProvider.INDEX)).getJSONObject(0),row));
            try(var input=provider.openFile(old,"r")){assertNotNull(input);}
            st.record("B",row,fs,other);
            uri=HistoryProvider.link(HistoryProvider.parse(st.get(HistoryProvider.INDEX)).getJSONObject(0),row);
            try(OutputStream out=fs.write(other)){out.write(new byte[]{2,3});}
            try{provider.openFile(uri,"r");fail("changed");}catch(FileNotFoundException expected){}
            p.edit().putBoolean(LanService.ALL,false).commit();
            try{provider.openFile(old,"r");fail("scope changed");}catch(FileNotFoundException expected){}
            p.edit().putBoolean(LanService.ALL,true).commit();
            fs.discard(first);
            try{provider.openFile(old,"r");fail("deleted");}catch(FileNotFoundException expected){}
            st.put("history","");assertEquals("",st.get(HistoryProvider.INDEX));
            assertNull(provider.getType(old));
        }
    }
    @Test public void clearLocalOnlyAfterConfirmation(){
        prepare(false);
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();samples(h);
            PhoneState st=new PhoneState(h);String old=st.get("history");
            click(home(h),"传输记录");Dialog panel=dialog();
            click(root(panel),h.getString(R.string.log_clear_all));
            click(footer(root(dialog())),h.getString(R.string.msg_cancel));
            assertTrue(panel.isShowing());assertEquals(old,st.get("history"));
            click(root(panel),h.getString(R.string.log_clear_all));
            click(footer(root(dialog())),h.getString(R.string.msg_clear));
            assertEquals("",st.get("history"));assertEquals("",st.get(HistoryProvider.INDEX));
            text(root(dialog()),h.getString(R.string.msg_no_records_yet));
        }
    }
    @Test public void saveCancelAndValidate(){
        SharedPreferences prefs=prepare(false);
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();View page=home(h);
            click(page,"共享设置");Dialog settings=dialog();View box=root(settings);
            assertFalse(prefs.getBoolean("readonly",false));
            click(box,"只读共享");click(box,"取消");
            assertFalse(prefs.getBoolean("readonly",false));
            click(page,"共享设置");settings=dialog();box=root(settings);
            EditText port=(EditText)text(box,"8787");
            port.setText("80");click(box,"保存");assertTrue(settings.isShowing());
            text(box,"端口范围");assertEquals(8787,prefs.getInt("port",0));
            ViewGroup form=(ViewGroup)port.getParent();
            EditText local=(EditText)form.getChildAt(form.indexOfChild(port)-3);
            click(box,"随机局域网名");String candidate=local.getText().toString();
            assertTrue(candidate.matches("jc[a-z2-9]{3}"));assertEquals("80",port.getText().toString());
            click(box,"随机端口");int savedPort=Integer.parseInt(port.getText().toString());
            assertTrue(savedPort>=9000&&savedPort<10000);assertEquals(candidate,local.getText().toString());
            text(box,"http://"+candidate+".local:"+savedPort);click(box,"使用 HTTPS");
            text(box,"https://"+candidate+".local:"+savedPort);assertEquals("jc",prefs.getString("label",""));
            click(box,"只读共享");click(box,"回收站清理");
            click(root(dialog()),"超过 7 天");click(box,"保存");
            click(root(dialog()),"取消");assertTrue(settings.isShowing());
            assertEquals(0,prefs.getInt("retention",0));click(box,"保存");click(root(dialog()),"确认");
            assertFalse(settings.isShowing());assertEquals(7,prefs.getInt("retention",0));
            assertEquals(candidate,prefs.getString("label",""));assertEquals(savedPort,prefs.getInt("port",0));assertTrue(prefs.getBoolean("readonly",false));
            click(page,"传输记录");text(root(dialog()),"暂无记录");dialog().dismiss();
            click(page,"流量统计");text(root(dialog()),"暂无流量");dialog().dismiss();
        }
    }
}
