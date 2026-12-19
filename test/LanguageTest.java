package lan.nearbox;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import android.app.*;
import android.view.View;
import android.widget.*;
import android.os.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class LanguageTest {
    @Test @Config(qualifiers="en-rUS") public void englishAndSwitch(){
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();
            View decor=h.getWindow().getDecorView();
            assertEquals("Simply Send",h.getString(R.string.app_name));
            assertNotNull(AndroidTest.find(decor,"Simply Send"));
            assertNotNull(AndroidTest.find(decor,"Select a folder"));
            assertNotNull(AndroidTest.find(decor,"Trusted Wi-Fi"));
            assertNotNull(AndroidTest.find(decor,"Settings   ·   jc.local:8787"));
            assertTrue(new PhoneState(h).counters(true).contains("Today"));
            assertEquals("12-11 14:06  Received  简传.txt",Lang.history(h,"12-11 14:06  接收  简传.txt"));
            assertEquals(0,Lang.mode(h));
            AndroidTest.find(decor,"EN ▾").performClick();
            Dialog dialog=org.robolectric.shadows.ShadowDialog.getLatestDialog();
            View menu=dialog.getWindow().getDecorView();
            assertTrue(AndroidTest.find(menu,"Follow system").isSelected());
            assertNotNull(AndroidTest.find(menu,"English"));
            ((View)AndroidTest.find(menu,"简体中文").getParent()).performClick();
            assertFalse(dialog.isShowing());
            assertEquals(1,Lang.mode(h));
            Lang.choose(h,2);assertEquals(2,Lang.mode(h));
            for(int i=3;i<=7;i++){
                Lang.choose(h,i);assertEquals(i,Lang.mode(h));
            }
            Lang.choose(h,0);assertEquals(0,Lang.mode(h));
        }
    }
    @Test @Config(qualifiers="zh-rCN") public void chinese(){
        try(var ctl=Robolectric.buildActivity(Home.class).setup()){
            Home h=ctl.get();
            assertEquals("简传",h.getString(R.string.app_name));
            assertNotNull(AndroidTest.find(h.getWindow().getDecorView(),"简传"));
            assertNotNull(h.getDrawable(R.mipmap.launcher));
            assertNotNull(h.getDrawable(R.drawable.celadon));
            assertEquals("跟随系统",h.getString(R.string.msg_system_language));
        }
    }
}

