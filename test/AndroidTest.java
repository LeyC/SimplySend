package lan.nearbox;

import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import android.provider.DocumentsContract;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="zh-rCN")
public class AndroidTest {
    static TextView find(View v,String s){
        if(v instanceof TextView && ((TextView)v).getText().toString().contains(s))return (TextView)v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                TextView t=find(g.getChildAt(i),s); if(t!=null)return t;
            }
        }
        return null;
    }
    @Test public void homeAndPicker() throws Exception{
        try(var controller=Robolectric.buildActivity(Home.class).setup()){
            Home home=controller.get();
            var volume=new org.robolectric.shadows.StorageVolumeBuilder("primary",home.getCacheDir(),
                "Internal",android.os.Process.myUserHandle(),"mounted").setIsPrimary(true).setIsEmulated(true).build();
            Shadows.shadowOf(home.getSystemService(android.os.storage.StorageManager.class)).addStorageVolume(volume);
            assertEquals("lan.nearbox",home.getPackageName());
            assertTrue(home.getAssets().open("index.html").read()>0);
            View page=home.getWindow().getDecorView();
            find(page,"选择共享文件夹").performClick();
            Intent pick=Shadows.shadowOf(home).getNextStartedActivity();
            assertEquals(Intent.ACTION_OPEN_DOCUMENT_TREE,pick.getAction());
            assertTrue(pick.getBooleanExtra(Intent.EXTRA_LOCAL_ONLY,false));
            controller.pause();
            home.getSharedPreferences(LanService.PREFS,0).edit().putString(LanService.TREE,
                DocumentsContract.buildTreeDocumentUri(PhoneFiles.LOCAL,"primary:Documents/Transfer").toString()).commit();
            controller.resume();
            assertNotNull(find(page,"Documents/Transfer"));
            assertNotNull(find(page,"开启共享"));
            assertNotNull(find(page,"更换文件夹"));
            find(page,"切换到全部共享存储").performClick();
            Intent settings=Shadows.shadowOf(home).getNextStartedActivity();
            assertEquals(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,settings.getAction());
            assertEquals("package:lan.nearbox",settings.getDataString());
            assertNotNull(find(page,"授权访问所有文件"));
            find(page,"切换到单个文件夹").performClick();
            assertNotNull(find(page,"Documents/Transfer"));
            controller.pause();
            try(ShareServer s=new ShareServer(java.net.InetAddress.getByName("127.0.0.1"),8,
                    new Fixture(),new java.util.HashMap<>())){
                LanService.active=s;
                s.alias="jc.local:"+s.port();
                controller.resume();
                assertNotNull(find(page,"http://"+s.alias));
                assertNotNull(find(page,"接收 0 KB/s"));
                s.incoming.addAndGet(1048576);s.outgoing.addAndGet(524288);
                s.sample();
                assertTrue(s.rates.contains("发送 "));
                assertFalse(s.rates.contains("接收 0 KB/s"));
                assertEquals(0L,s.incoming.get());assertEquals(0L,s.outgoing.get());
                TextView address=find(page,"http://"+s.host);
                assertNotNull(address);
                assertNotNull(find(page,s.code.substring(0,3)+" "+s.code.substring(3)));
                assertNull(find(page,"更换文件夹"));
                find(page,"停止共享").performClick();
                assertEquals(LanService.class.getName(),
                    Shadows.shadowOf(home).getNextStoppedService().getComponent().getClassName());
            }finally{LanService.active=null;}
        }
    }
    @Test public void notification() throws Exception{
        var controller=Robolectric.buildService(LanService.class).create();
        LanService service=controller.get();
        var method=LanService.class.getDeclaredMethod("foreground");
        method.setAccessible(true);method.invoke(service);
        assertNotNull(Shadows.shadowOf(service).getLastForegroundNotification());
        controller.destroy();
    }
    @Test public void settingsDialog(){
        try(var controller=Robolectric.buildActivity(Home.class).setup()){
            Home home=controller.get();
            find(home.getWindow().getDecorView(),"共享设置").performClick();
            android.app.Dialog dialog=org.robolectric.shadows.ShadowDialog.getLatestDialog();
            assertTrue(dialog.isShowing());
            find(dialog.getWindow().getDecorView(),"使用 HTTPS").performClick();
            find(dialog.getWindow().getDecorView(),"保存").performClick();
            assertFalse(dialog.isShowing());
            assertTrue(home.getSharedPreferences(LanService.PREFS,0).getBoolean("tls",false));
        }
    }
}

