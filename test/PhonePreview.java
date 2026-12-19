package lan.nearbox;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import java.io.*;
import java.util.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="zh-rCN-w420dp-h940dp-normal-long-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PhonePreview {
 @Test public void launcher()throws Exception{
  var context=RuntimeEnvironment.getApplication();
  var icon=context.getDrawable(R.mipmap.launcher);
  Bitmap b=Bitmap.createBitmap(216,216,Bitmap.Config.ARGB_8888);
  icon.setBounds(0,0,216,216);icon.draw(new Canvas(b));
  try(OutputStream out=new FileOutputStream("launcher31.png")){b.compress(Bitmap.CompressFormat.PNG,100,out);}
  int green=0;
  for(int x=0;x<216;x++)for(int y=0;y<216;y++){
    int color=b.getPixel(x,y);
    if(Color.alpha(color)>200 && Color.green(color)-Color.red(color)>80)green++;
  }
  org.junit.Assert.assertTrue("Missing green arrow: "+green,green>1200);
 }
 @Test public void render()throws Exception{render(false);}
 @Test @Config(qualifiers="en-rUS-w420dp-h940dp-normal-long-port-xhdpi") public void english()throws Exception{render(true);}
 private void render(boolean en)throws Exception{
  var context=RuntimeEnvironment.getApplication();
  var prefs=context.getSharedPreferences("local",0);
  var tree=android.provider.DocumentsContract.buildTreeDocumentUri(PhoneFiles.LOCAL,"primary:Documents/Transfer");
  prefs.edit().putString("tree",tree.toString()).putString("label","pad").putInt("port",8888).putString("device",en?"Lenovo Yoga Pad Pro":"联想 Yoga Pad Pro").commit();
  try(ShareServer s=new ShareServer(java.net.InetAddress.getByName("127.0.0.1"),8,new Fixture(),new HashMap<>())){
   LanService.active=s;s.alias="pad.local:8888";s.label="pad";s.devices.put("test","192.168.31.10");s.received.set(32);
   s.rates="接收 18.6 MB/s   ·   发送 6.2 MB/s";
   new PhoneState(context).sample(1744830464,541065216);
   for(int i=0;i<60;i++){
    s.chart[0][i]=(long)((12+Math.sin(i*.27)*4+Math.sin(i*1.5)*1.8+Math.sin(i*.1)*2)*1048576);
    s.chart[1][i]=(long)((5+Math.cos(i*.38)*2+Math.sin(i*2)*.9)*1048576);
   }
   for(int theme:new int[]{1,2}){
    prefs.edit().putInt("theme",theme).commit();
    try(var ctl=Robolectric.buildActivity(Home.class).setup()){
      Home home=ctl.get();
      ScrollView root=(ScrollView)((ViewGroup)home.findViewById(android.R.id.content)).getChildAt(0);
      View page=root.getChildAt(0);
      // Demo identifiers, never use real addresses, credentials or private file data.
      AndroidTest.find(page,"http://127.0.0.1").setText((en?"Backup  ":"备用  ")+"http://192.168.31.191:8888");
      AndroidTest.find(page,s.code.substring(0,3)+" "+s.code.substring(3)).setText("736 215");
      int w=840;
      page.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
      int h=page.getMeasuredHeight();page.layout(0,0,w,h);
      Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
      c.drawColor(theme==1?0xfff2f6fd:0xff10192a);page.draw(c);
      try(OutputStream out=new FileOutputStream((en?"en-phone":"phone")+theme+".png")){b.compress(Bitmap.CompressFormat.PNG,100,out);}
      b.recycle();
    }
   }
  }finally{LanService.active=null;}
 }
}

