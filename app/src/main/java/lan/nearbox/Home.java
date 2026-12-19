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
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(Lang.localized(base));}
    private void languageMenu(){
        String[] labels={getString(R.string.msg_system_language),"简体中文","English"};
        new AlertDialog.Builder(this).setTitle(getString(R.string.msg_language))
            .setSingleChoiceItems(labels,Lang.mode(this),(d,n)->{
                d.dismiss();
                Lang.choose(this,n);
            }).setNegativeButton(R.string.msg_cancel,null).show();
    }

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
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
        if(row.getChildCount()>1)lp.leftMargin=dp(10);
        t.setLayoutParams(lp);t.setMinHeight(dp(49));t.setPadding(dp(4),dp(6),dp(4),dp(6));t.setBackground(shape(bg,15));t.setGravity(Gravity.CENTER);t.setOnClickListener(click);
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
        String label=prefs.getString("label","jc"),msg=getString(R.string.msg_device)+device(prefs)+"\nWi-Fi    "+(net.isEmpty()?getString(R.string.msg_unavailable_or_permission_denied):net)+"\n";
        android.net.ConnectivityManager cm=getSystemService(android.net.ConnectivityManager.class);
        boolean wifi=false;
        for(android.net.Network n:cm.getAllNetworks()){
            android.net.NetworkCapabilities cap=cm.getNetworkCapabilities(n);
            if(cap!=null&&cap.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI))wifi=true;
        }
        msg+=getString(R.string.msg_network)+(wifi?getString(R.string.msg_connected_to_wi_fi):getString(R.string.msg_no_wi_fi_detected))+"\n";
        msg+=getString(R.string.msg_trusted_networks_only)+(!prefs.getBoolean("restrict",false)?getString(R.string.msg_off):trusted(this,prefs)?getString(R.string.msg_allowed):getString(R.string.msg_blocked))+"\n";
        if(s==null)msg+=getString(R.string.msg_service_off_default_address)+label+".local:"+prefs.getInt("port",8787);
        else{
            msg+=getString(R.string.msg_service)+(s.listening()?getString(R.string.msg_listening):getString(R.string.msg_stopped))+getString(R.string.msg_access)+(s.readOnly?getString(R.string.msg_read_only):getString(R.string.msg_read_and_write))+getString(R.string.msg_ip_address)+s.scheme+s.host+"\n";
            msg+=getString(R.string.msg_local_name)+(s.alias.isEmpty()?getString(R.string.msg_not_advertised_yet_use_the_ip):s.alias);
            if(!s.alias.isEmpty()&&!s.alias.startsWith(label+"."))msg+=getString(R.string.msg_a_name_conflict_was_detected_use);
            if(s.port()!=prefs.getInt("port",8787))msg+=getString(R.string.msg_the_default_port_is_in_use);
            if(!s.lastIssue.isEmpty())msg+=getString(R.string.msg_last_issue)+getString(R.string.msg_incorrect_pairing_code_or_too_many);
        }
        if(!message.isEmpty())msg+="\n"+message;
        showText(getString(R.string.msg_diagnostics),msg+getString(R.string.msg_if_the_ip_address_works_but));
    }
    private void networks(){
        if(!prefs.getBoolean("restrict",false)&&!prefs.getBoolean("auto",false)&&checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            new AlertDialog.Builder(this).setTitle(getString(R.string.msg_read_wi_fi_name)).setMessage(getString(R.string.msg_simply_send_needs_location_permission_to)).setNegativeButton(getString(R.string.msg_cancel),null).setPositiveButton(getString(R.string.msg_continue),(d,n)->requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION},18)).show();
            return;
        }
        String name=ssid(this);
        java.util.Set<String> nets=new java.util.LinkedHashSet<>(prefs.getStringSet("nets",java.util.Collections.emptySet()));
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(22),dp(12),dp(22),dp(12));
        label(box,name.isEmpty()?getString(R.string.msg_cannot_read_the_wi_fi_name):getString(R.string.msg_current_wi_fi)+name,15,INK,0,true);
        label(box,getString(R.string.msg_select_only_your_own_networks_different),13,GREY,8,false);
        java.util.Set<String> list=new java.util.LinkedHashSet<>(nets);if(!name.isEmpty())list.add(name);
        for(String n:list){
            CheckBox cb=add(box,new CheckBox(this),-1,-2,6);cb.setText(n);cb.setChecked(nets.contains(n));
            cb.setOnCheckedChangeListener((b,on)->{if(on)nets.add(n);else nets.remove(n);});
        }
        CheckBox strict=option(box,"restrict",getString(R.string.msg_share_only_on_trusted_wi_fi),false);
        CheckBox auto=option(box,"auto",getString(R.string.msg_start_sharing_on_trusted_wi_fi),false);
        label(box,getString(R.string.msg_auto_start_is_checked_when_you),13,GREY,8,false);
        ScrollView scroll=new ScrollView(this);scroll.addView(box);
        new AlertDialog.Builder(this).setTitle(getString(R.string.msg_trusted_wi_fi)).setView(scroll).setPositiveButton(getString(R.string.msg_save),(d,i)->{
            if(nets.isEmpty()&&(strict.isChecked()||auto.isChecked())){Toast.makeText(this,getString(R.string.msg_select_a_network_first),Toast.LENGTH_LONG).show();return;}
            prefs.edit().putStringSet("nets",nets).putBoolean("restrict",strict.isChecked()).putBoolean("auto",auto.isChecked()).apply();
        }).setNegativeButton(getString(R.string.msg_cancel),null).show();
    }
    private void settingsFile(boolean save){
        Intent i=new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE);
        if(save)i.putExtra(Intent.EXTRA_TITLE,"SimplySend-settings.json");
        try{startActivityForResult(i,save?40:41);}catch(Exception ex){message=getString(R.string.msg_cannot_open_the_system_file_picker);render();}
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
                catch(Exception ex){starting=false;message=getString(R.string.msg_start_sharing_manually);}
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
        try{startActivityForResult(intent,5);}catch(Exception e){message=getString(R.string.msg_no_system_file_picker_found);render();}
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
            catch(Exception ignored){message=getString(R.string.msg_allow_simply_send_under_all_files);}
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
                new AlertDialog.Builder(this).setTitle(getString(R.string.msg_import_simply_send_settings)).setMessage(getString(R.string.msg_only_use_your_own_export_this)).setPositiveButton(getString(R.string.msg_import),(d,w)->{
                    try{SettingsFile.load(this,file,prefs);message=getString(R.string.msg_settings_imported);recreate();}catch(Exception e){message=getString(R.string.msg_invalid_settings_file);render();}
                }).setNegativeButton(getString(R.string.msg_cancel),null).show();
            }else try{SettingsFile.save(this,file,prefs);message=getString(R.string.msg_settings_exported);}catch(Exception e){message=getString(R.string.msg_export_failed);}
            return;
        }
        if(req!=5 || result!=RESULT_OK || data==null || data.getData()==null)return;
        Uri tree=data.getData();
        if(!PhoneFiles.LOCAL.equals(tree.getAuthority())){
            message=getString(R.string.msg_select_a_folder_on_internal_storage);return;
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
        }catch(Exception e){message=getString(R.string.msg_read_and_write_access_was_denied);}
    }
    private void begin(){
        if(starting || active!=null)return;
        message="";starting=true;
        try{startForegroundService(new Intent(this,LanService.class));}
        catch(Exception e){starting=false;message=getString(R.string.msg_keep_the_app_open_and_try);}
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
        if(request==18){if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)networks();else Toast.makeText(this,getString(R.string.msg_precise_location_is_required_to_read),Toast.LENGTH_LONG).show();}
    }
    private EditText input(LinearLayout group,String hint,String value){
        EditText t=add(group,new EditText(this),-1,-2,6);t.setSingleLine(true);t.setHint(hint);t.setText(value);return t;
    }
    private void settings(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(22),dp(10),dp(22),dp(16));
        int ink=INK;
        label(box,getString(R.string.msg_device_display_name),13,ink,4,false);
        EditText nickname=input(box,getString(R.string.msg_my_device),device(prefs));
        label(box,getString(R.string.msg_local_name_e_g_jc_jc),13,ink,4,false);
        EditText name=input(box,"jc",prefs.getString("label","jc"));
        label(box,getString(R.string.msg_port_1024_65535),13,ink,10,false);
        EditText port=input(box,"8787",""+prefs.getInt("port",8787));port.setInputType(2);
        LinearLayout samples=pairRow(box,6);
        cell(samples,getString(R.string.msg_xiaomi_phone),0xffe9efff,BLUE,v->{name.setText("mi");port.setText("8787");});
        cell(samples,getString(R.string.msg_tablet),0xffe9efff,BLUE,v->{name.setText("pad");port.setText("8888");});
        label(box,getString(R.string.msg_appearance),13,ink,12,false);
        Spinner theme=choices(box,new String[]{getString(R.string.msg_follow_system),getString(R.string.msg_light),getString(R.string.msg_dark)},prefs.getInt("theme",0));
        CheckBox ro=option(box,"readonly",getString(R.string.msg_read_only_browse_and_download),false);
        CheckBox notify=option(box,"notify",getString(R.string.msg_notify_me_when_a_device_pairs),true);
        label(box,getString(R.string.msg_empty_trash_when_read_write_sharing),13,ink,12,false);
        int[] days={0,7,30,90};
        Spinner retention=choices(box,new String[]{getString(R.string.msg_never_delete_automatically),getString(R.string.msg_delete_items_older_than_7_days),getString(R.string.msg_delete_items_older_than_30_days),getString(R.string.msg_delete_items_older_than_90_days)},0);
        for(int i=0;i<4;i++)if(days[i]==prefs.getInt("retention",0))retention.setSelection(i);
        label(box,getString(R.string.msg_stop_sharing_automatically),13,ink,10,false);
        Spinner idle=add(box,new Spinner(this),-1,dp(48),2);
        int[] minutes={15,30,60,0};
        idle.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,
            new String[]{getString(R.string.msg_after_15_minutes_idle),getString(R.string.msg_after_30_minutes_idle),getString(R.string.msg_after_1_hour_idle),getString(R.string.msg_no_idle_timeout)}));
        for(int i=0;i<4;i++)if(minutes[i]==prefs.getInt("idle",30))idle.setSelection(i);
        CheckBox autoStop=add(box,new CheckBox(this),-1,-2,8);
        autoStop.setText(getString(R.string.msg_stop_90_seconds_after_all_computers));
        autoStop.setChecked(prefs.getBoolean("stopOnExit",false));
        label(box,getString(R.string.msg_a_sleeping_browser_may_appear_disconnected),12,ink,3,false);
        CheckBox tls=add(box,new CheckBox(this),-1,-2,10);tls.setText(getString(R.string.msg_use_https_encryption));tls.setChecked(prefs.getBoolean("tls",false));
        label(box,getString(R.string.msg_verify_the_sha_256_fingerprint_of),13,ink,4,false);
        ScrollView wrap=new ScrollView(this);wrap.addView(box);
        AlertDialog d=new AlertDialog.Builder(this).setTitle(getString(R.string.msg_sharing_settings)).setView(wrap).setPositiveButton(getString(R.string.msg_save),null).setNegativeButton(getString(R.string.msg_cancel),null).show();
        d.getButton(-1).setOnClickListener(v->{
            String domain=name.getText().toString().trim().toLowerCase(java.util.Locale.US);
            if(!domain.matches("[a-z][a-z0-9]{0,23}")){name.setError(getString(R.string.msg_start_with_a_letter_use_up));return;}
            int n=0;try{n=Integer.parseInt(port.getText().toString());}catch(Exception ignored){}
            if(n<1024||n>65535){port.setError(getString(R.string.msg_choose_a_port_from_1024_to));return;}
            String model=nickname.getText().toString().trim();
            if(model.length()<1||model.length()>40){nickname.setError(getString(R.string.msg_enter_1_to_40_characters));return;}
            final int portValue=n;int expiry=days[retention.getSelectedItemPosition()],mode=theme.getSelectedItemPosition();
            boolean changed=mode!=prefs.getInt("theme",0);
            Runnable save=()->{
            prefs.edit().putString("device",model).putInt("retention",expiry).putInt("theme",mode)
                .putBoolean("readonly",ro.isChecked()).putBoolean("notify",notify.isChecked()).putString("label",domain).putInt("port",portValue).putBoolean("tls",tls.isChecked())
                .putInt("idle",minutes[idle.getSelectedItemPosition()]).putBoolean("stopOnExit",autoStop.isChecked()).apply();
            d.dismiss();last="";if(changed)recreate();else render();
            };
            if(expiry!=0&&expiry!=prefs.getInt("retention",0))
                new AlertDialog.Builder(this).setTitle(getString(R.string.msg_enable_permanent_deletion)).setMessage(getString(R.string.msg_the_next_time_read_write_sharing)+expiry+getString(R.string.msg_days_will_be_permanently_deleted_this)).setNegativeButton(getString(R.string.msg_cancel),null).setPositiveButton(getString(R.string.msg_confirm),(dlg,w)->save.run()).show();
            else save.run();
        });
    }
    private void showText(String title,String text){
        AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setMessage(text.isEmpty()?getString(R.string.msg_no_records_yet):text).setPositiveButton(getString(R.string.msg_close),null).show();
        TextView content=d.findViewById(android.R.id.message);if(content!=null)content.setTextIsSelectable(true);
    }
    private void devices(ShareServer s){
        java.util.ArrayList<String> ids=new java.util.ArrayList<>(s.devices.keySet());
        String[] names=new String[ids.size()+1];
        for(int i=0;i<ids.size();i++)names[i]=getString(R.string.msg_disconnect)+s.devices.get(ids.get(i));
        names[ids.size()]=getString(R.string.msg_forget_all_trusted_devices_for_this);
        new AlertDialog.Builder(this).setTitle(getString(R.string.msg_paired_sessions)).setItems(names,(d,n)->{
            if(n==ids.size())s.forget();else s.revoke(ids.get(n));
        }).setNegativeButton(getString(R.string.msg_back),null).show();
    }
    private void notes(ShareServer s){
        String[] lines=s.notes.toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle(getString(R.string.msg_shared_text_tap_to_copy)).setItems(lines,(d,n)->{
            getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name),lines[n]));
            Toast.makeText(this,getString(R.string.msg_copied),Toast.LENGTH_SHORT).show();
        }).setPositiveButton(getString(R.string.msg_send_text),(d,n)->{
            EditText input=new EditText(this);input.setHint(getString(R.string.msg_type_or_paste_text));input.setMaxLines(8);
            input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(16000)});
            new AlertDialog.Builder(this).setTitle(getString(R.string.msg_send_to_paired_computers)).setView(input).setPositiveButton(getString(R.string.msg_send),(a,b)->{
                if(input.length()>0){s.notes.add(0,input.getText().toString());if(s.notes.size()>30)s.notes.remove(s.notes.size()-1);}
            }).setNegativeButton(getString(R.string.msg_cancel),null).show();
        }).setNeutralButton(getString(R.string.msg_clear),(d,n)->s.notes.clear()).setNegativeButton(getString(R.string.msg_back),null).show();
    }
    private void render(){
        ShareServer s=active;
        String saved=prefs.getString(TREE,"");
        boolean all=prefs.getBoolean(ALL,false);
        boolean on=s!=null, chosen=all?AllStorage.granted(this):!saved.isEmpty();
        String alias=on?s.alias:"";
        String state=saved+starting+message+all+chosen+(on?s.host+alias+s.code+s.received.get()+"/"+s.devices.size()+"/"+s.notes.size():"");
        if(state.equals(last)){if(on&&flow!=null){flow.setText(Lang.rates(this,s.rates));if(chart!=null)chart.invalidate();if(++lastSample%4==0&&totals!=null)totals.setText(stats.counters(false));}return;}last=state;
        page.removeAllViews();chart=null;totals=null;flow=null;
        LinearLayout bar=panel(page,0,0);bar.setOrientation(LinearLayout.HORIZONTAL);bar.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=add(bar,new ImageView(this),dp(42),dp(42),0);logo.setImageResource(R.drawable.celadon);
        logo.setBackground(shape(0xffdef4ea,11));logo.setClipToOutline(true);
        TextView title=label(bar,getString(R.string.msg_home_title),25,INK,0,true);
        title.setGravity(Gravity.CENTER_VERTICAL);title.setPadding(dp(10),0,dp(4),0);title.setSingleLine(true);title.setAutoSizeTextTypeUniformWithConfiguration(12,25,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,dp(46),1));
        TextView lang=label(bar,"中 / EN",14,INK,0,true);
        lang.setContentDescription(getString(R.string.msg_change_language));lang.setGravity(Gravity.CENTER);lang.setFocusable(true);
        lang.setLayoutParams(new LinearLayout.LayoutParams(dp(68),dp(42)));lang.setBackground(shape(card,14));
        lang.setOnClickListener(v->languageMenu());
        TextView moon=label(bar,night?"☀":"☾",24,INK,0,false);moon.setGravity(Gravity.CENTER);
        moon.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(46)));moon.setContentDescription(getString(R.string.msg_toggle_theme));
        moon.setOnClickListener(v->{prefs.edit().putInt("theme",night?1:2).apply();recreate();});
        TextView badge=label(page,on?s.readOnly?getString(R.string.msg_read_only_2):getString(R.string.msg_sharing):starting?getString(R.string.msg_starting):getString(R.string.msg_off_2),13,on?0xff067558:0xff46587b,0,true);
        LinearLayout.LayoutParams statusParams=new LinearLayout.LayoutParams(-2,-2);statusParams.topMargin=dp(12);badge.setLayoutParams(statusParams);badge.setPadding(dp(12),dp(7),dp(12),dp(7));
        badge.setBackground(shape(on?0xffdaf5e9:0xffe5ebf5,30));
        LinearLayout hero=panel(page,12,21);
        GradientDrawable grad=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{BLUE,0xff173fae});
        grad.setCornerRadius(dp(24));hero.setBackground(grad);
        int pale=0xffdbe6ff;
        if(on){
            label(hero,device(prefs)+getString(R.string.msg_open_in_browser),14,pale,0,false);
            TextView url=label(hero,s.scheme+(alias.isEmpty()?s.host:alias),22,WHITE,8,true);
            url.setMaxLines(1);url.setAutoSizeTextTypeUniformWithConfiguration(10,22,1,1);
            url.setMinHeight(dp(32));url.setTextIsSelectable(true);
            if(!alias.isEmpty()){
                TextView fallback=label(hero,getString(R.string.msg_backup)+s.scheme+s.host,15,pale,5,false);
                fallback.setTextIsSelectable(true);
            }
            label(hero,getString(R.string.msg_pairing_code),14,pale,19,false);
            TextView pin=label(hero,s.code.substring(0,3)+" "+s.code.substring(3),36,WHITE,4,true);
            pin.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);pin.setLetterSpacing(.08f);
            int mins=prefs.getInt("idle",30);

            label(hero,getString(R.string.msg_files_received)+s.received.get()+getString(R.string.msg_label_)+(mins==0?getString(R.string.msg_stop_manually):getString(R.string.msg_stop_after)+mins+getString(R.string.msg_min_idle)),13,pale,14,false);
            if(!s.fingerprint.isEmpty())button(hero,getString(R.string.msg_view_https_fingerprint),WHITE,BLUE,v->showText(getString(R.string.msg_certificate_sha_256),s.fingerprint));
        }else{
            label(hero,getString(R.string.msg_share_files_over_wi_fi),23,WHITE,0,true);
            label(hero,getString(R.string.msg_join_the_same_wi_fi_network),15,pale,10,false);
            button(hero,starting?getString(R.string.msg_starting_2):chosen?getString(R.string.msg_start_sharing):all?getString(R.string.msg_allow_access_to_all_files):getString(R.string.msg_select_a_folder),WHITE,BLUE,
                v->{if(!starting){if(chosen)requestStart();else if(all)authorize();else choose();}});
        }
        if(!message.isEmpty())label(page,message,14,0xffad4325,16,true);
        if(on){
            LinearLayout activity=panel(page,14,16);activity.setBackground(shape(card,20));
            LinearLayout top=pairRow(activity,0);
            label(top,getString(R.string.msg_live_speed_60_s),14,INK,0,true).setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
            label(top,getString(R.string.msg_history),13,night?0xff95b8ff:BLUE,0,true).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
            flow=label(activity,Lang.rates(this,s.rates),14,INK,12,true);
            chart=add(activity,new TrafficChart(this,s,night),-1,dp(80),8);
            totals=label(activity,stats.counters(false),12,GREY,6,false);
            activity.setOnClickListener(v->showText(getString(R.string.msg_data_usage),stats.counters(true)));
        }
        LinearLayout actions=pairRow(page,14);
        cell(actions,getString(R.string.msg_diagnostics),card,INK,v->diagnostic());
        cell(actions,on?getString(R.string.msg_devices)+s.devices.size():getString(R.string.msg_trusted_wi_fi),card,INK,v->{if(on)devices(s);else networks();});
        LinearLayout folder=panel(page,14,16);folder.setBackground(shape(card,20));
        label(folder,getString(R.string.msg_sharing_2)+(prefs.getBoolean("readonly",false)?getString(R.string.msg_read_only):getString(R.string.msg_read_and_write)),14,GREY,0,false);
        String name=all?getString(R.string.msg_all_shared_storage):chosen?DocumentsContract.getTreeDocumentId(Uri.parse(saved)).replace("primary:",getString(R.string.msg_internal_storage)):getString(R.string.msg_no_folder_selected);
        label(folder,name,17,INK,7,true);
        if(all)label(folder,getString(R.string.msg_includes_internal_storage_mounted_sd_cards),14,GREY,8,false);
        if(!on && !starting){
            button(folder,all?getString(R.string.msg_share_one_folder):getString(R.string.msg_share_all_accessible_storage),0xffedf3ff,BLUE,v->scope(!all));
            if(!all && chosen)button(folder,getString(R.string.msg_change_folder),0xfff4f6fa,0xff46587b,v->choose());
        }
        if(on)button(page,getString(R.string.msg_stop_sharing),0xff192b4a,WHITE,v->{
            if(s.transfers.get()>0)new AlertDialog.Builder(this).setTitle(getString(R.string.msg_stop_active_transfers))
              .setMessage(getString(R.string.msg_unfinished_transfers_will_be_interrupted)).setNegativeButton(getString(R.string.msg_keep_transferring),null)
              .setPositiveButton(getString(R.string.msg_stop_sharing),(d,w)->stopService(new Intent(this,LanService.class))).show();
            else stopService(new Intent(this,LanService.class));
        });
        if(on){
            button(page,getString(R.string.msg_shared_text)+s.notes.size(),card,INK,v->notes(s));

        }else if(!starting)button(page,getString(R.string.msg_settings)+prefs.getString("label","jc")+".local:"+prefs.getInt("port",8787),card,INK,v->settings());
        LinearLayout history=pairRow(page,14);
        cell(history,getString(R.string.msg_transfer_log),card,INK,v->showText(getString(R.string.msg_last_100_events),Lang.history(this,stats.get("history"))));
        cell(history,getString(R.string.msg_data_usage_2),card,INK,v->showText(getString(R.string.msg_data_usage),stats.counters(true)));
        if(!on&&!starting){
            LinearLayout config=pairRow(page,14);
            cell(config,getString(R.string.msg_import_settings),card,INK,v->settingsFile(false));cell(config,getString(R.string.msg_export_settings),card,INK,v->settingsFile(true));
        }
        label(page,on?getString(R.string.msg_connection_tips):getString(R.string.msg_getting_started),16,INK,23,true);
        label(page,on?getString(R.string.msg_bookmark_the_address_on_your_computer):
            all?getString(R.string.msg_allow_access_to_manage_all_files):getString(R.string.msg_only_the_selected_folder_and_its),14,GREY,8,false);
        label(page,prefs.getBoolean("tls",false)?getString(R.string.msg_https_is_on_verify_the_certificate):getString(R.string.msg_http_is_unencrypted_use_only_on),14,GREY,10,false);
        label(page,getString(R.string.msg_simply_send_3_1_for_a),13,GREY,12,false);
    }
}

