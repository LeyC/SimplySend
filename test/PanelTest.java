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
        try(OutputStream out=new FileOutputStream("ui312-"+name+".png")){b.compress(Bitmap.CompressFormat.PNG,100,out);}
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
    @Test public void previewLight()throws Exception{preview(false,false);}
    @Test public void previewDark()throws Exception{preview(true,false);}
    @Test @Config(qualifiers="en-rUS-w360dp-h740dp-normal-long-port-xhdpi") public void englishSmall()throws Exception{preview(true,true);}
    private void preview(boolean night,boolean en)throws Exception{
        prepare(night);
        String key=en?"en-":night?"dark-":"light-";
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();View page=home(h);samples(h);
            shot(h,key+"off",false);
            Rect expected=position(page,text(page,h.getString(R.string.msg_start_sharing)));
            assertTrue(expected.height()>=h.dp(48));
            int[] ids={R.string.msg_sharing_settings,R.string.msg_transfer_log,R.string.msg_data_usage_2,R.string.msg_language,R.string.msg_diagnostics};
            String[] names={"settings","history","traffic","language","diagnostics"};
            for(int i=0;i<names.length;i++){
                click(page,i==3?"中 / EN":h.getString(i==0?R.string.msg_settings:ids[i]));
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
            ctl.pause();
            try(ShareServer s=new ShareServer(java.net.InetAddress.getByName("127.0.0.1"),8,new Fixture(),new HashMap<>())){
                LanService.active=s;s.alias="jc.local:8787";s.devices.put("demo","192.168.1.12");
                s.notes.add("旅行记录 · Summer");s.received.set(8);
                for(int i=0;i<60;i++){s.chart[0][i]=(long)((11+Math.sin(i*.22)*3+Math.sin(i*.69)*1.9)*1048576);s.chart[1][i]=(long)((4+Math.cos(i*.46)*2)*1048576);}
                s.rates="接收 14.6 MB/s   ·   发送 4.1 MB/s";ctl.resume();
                text(page,s.code.substring(0,3)+" "+s.code.substring(3)).setText("382 617");
                text(page,"http://127.0.0.1").setText(h.getString(R.string.msg_backup)+"http://192.168.1.66:8787");
                shot(h,key+"on",false);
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
            click(box,"平板");click(box,"只读共享");click(box,"回收站清理");
            click(root(dialog()),"超过 7 天");click(box,"保存");
            click(root(dialog()),"取消");assertTrue(settings.isShowing());
            assertEquals(0,prefs.getInt("retention",0));click(box,"保存");click(root(dialog()),"确认");
            assertFalse(settings.isShowing());assertEquals(7,prefs.getInt("retention",0));
            assertEquals(8888,prefs.getInt("port",0));assertTrue(prefs.getBoolean("readonly",false));
            click(page,"传输记录");text(root(dialog()),"暂无记录");dialog().dismiss();
            click(page,"流量统计");text(root(dialog()),"暂无流量");dialog().dismiss();
        }
    }
}
