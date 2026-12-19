package lan.nearbox;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import static lan.nearbox.LanService.*;

public final class Home extends Activity {
    private int INK=0xff172742,GREY=0xff566883,card=Color.WHITE,back=0xfff2f6fd;
    private static final int BLUE=0xff285be8,WHITE=Color.WHITE;
    private LinearLayout page;
    private SharedPreferences prefs;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private String last="";
    private TextView flow;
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
        boolean night=(getResources().getConfiguration().uiMode&48)==32;
        if(night){INK=0xffedf3ff;GREY=0xffbbcae5;back=0xff10192a;card=0xff1e2a40;}
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(back);scroll.setFillViewport(true);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        getWindow().getDecorView().setSystemUiVisibility(night?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setStatusBarColor(back);getWindow().setNavigationBarColor(back);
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
    private void authorize(){
        if(Build.VERSION.SDK_INT<30){
            requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE},9);
            return;
        }
        try{
            startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:"+getPackageName())));
        }catch(Exception e){
            try{startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));}
            catch(Exception ignored){message="请在系统设置的「所有文件访问权限」中允许近传";}
        }
    }
    private void scope(boolean all){
        if(active!=null || starting)return;
        prefs.edit().putBoolean(ALL,all).apply();
        message="";render();
        if(all && !AllStorage.granted(this))authorize();
        if(!all && prefs.getString(TREE,"").isEmpty())choose();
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
    private EditText input(LinearLayout group,String hint,String value){
        EditText t=add(group,new EditText(this),-1,-2,6);t.setSingleLine(true);t.setHint(hint);t.setText(value);return t;
    }
    private void settings(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(22),dp(10),dp(22),dp(16));
        int ink=0xff263655;
        label(box,"局域网名称 · 例 jc → jc.local",13,ink,4,false);
        EditText name=input(box,"jc",prefs.getString("label","jc"));
        label(box,"端口 · 1024 – 65535",13,ink,10,false);
        EditText port=input(box,"8787",""+prefs.getInt("port",8787));port.setInputType(2);
        label(box,"自动停止",13,ink,10,false);
        Spinner idle=add(box,new Spinner(this),-1,dp(48),2);
        int[] minutes={15,30,60,0};
        idle.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,
            new String[]{"空闲 15 分钟","空闲 30 分钟","空闲 1 小时","不按空闲时间停止"}));
        for(int i=0;i<4;i++)if(minutes[i]==prefs.getInt("idle",30))idle.setSelection(i);
        CheckBox autoStop=add(box,new CheckBox(this),-1,-2,8);
        autoStop.setText("所有电脑断开 90 秒后停止共享");
        autoStop.setChecked(prefs.getBoolean("stopOnExit",false));
        label(box,"按网页心跳判断。浏览器休眠也可能触发，传输时不停止。",12,ink,3,false);
        CheckBox tls=add(box,new CheckBox(this),-1,-2,10);tls.setText("使用 HTTPS 加密连接");tls.setChecked(prefs.getBoolean("tls",false));
        label(box,"自签名证书需核对手机上的 SHA-256 指纹。更改协议后请更新电脑书签。",13,ink,4,false);
        ScrollView wrap=new ScrollView(this);wrap.addView(box);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("共享设置").setView(wrap).setPositiveButton("保存",null).setNegativeButton("取消",null).show();
        d.getButton(-1).setOnClickListener(v->{
            String domain=name.getText().toString().trim().toLowerCase(java.util.Locale.US);
            if(!domain.matches("[a-z][a-z0-9]{0,23}")){name.setError("以英文字母开头，限 24 位字母或数字");return;}
            int n=0;try{n=Integer.parseInt(port.getText().toString());}catch(Exception ignored){}
            if(n<1024||n>65535){port.setError("端口范围 1024 – 65535");return;}
            prefs.edit().putString("label",domain).putInt("port",n).putBoolean("tls",tls.isChecked())
                .putInt("idle",minutes[idle.getSelectedItemPosition()]).putBoolean("stopOnExit",autoStop.isChecked()).apply();
            d.dismiss();last="";render();
        });
    }
    private void showText(String title,String text){
        AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setMessage(text.isEmpty()?"暂无记录":text).setPositiveButton("关闭",null).show();
        TextView content=d.findViewById(android.R.id.message);if(content!=null)content.setTextIsSelectable(true);
    }
    private void devices(ShareServer s){
        java.util.ArrayList<String> ids=new java.util.ArrayList<>(s.devices.keySet());
        String[] names=new String[ids.size()+1];
        for(int i=0;i<ids.size();i++)names[i]="断开  "+s.devices.get(ids.get(i));
        names[ids.size()]="清除此范围的所有免配对授权";
        new AlertDialog.Builder(this).setTitle("已配对会话").setItems(names,(d,n)->{
            if(n==ids.size())s.forget();else s.revoke(ids.get(n));
        }).setNegativeButton("返回",null).show();
    }
    private void notes(ShareServer s){
        String[] lines=s.notes.toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle("文本中转 · 点击复制").setItems(lines,(d,n)->{
            getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("近传",lines[n]));
            Toast.makeText(this,"已复制",Toast.LENGTH_SHORT).show();
        }).setPositiveButton("发送文字",(d,n)->{
            EditText input=new EditText(this);input.setHint("输入或粘贴文字");input.setMaxLines(8);
            input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(16000)});
            new AlertDialog.Builder(this).setTitle("发送到已配对的电脑").setView(input).setPositiveButton("发送",(a,b)->{
                if(input.length()>0){s.notes.add(0,input.getText().toString());if(s.notes.size()>30)s.notes.remove(s.notes.size()-1);}
            }).setNegativeButton("取消",null).show();
        }).setNeutralButton("清空",(d,n)->s.notes.clear()).setNegativeButton("返回",null).show();
    }
    private void render(){
        ShareServer s=active;
        String saved=prefs.getString(TREE,"");
        boolean all=prefs.getBoolean(ALL,false);
        boolean on=s!=null, chosen=all?AllStorage.granted(this):!saved.isEmpty();
        String alias=on?s.alias:"";
        String state=saved+starting+message+all+chosen+(on?s.host+alias+s.code+s.received.get()+"/"+s.devices.size()+"/"+s.notes.size():"");
        if(state.equals(last)){if(on&&flow!=null)flow.setText(s.rates);return;}last=state;
        page.removeAllViews();
        LinearLayout bar=panel(page,0,0);bar.setOrientation(LinearLayout.HORIZONTAL);bar.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=add(bar,new ImageView(this),dp(42),dp(42),0);logo.setImageResource(R.drawable.icon);
        TextView title=label(bar,"  近传",25,INK,0,true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        TextView badge=label(bar,on?"●  共享中":starting?"正在启动":"●  未共享",13,on?0xff067558:0xff46587b,0,true);
        badge.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));badge.setPadding(dp(12),dp(7),dp(12),dp(7));
        badge.setBackground(shape(on?0xffdaf5e9:0xffe5ebf5,30));
        LinearLayout hero=panel(page,22,21);
        GradientDrawable grad=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{BLUE,0xff173fae});
        grad.setCornerRadius(dp(24));hero.setBackground(grad);
        int pale=0xffdbe6ff;
        if(on){
            label(hero,"在电脑浏览器中打开",14,pale,0,false);
            TextView url=label(hero,s.scheme+(alias.isEmpty()?s.host:alias),22,WHITE,8,true);
            url.setMaxLines(1);url.setAutoSizeTextTypeUniformWithConfiguration(10,22,1,1);
            url.setMinHeight(dp(32));url.setTextIsSelectable(true);
            if(!alias.isEmpty()){
                TextView fallback=label(hero,"备用  "+s.scheme+s.host,15,pale,5,false);
                fallback.setTextIsSelectable(true);
            }
            label(hero,"本次配对码",14,pale,19,false);
            TextView pin=label(hero,s.code.substring(0,3)+" "+s.code.substring(3),36,WHITE,4,true);
            pin.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);pin.setLetterSpacing(.08f);
            int mins=prefs.getInt("idle",30);
            flow=label(hero,s.rates,14,WHITE,14,true);
            label(hero,"已接收 "+s.received.get()+" 个文件  ·  "+(mins==0?"手动停止":"空闲 "+mins+" 分钟后停止"),13,pale,14,false);
            if(!s.fingerprint.isEmpty())button(hero,"查看 HTTPS 证书指纹",WHITE,BLUE,v->showText("证书 SHA-256",s.fingerprint));
        }else{
            label(hero,"手机和电脑，轻松互传",23,WHITE,0,true);
            label(hero,"连接同一 Wi-Fi，在电脑浏览器里浏览手机文件，拖入即可上传。",15,pale,10,false);
            button(hero,starting?"正在启动…":chosen?"开启共享":all?"授权访问所有文件":"选择共享文件夹",WHITE,BLUE,
                v->{if(!starting){if(chosen)requestStart();else if(all)authorize();else choose();}});
        }
        if(!message.isEmpty())label(page,message,14,0xffad4325,16,true);
        LinearLayout folder=panel(page,16,18);folder.setBackground(shape(card,20));
        label(folder,"共享范围",14,GREY,0,false);
        String name=all?"全部共享存储":chosen?DocumentsContract.getTreeDocumentId(Uri.parse(saved)).replace("primary:","内部存储 / "):"尚未选择";
        label(folder,name,17,INK,7,true);
        if(all)label(folder,"内部存储、已挂载的存储卡和应用公开文件。不包含应用私有数据。",14,GREY,8,false);
        if(!on && !starting){
            button(folder,all?"切换到单个文件夹":"切换到全部共享存储",0xffedf3ff,BLUE,v->scope(!all));
            if(!all && chosen)button(folder,"更换文件夹",0xfff4f6fa,0xff46587b,v->choose());
        }
        if(on)button(page,"停止共享",0xff192b4a,WHITE,v->{
            if(s.transfers.get()>0)new AlertDialog.Builder(this).setTitle("停止正在进行的传输？")
              .setMessage("未完成的传输将中断。").setNegativeButton("继续传输",null)
              .setPositiveButton("停止共享",(d,w)->stopService(new Intent(this,LanService.class))).show();
            else stopService(new Intent(this,LanService.class));
        });
        if(on){
            button(page,"文本中转  ·  "+s.notes.size(),card,INK,v->notes(s));
            button(page,"管理配对设备  ·  "+s.devices.size(),card,INK,v->devices(s));
        }else if(!starting)button(page,"共享设置   ·   "+prefs.getString("label","jc")+".local:"+prefs.getInt("port",8787),card,INK,v->settings());
        button(page,"传输记录",card,INK,v->showText("最近 100 条记录",new PhoneState(this).get("history")));
        label(page,on?"连接提示":"使用提示",16,INK,23,true);
        label(page,on?"可在电脑上收藏地址。若短网址无法打开，请用数字地址。":
            all?"首次使用请允许「管理所有文件」，返回后点「开启共享」。":"只共享当前选中的文件夹及子目录。也可以切换到全部共享存储。",14,GREY,8,false);
        label(page,prefs.getBoolean("tls",false)?"HTTPS 已启用。请核对证书指纹后再配对。":"当前使用 HTTP 明文传输，仅限可信网络。可在共享设置中开启 HTTPS。",14,GREY,10,false);
        label(page,"近传 2.2   ·   若浏览器提示 502，请让代理绕过 .local 或使用数字地址。",13,GREY,12,false);
    }
}
