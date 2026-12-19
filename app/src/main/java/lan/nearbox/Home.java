package lan.nearbox;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.view.*;
import android.widget.*;
import static lan.nearbox.LanService.*;

public final class Home extends Activity {
    private static final int INK=0xff172742,BLUE=0xff285be8,GREY=0xff566883,WHITE=Color.WHITE;
    private LinearLayout page;
    private SharedPreferences prefs;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private String last="";
    private final Runnable ticker=new Runnable(){
        public void run(){render();ui.postDelayed(this,600);}
    };
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private <T extends View>T add(LinearLayout parent,T v,int width,int height,int margin){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width,height);lp.topMargin=dp(margin);
        parent.addView(v,lp);return v;
    }
    private LinearLayout panel(LinearLayout parent,int top,int pad){
        LinearLayout l=add(parent,new LinearLayout(this),-1,-2,top);
        l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));return l;
    }
    private TextView label(LinearLayout parent,String s,int size,int color,int margin,boolean bold){
        TextView t=add(parent,new TextView(this),-1,-2,margin);
        t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(false);
        t.setLineSpacing(dp(3),1);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;
    }
    private void button(LinearLayout p,String title,int bg,int fg,View.OnClickListener click){
        TextView b=label(p,title,16,fg,16,true);
        b.setGravity(Gravity.CENTER);b.setMinHeight(dp(54));b.setBackground(shape(bg,16));
        b.setOnClickListener(click);b.setFocusable(true);
        b.setOnTouchListener((v,e)->{v.setAlpha(e.getAction()==MotionEvent.ACTION_DOWN?.72f:1f);return false;});
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences(PREFS,0);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xfff2f6fd);scroll.setFillViewport(true);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
        });
        page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20),dp(24),dp(20),dp(32));scroll.addView(page);
        setContentView(scroll);
    }
    @Override protected void onResume(){super.onResume();last="";ticker.run();}
    @Override protected void onPause(){ui.removeCallbacks(ticker);super.onPause();}
    private void choose(){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.putExtra(Intent.EXTRA_LOCAL_ONLY,true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|
          Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try{startActivityForResult(intent,5);}catch(Exception e){message="未找到系统文件选择器";render();}
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req!=5 || result!=RESULT_OK || data==null || data.getData()==null)return;
        Uri tree=data.getData();
        if(!PhoneFiles.LOCAL.equals(tree.getAuthority())){
            message="请从系统文件选择器的内部存储或 SD 卡中选择文件夹";return;
        }
        int flags=Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
        try{
            getContentResolver().takePersistableUriPermission(tree,flags);
            String old=prefs.getString(TREE,"");
            prefs.edit().putString(TREE,tree.toString()).apply();
            if(!old.isEmpty() && !tree.toString().equals(old)){
                try{getContentResolver().releasePersistableUriPermission(Uri.parse(old),flags);}catch(Exception ignored){}
            }
            message="";
        }catch(Exception e){message="未获得读写权限，请重新选择";}
    }
    private void begin(){
        if(starting || active!=null)return;
        message="";starting=true;
        try{startForegroundService(new Intent(this,LanService.class));}
        catch(Exception e){starting=false;message="启动失败，请保持应用在前台重试";}
        render();
    }
    private void requestStart(){
        String permission="android.permission.POST_NOTIFICATIONS";
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(permission)!=PackageManager.PERMISSION_GRANTED &&
          !prefs.getBoolean("asked",false)){
            prefs.edit().putBoolean("asked",true).apply();
            requestPermissions(new String[]{permission},8);
        }else begin();
    }
    @Override public void onRequestPermissionsResult(int request,String[] names,int[] grants){
        super.onRequestPermissionsResult(request,names,grants);
        if(request==8)begin();
    }
    private void render(){
        ShareServer s=active;
        String saved=prefs.getString(TREE,"");
        boolean on=s!=null, chosen=!saved.isEmpty();
        String state=saved+starting+message+(on?s.host+s.code+s.received.get():"");
        if(state.equals(last))return;last=state;
        page.removeAllViews();
        LinearLayout bar=panel(page,0,0);bar.setOrientation(LinearLayout.HORIZONTAL);bar.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=add(bar,new ImageView(this),dp(42),dp(42),0);logo.setImageResource(R.drawable.icon);
        TextView title=label(bar,"  近传",25,INK,0,true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        TextView badge=label(bar,on?"●  共享中":starting?"正在启动":"●  未共享",13,on?0xff067558:GREY,0,true);
        badge.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));badge.setPadding(dp(12),dp(7),dp(12),dp(7));
        badge.setBackground(shape(on?0xffdaf5e9:0xffe5ebf5,30));
        LinearLayout hero=panel(page,22,21);
        GradientDrawable grad=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{BLUE,0xff173fae});
        grad.setCornerRadius(dp(24));hero.setBackground(grad);
        int pale=0xffdbe6ff;
        if(on){
            label(hero,"在电脑浏览器中打开",14,pale,0,false);
            TextView url=label(hero,"http://"+s.host,22,WHITE,8,true);
            url.setMaxLines(1);url.setAutoSizeTextTypeUniformWithConfiguration(10,22,1,1);
            url.setMinHeight(dp(32));url.setTextIsSelectable(true);
            label(hero,"本次配对码",14,pale,19,false);
            TextView pin=label(hero,s.code.substring(0,3)+" "+s.code.substring(3),36,WHITE,4,true);
            pin.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);pin.setLetterSpacing(.08f);
            label(hero,"已接收 "+s.received.get()+" 个文件  ·  空闲 30 分钟后停止",13,pale,14,false);
        }else{
            label(hero,"手机和电脑，轻松互传",23,WHITE,0,true);
            label(hero,"连接同一 Wi-Fi，在电脑浏览器里浏览手机文件，拖入即可上传。",15,pale,10,false);
            button(hero,starting?"正在启动…":chosen?"开启共享":"选择共享文件夹",WHITE,BLUE,
                v->{if(!starting){if(chosen)requestStart();else choose();}});
        }
        if(!message.isEmpty())label(page,message,14,0xffad4325,16,true);
        LinearLayout folder=panel(page,16,18);folder.setBackground(shape(WHITE,20));
        label(folder,"共享文件夹",14,GREY,0,false);
        String name=chosen?DocumentsContract.getTreeDocumentId(Uri.parse(saved)).replace("primary:","内部存储 / "):"尚未选择";
        label(folder,name,17,INK,7,true);
        if(chosen && !on && !starting)button(folder,"更换文件夹",0xffedf3ff,BLUE,v->choose());
        if(on)button(page,"停止共享",0xff192b4a,WHITE,v->{
            if(s.transfers.get()>0)new AlertDialog.Builder(this).setTitle("停止正在进行的传输？")
              .setMessage("未完成的传输将中断。").setNegativeButton("继续传输",null)
              .setPositiveButton("停止共享",(d,w)->stopService(new Intent(this,LanService.class))).show();
            else stopService(new Intent(this,LanService.class));
        });
        label(page,on?"连接提示":"使用提示",16,INK,23,true);
        label(page,on?"电脑可用网线连接同一路由器。输入完整的 http:// 地址，配对后即可访问。":"建议在「文档」中新建一个文件夹。电脑只能访问你选中的文件夹及其子目录。",14,GREY,8,false);
        label(page,"传输使用未加密的 HTTP，请只在可信的私人网络中开启，用完及时停止。",14,GREY,10,false);
    }
}
