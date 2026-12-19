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
    private TextView flow,totals;
    private TrafficChart chart;
    private PhoneState stats;
    private boolean night,autoChecked;
    private int lastSample;
    private LinearLayout pairRow(LinearLayout parent,int top){
        LinearLayout row=panel(parent,top,0);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);return row;
    }
    private void cell(LinearLayout row,String text,int bg,int fg,View.OnClickListener click){
        TextView t=label(row,text,15,fg,0,true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(49),1);
        if(row.getChildCount()>1)lp.leftMargin=dp(10);
        t.setLayoutParams(lp);t.setBackground(shape(bg,15));t.setGravity(Gravity.CENTER);t.setOnClickListener(click);
    }
    private CheckBox option(LinearLayout box,String k,String title,boolean def){
        CheckBox v=add(box,new CheckBox(this),-1,-2,8);v.setText(title);v.setChecked(prefs.getBoolean(k,def));return v;
    }
    private Spinner choices(LinearLayout box,String[] labels,int index){
        Spinner s=add(box,new Spinner(this),-1,dp(44),4);
        s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,labels));s.setSelection(index);return s;
    }
    private void diagnostic(){
        ShareServer s=active;
        String net=ssid(this);
        String label=prefs.getString("label","jc"),msg="设备    "+device(prefs)+"\nWi-Fi    "+(net.isEmpty()?"名称未授权或不可用":net)+"\n";
        android.net.ConnectivityManager cm=getSystemService(android.net.ConnectivityManager.class);
        boolean wifi=false;
        for(android.net.Network n:cm.getAllNetworks()){
            android.net.NetworkCapabilities cap=cm.getNetworkCapabilities(n);
            if(cap!=null&&cap.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI))wifi=true;
        }
        msg+="网络    "+(wifi?"已连接 Wi-Fi":"未检测到 Wi-Fi")+"\n";
        msg+="可信网络限制    "+(!prefs.getBoolean("restrict",false)?"未开启":trusted(this,prefs)?"通过":"未通过")+"\n";
        if(s==null)msg+="服务    尚未开启\n默认网址    "+label+".local:"+prefs.getInt("port",8787);
        else{
            msg+="服务    "+(s.listening()?"正在监听":"已停止")+"\n访问    "+(s.readOnly?"只读":"读写")+"\n数字地址    "+s.scheme+s.host+"\n";
            msg+="局域网名称    "+(s.alias.isEmpty()?"尚未发布，请先用数字地址":s.alias);
            if(!s.alias.isEmpty()&&!s.alias.startsWith(label+"."))msg+="\n检测到重名，已改用新地址";
            if(s.port()!=prefs.getInt("port",8787))msg+="\n默认端口被占用，请使用当前端口";
            if(!s.lastIssue.isEmpty())msg+="\n上次异常    "+s.lastIssue;
        }
        if(!message.isEmpty())msg+="\n"+message;
        showText("连接诊断",msg+"\n\n若数字地址能访问而短网址失败，请检查设备是否重名，并在代理中放行 .local。电脑端「我的设备」可分别测试两个地址。");
    }
    private void networks(){
        if(!prefs.getBoolean("restrict",false)&&!prefs.getBoolean("auto",false)&&checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            new AlertDialog.Builder(this).setTitle("读取 Wi-Fi 名称").setMessage("只有管理可信网络时才需要定位授权。近传在本机使用网络名称，不读取坐标。请允许精确位置并打开系统定位。").setNegativeButton("取消",null).setPositiveButton("继续",(d,n)->requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION},18)).show();
            return;
        }
        String name=ssid(this);
        java.util.Set<String> nets=new java.util.LinkedHashSet<>(prefs.getStringSet("nets",java.util.Collections.emptySet()));
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(22),dp(12),dp(22),dp(12));
        label(box,name.isEmpty()?"无法读取当前 Wi-Fi，请检查系统定位。":"当前网络   "+name,15,INK,0,true);
        label(box,"仅勾选自己的网络。名称相同的 Wi-Fi 无法区分，保持配对验证。",13,GREY,8,false);
        java.util.Set<String> list=new java.util.LinkedHashSet<>(nets);if(!name.isEmpty())list.add(name);
        for(String n:list){
            CheckBox cb=add(box,new CheckBox(this),-1,-2,6);cb.setText(n);cb.setChecked(nets.contains(n));
            cb.setOnCheckedChangeListener((b,on)->{if(on)nets.add(n);else nets.remove(n);});
        }
        CheckBox strict=option(box,"restrict","仅允许在可信 Wi-Fi 开启共享",false);
        CheckBox auto=option(box,"auto","打开近传时，在可信 Wi-Fi 自动共享",false);
        label(box,"自动开启只在应用进入前台时检查。切换网络会停止共享。",13,GREY,8,false);
        ScrollView scroll=new ScrollView(this);scroll.addView(box);
        new AlertDialog.Builder(this).setTitle("可信 Wi-Fi").setView(scroll).setPositiveButton("保存",(d,i)->{
            if(nets.isEmpty()&&(strict.isChecked()||auto.isChecked())){Toast.makeText(this,"请先勾选网络",Toast.LENGTH_LONG).show();return;}
            prefs.edit().putStringSet("nets",nets).putBoolean("restrict",strict.isChecked()).putBoolean("auto",auto.isChecked()).apply();
        }).setNegativeButton("取消",null).show();
    }
    private void settingsFile(boolean save){
        Intent i=new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE);
        if(save)i.putExtra(Intent.EXTRA_TITLE,"NearBox-settings.json");
        try{startActivityForResult(i,save?40:41);}catch(Exception ex){message="无法打开系统文件选择器";render();}
    }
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
        defaults(this,prefs);stats=new PhoneState(this);
        int theme=prefs.getInt("theme",0);
        night=theme==2||theme==0&&(getResources().getConfiguration().uiMode&48)==32;
        if(night)setTheme(R.style.DarkTheme);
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
    @Override protected void onResume(){super.onResume();last="";ticker.run();
        if(!autoChecked){
            autoChecked=true;
            if(active==null&&!starting&&prefs.getBoolean("auto",false)&&trusted(this,prefs)&&
                (prefs.getBoolean(ALL,false)?AllStorage.granted(this):!prefs.getString(TREE,"").isEmpty())){
                try{starting=true;startForegroundService(new Intent(this,LanService.class).setAction("auto"));}
                catch(Exception ex){starting=false;message="请手动开启共享";}
            }
        }
    }
    @Override protected void onStop(){super.onStop();autoChecked=false;}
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
        if((req==40||req==41)&&result==RESULT_OK&&data!=null&&data.getData()!=null){
            Uri file=data.getData();
            if(req==41){
                new AlertDialog.Builder(this).setTitle("导入近传设置？").setMessage("将应用文件中的网址、主题、访问模式和 HTTPS 等设置。请使用自己导出的文件。不会导入配对密钥或开启自动清空。").setPositiveButton("导入",(d,w)->{
                    try{SettingsFile.load(this,file,prefs);message="已导入设置";recreate();}catch(Exception e){message="设置文件无效";render();}
                }).setNegativeButton("取消",null).show();
            }else try{SettingsFile.save(this,file,prefs);message="设置已导出";}catch(Exception e){message="导出失败";}
            return;
        }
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
        if(request==18){if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)networks();else Toast.makeText(this,"未取得精确位置权限，无法识别网络名称",Toast.LENGTH_LONG).show();}
    }
    private EditText input(LinearLayout group,String hint,String value){
        EditText t=add(group,new EditText(this),-1,-2,6);t.setSingleLine(true);t.setHint(hint);t.setText(value);return t;
    }
    private void settings(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(22),dp(10),dp(22),dp(16));
        int ink=INK;
        label(box,"设备显示名称",13,ink,4,false);
        EditText nickname=input(box,"我的设备",device(prefs));
        label(box,"局域网名称 · 例 jc → jc.local",13,ink,4,false);
        EditText name=input(box,"jc",prefs.getString("label","jc"));
        label(box,"端口 · 1024 – 65535",13,ink,10,false);
        EditText port=input(box,"8787",""+prefs.getInt("port",8787));port.setInputType(2);
        LinearLayout samples=pairRow(box,6);
        cell(samples,"小米手机",0xffe9efff,BLUE,v->{name.setText("mi");port.setText("8787");});
        cell(samples,"平板",0xffe9efff,BLUE,v->{name.setText("pad");port.setText("8888");});
        label(box,"应用外观",13,ink,12,false);
        Spinner theme=choices(box,new String[]{"跟随系统","浅色","深色"},prefs.getInt("theme",0));
        CheckBox ro=option(box,"readonly","只读共享 · 允许浏览和下载",false);
        CheckBox notify=option(box,"notify","设备配对成功时通知我",true);
        label(box,"回收站自动清理 · 只在开启读写共享时执行",13,ink,12,false);
        int[] days={0,7,30,90};
        Spinner retention=choices(box,new String[]{"不自动清理","永久删除超过 7 天的项目","永久删除超过 30 天的项目","永久删除超过 90 天的项目"},0);
        for(int i=0;i<4;i++)if(days[i]==prefs.getInt("retention",0))retention.setSelection(i);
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
            String model=nickname.getText().toString().trim();
            if(model.length()<1||model.length()>40){nickname.setError("请输入 1 至 40 个字符");return;}
            final int portValue=n;int expiry=days[retention.getSelectedItemPosition()],mode=theme.getSelectedItemPosition();
            boolean changed=mode!=prefs.getInt("theme",0);
            Runnable save=()->{
            prefs.edit().putString("device",model).putInt("retention",expiry).putInt("theme",mode)
                .putBoolean("readonly",ro.isChecked()).putBoolean("notify",notify.isChecked()).putString("label",domain).putInt("port",portValue).putBoolean("tls",tls.isChecked())
                .putInt("idle",minutes[idle.getSelectedItemPosition()]).putBoolean("stopOnExit",autoStop.isChecked()).apply();
            d.dismiss();last="";if(changed)recreate();else render();
            };
            if(expiry!=0&&expiry!=prefs.getInt("retention",0))
                new AlertDialog.Builder(this).setTitle("启用自动永久删除？").setMessage("下次开启读写共享时，将彻底删除回收站中超过 "+expiry+" 天的项目，无法撤销。").setNegativeButton("取消",null).setPositiveButton("确认",(dlg,w)->save.run()).show();
            else save.run();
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
        if(state.equals(last)){if(on&&flow!=null){flow.setText(s.rates);if(chart!=null)chart.invalidate();if(++lastSample%4==0&&totals!=null)totals.setText(stats.counters(false));}return;}last=state;
        page.removeAllViews();chart=null;totals=null;flow=null;
        LinearLayout bar=panel(page,0,0);bar.setOrientation(LinearLayout.HORIZONTAL);bar.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=add(bar,new ImageView(this),dp(42),dp(42),0);logo.setImageResource(R.drawable.icon);
        TextView title=label(bar,"  近传",25,INK,0,true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        TextView moon=label(bar,night?"☀":"☾",24,INK,0,false);moon.setGravity(Gravity.CENTER);
        moon.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(46)));moon.setContentDescription("切换深浅色");
        moon.setOnClickListener(v->{prefs.edit().putInt("theme",night?1:2).apply();recreate();});
        TextView badge=label(bar,on?s.readOnly?"●  只读共享":"●  共享中":starting?"正在启动":"●  未共享",13,on?0xff067558:0xff46587b,0,true);
        badge.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));badge.setPadding(dp(12),dp(7),dp(12),dp(7));
        badge.setBackground(shape(on?0xffdaf5e9:0xffe5ebf5,30));
        LinearLayout hero=panel(page,22,21);
        GradientDrawable grad=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{BLUE,0xff173fae});
        grad.setCornerRadius(dp(24));hero.setBackground(grad);
        int pale=0xffdbe6ff;
        if(on){
            label(hero,device(prefs)+"   ·   浏览器访问",14,pale,0,false);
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

            label(hero,"已接收 "+s.received.get()+" 个文件  ·  "+(mins==0?"手动停止":"空闲 "+mins+" 分钟后停止"),13,pale,14,false);
            if(!s.fingerprint.isEmpty())button(hero,"查看 HTTPS 证书指纹",WHITE,BLUE,v->showText("证书 SHA-256",s.fingerprint));
        }else{
            label(hero,"手机和电脑，轻松互传",23,WHITE,0,true);
            label(hero,"连接同一 Wi-Fi，在电脑浏览器里浏览手机文件，拖入即可上传。",15,pale,10,false);
            button(hero,starting?"正在启动…":chosen?"开启共享":all?"授权访问所有文件":"选择共享文件夹",WHITE,BLUE,
                v->{if(!starting){if(chosen)requestStart();else if(all)authorize();else choose();}});
        }
        if(!message.isEmpty())label(page,message,14,0xffad4325,16,true);
        if(on){
            LinearLayout activity=panel(page,14,16);activity.setBackground(shape(card,20));
            LinearLayout top=pairRow(activity,0);
            label(top,"实时传输    ·    最近 60 秒",14,INK,0,true).setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
            label(top,"历史流量  ›",13,night?0xff95b8ff:BLUE,0,true).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
            flow=label(activity,s.rates,14,INK,12,true);
            chart=add(activity,new TrafficChart(this,s,night),-1,dp(80),8);
            totals=label(activity,stats.counters(false),12,GREY,6,false);
            activity.setOnClickListener(v->showText("历史流量",stats.counters(true)));
        }
        LinearLayout actions=pairRow(page,14);
        cell(actions,"连接诊断",card,INK,v->diagnostic());
        cell(actions,on?"管理设备 · "+s.devices.size():"可信 Wi-Fi",card,INK,v->{if(on)devices(s);else networks();});
        LinearLayout folder=panel(page,14,16);folder.setBackground(shape(card,20));
        label(folder,"共享范围    ·    "+(prefs.getBoolean("readonly",false)?"只读":"读写"),14,GREY,0,false);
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

        }else if(!starting)button(page,"共享设置   ·   "+prefs.getString("label","jc")+".local:"+prefs.getInt("port",8787),card,INK,v->settings());
        LinearLayout history=pairRow(page,14);
        cell(history,"传输记录",card,INK,v->showText("最近 100 条记录",stats.get("history")));
        cell(history,"流量统计",card,INK,v->showText("历史流量",stats.counters(true)));
        if(!on&&!starting){
            LinearLayout config=pairRow(page,14);
            cell(config,"导入设置",card,INK,v->settingsFile(false));cell(config,"导出设置",card,INK,v->settingsFile(true));
        }
        label(page,on?"连接提示":"使用提示",16,INK,23,true);
        label(page,on?"可在电脑上收藏地址。若短网址无法打开，请用数字地址。":
            all?"首次使用请允许「管理所有文件」，返回后点「开启共享」。":"只共享当前选中的文件夹及子目录。也可以切换到全部共享存储。",14,GREY,8,false);
        label(page,prefs.getBoolean("tls",false)?"HTTPS 已启用。请核对证书指纹后再配对。":"当前使用 HTTP 明文传输，仅限可信网络。可在共享设置中开启 HTTPS。",14,GREY,10,false);
        label(page,"近传 3.0   ·   若浏览器提示 502，请让代理绕过 .local 或使用数字地址。",13,GREY,12,false);
    }
}
