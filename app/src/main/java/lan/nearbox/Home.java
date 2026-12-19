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

public final class Home extends SheetHost {
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(Lang.localized(base));}
    private void languageMenu(){
        String[] labels=Lang.choices(this);
        pick(R.string.msg_language,R.drawable.ui_language,labels,Lang.mode(this),n->Lang.choose(this,n));
    }
    private LinearLayout page;
    private SharedPreferences prefs;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private String last="";
    private TextView flow,totals;
    private TrafficChart chart;
    private PhoneState stats;
    private boolean autoChecked;
    private int lastSample;
    private void cell(LinearLayout row,String text,int bg,int fg,View.OnClickListener click){
        action(row,text,bg,fg,click);
    }
    private Switch option(LinearLayout box,String k,int title,boolean def){
        return toggle(box,getString(title),prefs.getBoolean(k,def));
    }
    private void detail(LinearLayout p,String key,String value){
        if(p.getChildCount()>0)divider(p);
        LinearLayout row=strip(p,0);
        TextView title=label(row,key.trim(),14,GREY,0,false);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,.62f));
        TextView info=stretch(label(row,value,14,INK,0,true),8);
        info.setGravity(Gravity.END);info.setTextIsSelectable(true);
    }
    private void connectionHelp(){new ConnectionHelp(this).open();}
    private void diagnostic(){
        ShareServer s=active;
        String net=ssid(this),local=prefs.getString("label","jc");
        Sheet sheet=new Sheet(R.string.msg_diagnostics,R.drawable.ui_wifi);
        action(pairRow(sheet.body,0),getString(R.string.help_title),tint(),accent(),v->{sheet.dismiss();connectionHelp();});
        LinearLayout box=sheet.group();
        detail(box,getString(R.string.msg_device),device(prefs));
        detail(box,"Wi-Fi",net.isEmpty()?getString(R.string.msg_unavailable_or_permission_denied):net);
        android.net.ConnectivityManager cm=getSystemService(android.net.ConnectivityManager.class);
        boolean wifi=false;
        for(android.net.Network n:cm.getAllNetworks()){
            android.net.NetworkCapabilities cap=cm.getNetworkCapabilities(n);
            if(cap!=null&&cap.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI))wifi=true;
        }
        detail(box,getString(R.string.msg_network),getString(wifi?R.string.msg_connected_to_wi_fi:R.string.msg_no_wi_fi_detected));
        detail(box,getString(R.string.msg_trusted_networks_only),getString(!prefs.getBoolean("restrict",false)?R.string.msg_off:trusted(this,prefs)?R.string.msg_allowed:R.string.msg_blocked));
        box=sheet.group();
        if(s==null){
            detail(box,getString(R.string.msg_service),getString(R.string.msg_off));
            detail(box,getString(R.string.msg_local_name),local+".local:"+prefs.getInt("port",8787));
        }else{
            detail(box,getString(R.string.msg_service),getString(s.listening()?R.string.msg_listening:R.string.msg_stopped));
            detail(box,getString(R.string.msg_access),getString(s.readOnly?R.string.msg_read_only:R.string.msg_read_and_write));
            detail(box,getString(R.string.msg_ip_address),s.scheme+s.host);
            detail(box,getString(R.string.msg_local_name),s.alias.isEmpty()?getString(s.nameUnavailable?R.string.prep_manual:R.string.prep_check_name):s.alias);
            int status=s.centerStatus();
            detail(box,getString(R.string.prep_center),getString(status==0?R.string.prep_unverified:verificationLabel(status)));
            sheet.hint(getString(R.string.prep_explain));
            if(!s.alias.isEmpty()&&!s.alias.startsWith(local+"."))sheet.hint(getString(R.string.msg_a_name_conflict_was_detected_use).trim());
            if(s.port()!=prefs.getInt("port",8787))sheet.hint(getString(R.string.msg_the_default_port_is_in_use).trim());
            if(!s.lastIssue.isEmpty())sheet.hint(getString(R.string.msg_last_issue).trim()+"  "+getString(R.string.msg_incorrect_pairing_code_or_too_many));
        }
        if(!message.isEmpty())sheet.hint(message);
        sheet.hint(getString(R.string.msg_if_the_ip_address_works_but).trim());sheet.show();
    }
    private Runnable afterWifiPermission;
    private void networks(){
        java.util.Set<String> nets=new java.util.TreeSet<>(prefs.getStringSet("nets",java.util.Collections.emptySet()));
        Sheet sheet=new Sheet(R.string.msg_trusted_wi_fi,R.drawable.ui_wifi);
        LinearLayout current=sheet.group();
        LinearLayout list=sheet.group();
        sheet.hint(getString(R.string.msg_select_only_your_own_networks_different));
        LinearLayout box=sheet.group();
        Switch strict=option(box,"restrict",R.string.msg_share_only_on_trusted_wi_fi,false);
        divider(box);
        Switch auto=option(box,"auto",R.string.msg_start_sharing_on_trusted_wi_fi,false);
        sheet.hint(getString(R.string.msg_auto_start_is_checked_when_you));
        class Manager implements Runnable {
            void edit(String old){
                Sheet form=new Sheet(old==null?R.string.wifi_add:R.string.wifi_edit_title,R.drawable.ui_wifi);
                EditText field=input(form.group(),R.string.wifi_name,"SSID",old==null?"":old);
                field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
                field.setSelection(field.length());
                form.hint(getString(R.string.wifi_edit_hint));
                form.cancel(R.string.msg_cancel);
                form.submit(R.string.wifi_done,false,()->{
                    String value=field.getText().toString();
                    if(value.trim().isEmpty()||value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>32||
                        value.matches(".*\\p{Cntrl}.*")){invalid(field,R.string.wifi_invalid);return;}
                    if(!value.equals(old)&&nets.contains(value)){invalid(field,R.string.wifi_duplicate);return;}
                    if(old!=null)nets.remove(old);
                    nets.add(value);form.dismiss();run();
                });
                form.show();
            }
            void command(LinearLayout row,String name,int title,int color,View.OnClickListener fn){
                TextView action=label(row,getString(title),14,color,0,true);
                action.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
                action.setMinHeight(dp(48));action.setMinWidth(dp(48));action.setGravity(Gravity.CENTER);
                action.setContentDescription(getString(title)+" "+name);
                press(action,Color.TRANSPARENT,12,fn);
            }
            public void run(){
                current.removeAllViews();list.removeAllViews();
                String network=ssid(Home.this);
                boolean permitted=checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
                label(current,getString(R.string.msg_current_wi_fi).trim(),13,GREY,6,true);
                if(network.isEmpty()){
                    if(permitted)label(current,getString(R.string.msg_cannot_read_the_wi_fi_name),14,GREY,7,false);
                    action(pairRow(current,8),getString(permitted?R.string.wifi_refresh:R.string.msg_read_wi_fi_name),tint(),accent(),v->{
                        if(permitted){run();return;}
                        confirm(R.string.msg_read_wi_fi_name,getString(R.string.msg_simply_send_needs_location_permission_to),
                            R.string.msg_cancel,R.string.msg_continue,false,()->{
                                afterWifiPermission=()->{if(sheet.dialog.isShowing())run();};
                                requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION},18);
                            });
                    });
                }else{
                    label(current,network,16,INK,6,true);
                    if(nets.contains(network))label(current,getString(R.string.wifi_trusted),14,positive(),6,true);
                    else action(pairRow(current,8),getString(R.string.wifi_trust),tint(),accent(),v->{
                        if(network.equals(ssid(Home.this)))nets.add(network);
                        run();
                    });
                }
                LinearLayout header=pairRow(list,0);
                stretch(label(header,getString(R.string.wifi_manage)+" · "+nets.size(),14,INK,0,true),0);
                command(header,"",R.string.wifi_add,accent(),v->edit(null));
                if(nets.isEmpty())label(list,getString(R.string.wifi_empty),14,GREY,4,false);
                for(String n:nets){
                    divider(list);
                    LinearLayout row=pairRow(list,0);
                    stretch(label(row,n,15,INK,0,false),0);
                    command(row,n,R.string.wifi_edit,accent(),v->edit(n));
                    command(row,n,R.string.wifi_delete,danger(),v->confirm(R.string.wifi_delete_title,
                        getString(R.string.wifi_delete_hint,n),R.string.msg_cancel,R.string.wifi_delete,true,()->{nets.remove(n);run();}));
                }
            }
        }
        new Manager().run();
        sheet.cancel(R.string.msg_cancel);
        sheet.submit(R.string.msg_save,false,()->{
            Runnable save=()->{
                prefs.edit().putStringSet("nets",new java.util.HashSet<>(nets)).putBoolean("restrict",strict.isChecked()).putBoolean("auto",auto.isChecked()).apply();
                sheet.dismiss();
            };
            if(nets.isEmpty()&&(strict.isChecked()||auto.isChecked())){
                confirm(R.string.wifi_empty,getString(R.string.wifi_empty_hint),R.string.msg_cancel,R.string.msg_save,false,save);
            }else save.run();
        });
        sheet.show();
    }
    private void settingsFile(boolean save){
        Intent i=new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE);
        if(save)i.putExtra(Intent.EXTRA_TITLE,"SimplySend-settings.json");
        try{startActivityForResult(i,save?40:41);}catch(Exception ex){message=getString(R.string.msg_cannot_open_the_system_file_picker);render();}
    }
    private final Runnable ticker=new Runnable(){
        public void run(){render();ui.postDelayed(this,starting?150:600);}
    };
    private void button(LinearLayout p,String title,int bg,int fg,View.OnClickListener click){
        TextView b=label(p,title,16,fg,16,true);
        b.setGravity(Gravity.CENTER);b.setMinHeight(dp(54));b.setPadding(dp(10),dp(8),dp(10),dp(8));
        press(b,bg,16,click);
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        if(b!=null&&b.getString(PENDING_APK)!=null)pendingApk=Uri.parse(b.getString(PENDING_APK));
        prefs=getSharedPreferences(PREFS,0);
        defaults(this,prefs);stats=new PhoneState(this);
        int theme=prefs.getInt("theme",0);
        night=theme==2||theme==0&&(getResources().getConfiguration().uiMode&48)==32;
        if(night)setTheme(R.style.DarkTheme);
        if(night){INK=0xffedf3ff;GREY=0xffbbcae5;back=0xff10192a;card=0xff1e2a40;}
        ScrollView scroll=new RefreshScroll(this,accent(),()->{
            last="";lastSample=0;
            render();
        });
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
    @Override protected void onStop(){super.onStop();autoChecked=false;openSequence++;}
    @Override protected void onPause(){ui.removeCallbacks(ticker);super.onPause();}
    private void choose(){
        if(Build.VERSION.SDK_INT<=29&&prefs.getString(TREE,"").isEmpty()&&!prefs.getBoolean("pickerGuideSeen",false)){
            folderGuide();
            return;
        }
        openFolderPicker();
    }
    void folderGuide(){
        Sheet guide=new Sheet(R.string.folder_guide_title,R.drawable.ui_doc);
        guide.note(getString(R.string.folder_guide_storage));
        guide.note(getString(R.string.folder_guide_pick));
        guide.hint(getString(R.string.folder_guide_scope));
        guide.cancel(R.string.msg_cancel);
        guide.submit(R.string.folder_guide_continue,false,()->{
            guide.dismiss();
            if(active==null&&!starting)openFolderPicker();
        });
        guide.show();
    }
    private void openFolderPicker(){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.putExtra(Intent.EXTRA_LOCAL_ONLY,true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|
          Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try{
            startActivityForResult(intent,5);
            if(Build.VERSION.SDK_INT<=29)prefs.edit().putBoolean("pickerGuideSeen",true).apply();
        }catch(Exception e){message=getString(R.string.msg_no_system_file_picker_found);render();}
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
        if(req==INSTALL_SOURCE){
            // Some settings apps always return RESULT_CANCELED. Recheck the actual permission.
            Uri chosen=pendingApk;pendingApk=null;
            if(chosen!=null)prepareOpen(chosen,true);
            return;
        }
        if(req==42){
            if(result==RESULT_OK&&data!=null&&data.getData()!=null&&"content".equals(data.getData().getScheme())){
                prepareOpen(data.getData(),false);
            }
            return;
        }
        if((req==40||req==41)&&result==RESULT_OK&&data!=null&&data.getData()!=null){
            Uri file=data.getData();
            if(req==41){
                confirm(R.string.msg_import_simply_send_settings,getString(R.string.msg_only_use_your_own_export_this),R.string.msg_cancel,R.string.msg_import,false,()->{
                    try{SettingsFile.load(this,file,prefs);message=getString(R.string.msg_settings_imported);recreate();}catch(Exception e){message=getString(R.string.msg_invalid_settings_file);render();}
                });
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
        if(request==18){
            Runnable refresh=afterWifiPermission;afterWifiPermission=null;
            if(refresh!=null)refresh.run();
            if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)
                Toast.makeText(this,R.string.msg_precise_location_is_required_to_read,Toast.LENGTH_LONG).show();
        }
    }
    private int validPort(EditText field){
        try{int n=Integer.parseInt(field.getText().toString());return n>=1024&&n<=65535?n:0;}
        catch(NumberFormatException invalid){return 0;}
    }
    private void settings(){
        Sheet sheet=new Sheet(R.string.msg_sharing_settings,R.drawable.ui_sliders);
        LinearLayout box=sheet.group();
        EditText nickname=input(box,R.string.msg_device_display_name,getString(R.string.msg_my_device),device(prefs));
        EditText name=input(box,R.string.msg_local_name_e_g_jc_jc,"jc",prefs.getString("label","jc"));
        name.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        EditText port=input(box,R.string.msg_port_1024_65535,"8787",String.valueOf(prefs.getInt("port",8787)));
        port.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout samples=pairRow(box,10);samples.setPadding(0,0,0,dp(5));
        action(samples,getString(R.string.random_name),tint(),accent(),v->{
            String chars="abcdefghjkmnpqrstuvwxyz23456789",generated;
            java.util.Random random=java.util.concurrent.ThreadLocalRandom.current();
            do{
                StringBuilder value=new StringBuilder("jc");
                for(int i=0;i<3;i++)value.append(chars.charAt(random.nextInt(chars.length())));
                generated=value.toString();
            }while(generated.equalsIgnoreCase(name.getText().toString().trim()));
            name.setText(generated);name.setSelection(name.length());
        });
        action(samples,getString(R.string.random_port),tint(),accent(),v->{
            String generated;
            do{generated=String.valueOf(java.util.concurrent.ThreadLocalRandom.current().nextInt(9000,10000));}
            while(generated.equals(port.getText().toString()));
            port.setText(generated);port.setSelection(port.length());
        });
        TextView preview=label(box,"",15,accent(),8,true);
        preview.setGravity(Gravity.CENTER);preview.setTextIsSelectable(true);preview.setPadding(0,0,0,dp(6));
        LinearLayout options=sheet.group();
        Choice theme=new Choice(options,R.string.msg_appearance,new String[]{getString(R.string.msg_follow_system),getString(R.string.msg_light),getString(R.string.msg_dark)},prefs.getInt("theme",0));
        divider(options);
        Switch ro=option(options,"readonly",R.string.msg_read_only_browse_and_download,false);
        divider(options);
        Switch notify=option(options,"notify",R.string.msg_notify_me_when_a_device_pairs,true);
        divider(options);
        Switch tls=option(options,"tls",R.string.msg_use_https_encryption,false);
        Runnable refresh=()->{
            String domain=name.getText().toString().trim().toLowerCase(java.util.Locale.US);
            int n=validPort(port);
            preview.setText(!domain.matches("[a-z][a-z0-9]{0,23}")||n==0?getString(R.string.address_invalid):
                (tls.isChecked()?"https://":"http://")+domain+".local:"+n);
        };
        android.text.TextWatcher watcher=new android.text.TextWatcher(){
            public void afterTextChanged(android.text.Editable value){refresh.run();}
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
        };
        name.addTextChangedListener(watcher);port.addTextChangedListener(watcher);
        tls.setOnCheckedChangeListener((button,on)->refresh.run());refresh.run();
        sheet.hint(getString(R.string.msg_verify_the_sha_256_fingerprint_of));
        LinearLayout timeout=sheet.group();
        int[] minutes={15,30,60,0};
        int selected=1;
        for(int i=0;i<4;i++)if(minutes[i]==prefs.getInt("idle",30))selected=i;
        Choice idle=new Choice(timeout,R.string.ui_stop_after,new String[]{getString(R.string.msg_after_15_minutes_idle),getString(R.string.msg_after_30_minutes_idle),getString(R.string.msg_after_1_hour_idle),getString(R.string.msg_no_idle_timeout)},selected);
        divider(timeout);
        Switch autoStop=option(timeout,"stopOnExit",R.string.msg_stop_90_seconds_after_all_computers,false);
        sheet.hint(getString(R.string.msg_a_sleeping_browser_may_appear_disconnected));
        int[] days={0,7,30,90};
        selected=0;
        for(int i=0;i<4;i++)if(days[i]==prefs.getInt("retention",0))selected=i;
        Choice retention=new Choice(sheet.group(),R.string.ui_bin,new String[]{getString(R.string.msg_never_delete_automatically),getString(R.string.msg_delete_items_older_than_7_days),getString(R.string.msg_delete_items_older_than_30_days),getString(R.string.msg_delete_items_older_than_90_days)},selected);
        sheet.hint(getString(R.string.msg_empty_trash_when_read_write_sharing));
        sheet.cancel(R.string.msg_cancel);
        sheet.submit(R.string.msg_save,false,()->{
            String model=nickname.getText().toString().trim();
            if(model.length()<1||model.length()>40){invalid(nickname,R.string.msg_enter_1_to_40_characters);return;}
            String domain=name.getText().toString().trim().toLowerCase(java.util.Locale.US);
            if(!domain.matches("[a-z][a-z0-9]{0,23}")){invalid(name,R.string.msg_start_with_a_letter_use_up);return;}
            int n=validPort(port);
            if(n==0){invalid(port,R.string.msg_choose_a_port_from_1024_to);return;}
            final int portValue=n;int expiry=days[retention.index],mode=theme.index;
            boolean changed=mode!=prefs.getInt("theme",0);
            Runnable save=()->{
                prefs.edit().putString("device",model).putInt("retention",expiry).putInt("theme",mode)
                    .putBoolean("readonly",ro.isChecked()).putBoolean("notify",notify.isChecked()).putString("label",domain).putInt("port",portValue).putBoolean("tls",tls.isChecked())
                    .putInt("idle",minutes[idle.index]).putBoolean("stopOnExit",autoStop.isChecked()).apply();
                sheet.dismiss();last="";if(changed)recreate();else render();
            };
            if(expiry!=0&&expiry!=prefs.getInt("retention",0))
                confirm(R.string.msg_enable_permanent_deletion,getString(R.string.msg_the_next_time_read_write_sharing)+expiry+getString(R.string.msg_days_will_be_permanently_deleted_this),R.string.msg_cancel,R.string.msg_confirm,true,save);
            else save.run();
        });
        sheet.show();
    }
    private void fingerprint(ShareServer server){
        Sheet sheet=new Sheet(R.string.msg_certificate_sha_256,R.drawable.ui_shield);
        String signature=server.fingerprint;
        TextView value=sheet.note(signature);value.setTypeface(Typeface.MONOSPACE);value.setTextIsSelectable(true);
        sheet.hint(getString(R.string.msg_verify_the_sha_256_fingerprint_of));
        sheet.submit(R.string.ui_copy,false,()->{clipboard(signature);sheet.dismiss();});sheet.show();
    }
    private void devices(ShareServer server){
        Sheet sheet=new Sheet(R.string.msg_paired_sessions,R.drawable.ui_display);
        if(server.devices.isEmpty())sheet.empty(getString(R.string.ui_no_device),null,R.drawable.ui_display);
        else{
            LinearLayout group=sheet.group();
            for(java.util.Map.Entry<String,String> item:server.devices.entrySet()){
                String key=item.getKey();
                if(group.getChildCount()>0)divider(group);
                LinearLayout row=strip(group,0);
                glyph(row,R.drawable.ui_display,34,7,positive(),goodBg());
                stretch(label(row,item.getValue(),15,INK,0,true),10);
                TextView revoke=label(row,getString(R.string.msg_disconnect).trim(),14,danger(),0,true);
                revoke.setLayoutParams(new LinearLayout.LayoutParams(-2,dp(48)));
                revoke.setPadding(dp(6),0,dp(6),0);revoke.setGravity(Gravity.CENTER);
                press(revoke,Color.TRANSPARENT,12,v->{server.revoke(key);sheet.dismiss();});
            }
        }
        action(pairRow(sheet.body,12),getString(R.string.msg_forget_all_trusted_devices_for_this),card,danger(),v->{server.forget();sheet.dismiss();});
        sheet.show();
    }
    private void notes(ShareServer server){
        Sheet sheet=new Sheet(R.string.ui_notes,R.drawable.ui_text);
        if(server.notes.isEmpty())sheet.empty(getString(R.string.ui_no_notes),null,R.drawable.ui_text);
        else{
            sheet.hint(getString(R.string.ui_notes_copy));
            for(String value:server.notes){
                LinearLayout row=strip(sheet.group(),0);
                TextView text=stretch(label(row,value,15,INK,0,false),0);
                text.setMaxLines(6);text.setEllipsize(android.text.TextUtils.TruncateAt.END);
                glyph(row,R.drawable.ui_copy,32,6,accent(),Color.TRANSPARENT);
                press(row,Color.TRANSPARENT,12,v->{clipboard(value);sheet.dismiss();});
            }
            action(sheet.footer,getString(R.string.msg_clear),card,danger(),v->{server.notes.clear();sheet.dismiss();});
        }
        sheet.submit(R.string.msg_send_text,false,()->{
            sheet.dismiss();
            Sheet compose=new Sheet(R.string.msg_send_to_paired_computers,R.drawable.ui_text);
            EditText input=add(compose.body,new EditText(this),-1,-2,0);
            input.setHint(R.string.msg_type_or_paste_text);input.setTextSize(16);input.setMinLines(4);input.setMaxLines(8);
            input.setTextColor(INK);input.setHintTextColor(GREY);input.setGravity(Gravity.TOP|Gravity.START);
            input.setBackground(shape(card,16));input.setPadding(dp(15),dp(13),dp(15),dp(13));
            input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(16000)});
            TextView empty=compose.hint(getString(R.string.ui_enter_text));empty.setTextColor(danger());empty.setVisibility(View.GONE);
            compose.cancel(R.string.msg_cancel);
            compose.submit(R.string.msg_send,false,()->{
                if(input.length()==0){empty.setVisibility(View.VISIBLE);return;}
                if(active==server){server.notes.add(0,input.getText().toString());if(server.notes.size()>30)server.notes.remove(server.notes.size()-1);}
                compose.dismiss();
            });
            compose.show();
        });
        sheet.show();
    }
    private static final int INSTALL_SOURCE=43;
    private static final String PENDING_APK="history.pendingApk";
    private Uri pendingApk;
    private int openSequence;

    @Override protected void onSaveInstanceState(Bundle out){
        if(pendingApk!=null)out.putString(PENDING_APK,pendingApk.toString());
        super.onSaveInstanceState(out);
    }
    private void installSettings(Uri uri){
        pendingApk=uri;
        try{
            startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.fromParts("package",getPackageName(),null)),INSTALL_SOURCE);
        }catch(ActivityNotFoundException|SecurityException unavailable){
            try{startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES),INSTALL_SOURCE);}
            catch(RuntimeException missing){
                pendingApk=null;
                Toast.makeText(this,R.string.install_settings_missing,Toast.LENGTH_LONG).show();
            }
        }
    }
    private void openWith(Uri uri,String type,boolean returning){
        if(isFinishing()||isDestroyed()||pendingApk!=null)return;
        boolean apk=HistoryProvider.APK.equalsIgnoreCase(type);
        // Never open a replacement file as a result of granting install access.
        if(returning&&!apk){
            Toast.makeText(this,R.string.history_missing,Toast.LENGTH_LONG).show();return;
        }
        try{
            if(apk&&!getPackageManager().canRequestPackageInstalls()){
                if(returning)Toast.makeText(this,R.string.install_not_allowed,Toast.LENGTH_LONG).show();
                else confirm(R.string.install_title,getString(R.string.install_hint),R.string.msg_cancel,
                    R.string.install_open_settings,false,()->installSettings(uri));
                return;
            }
            Intent view=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,type==null?"*/*":type);
            view.setClipData(ClipData.newRawUri("",uri));
            view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(apk?view:Intent.createChooser(view,getString(R.string.history_open)));
        }catch(RuntimeException ex){
            Toast.makeText(this,apk?R.string.install_unavailable:R.string.history_no_viewer,Toast.LENGTH_LONG).show();
        }
    }
    private void prepareOpen(Uri uri,boolean returning){
        if(pendingApk!=null||!"content".equals(uri.getScheme()))return;
        final int id=++openSequence;
        new Thread(()->{
            try{
                String type=HistoryProvider.typeForOpen(getApplicationContext(),uri);
                ui.post(()->{if(openSequence==id)openWith(uri,type,returning);});
            }catch(Exception e){
                ui.post(()->{if(openSequence==id&&!isFinishing()&&!isDestroyed())
                    Toast.makeText(this,R.string.history_missing,Toast.LENGTH_LONG).show();});
            }
        },"Simply Send open record").start();
    }
    private void openRecord(Uri uri,String name){
        if(uri==null){
            confirm(R.string.history_pick_title,getString(R.string.history_pick_hint,name),R.string.msg_cancel,R.string.history_pick,false,()->{
                Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("*/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true);
                try{startActivityForResult(pick,42);}
                catch(RuntimeException e){Toast.makeText(this,R.string.msg_cannot_open_the_system_file_picker,Toast.LENGTH_LONG).show();}
            });
            return;
        }
        prepareOpen(uri,false);
    }
    private void history(){
        Sheet sheet=new Sheet(R.string.msg_transfer_log,R.drawable.ui_clock);
        java.util.Map<String,?> snapshot=getSharedPreferences("v2",0).getAll();
        String raw=snapshot.containsKey("history")?(String)snapshot.get("history"):"";
        org.json.JSONArray index=HistoryProvider.parse((String)snapshot.get(HistoryProvider.INDEX));
        int position=0;
        if(raw.trim().isEmpty())sheet.empty(getString(R.string.msg_no_records_yet),getString(R.string.ui_empty_history),R.drawable.ui_clock);
        else{
            sheet.hint(getString(R.string.ui_history_hint));
            sheet.hint(getString(R.string.log_phone_scope));
            LinearLayout group=null;String date="";
            for(String original:raw.split("\n")){
                Uri uri=HistoryProvider.link(index.optJSONObject(position++),original);
                if(original.isEmpty())continue;
                String line=Lang.history(this,original);
                int gap=line.indexOf("  ",13);
                if(gap<13||!line.substring(0,13).matches("[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}  ")){
                    sheet.note(line).setTextIsSelectable(true);group=null;continue;
                }
                if(group==null||!line.startsWith(date)){
                    date=line.substring(0,5);group=sheet.group();
                    TextView day=label(group,date,13,GREY,6,true);day.setPadding(dp(6),0,0,dp(6));
                }else divider(group);
                boolean incoming=original.startsWith("接收  ",13);
                boolean outgoing=original.startsWith("发送  ",13)||original.startsWith("打包下载  ",13);
                LinearLayout row=strip(group,0);
                glyph(row,incoming?R.drawable.ui_down:outgoing?R.drawable.ui_up:R.drawable.ui_doc,36,8,
                    incoming?positive():outgoing?accent():GREY,incoming?goodBg():outgoing?tint():soft());
                LinearLayout text=stretch(panel(row,0,0),11);
                String name=line.substring(gap+2);
                TextView file=label(text,name,15,INK,0,true);
                if(uri!=null||incoming||original.startsWith("发送  ",13)){
                    glyph(row,R.drawable.ui_next,26,3,accent(),Color.TRANSPARENT);
                    press(row,Color.TRANSPARENT,12,v->openRecord(uri,name));
                }else file.setTextIsSelectable(true);
                label(text,line.substring(13,gap)+"   ·   "+line.substring(6,11),13,GREY,4,false);
            }
            LinearLayout controls=pairRow(sheet.body,12);
            action(controls,getString(R.string.log_clear_all),card,danger(),v->
                confirm(R.string.log_clear_all,getString(R.string.log_clear_all_detail),
                    R.string.msg_cancel,R.string.msg_clear,true,()->{
                        stats.clearPhoneHistory();sheet.dismiss();history();
                    }));
        }
        sheet.show();
    }
    private void metric(LinearLayout row,int title,long amount,int color,boolean highlight){
        LinearLayout col=stretch(panel(row,0,0),row.getChildCount()>1?9:0);
        label(col,getString(title),13,highlight?0xffe2eeff:GREY,0,false);
        label(col,PhoneState.unit(amount),highlight?21:18,color,5,true);
    }
    private void usage(){
        PhoneState.Usage data=stats.usage(true);
        Sheet sheet=new Sheet(R.string.msg_data_usage_2,R.drawable.ui_chart);
        LinearLayout head=panel(sheet.body,0,17);head.setBackground(gradient(18));
        LinearLayout current=pairRow(head,0);
        metric(current,R.string.ui_traffic_today,data.today[0]+data.today[1],WHITE,true);
        metric(current,R.string.ui_traffic_month,data.month[0]+data.month[1],WHITE,true);
        LinearLayout totals=sheet.group();
        label(totals,getString(R.string.ui_total),14,INK,6,true);
        LinearLayout both=pairRow(totals,11);
        metric(both,R.string.ui_rx,data.all[0],accent(),false);metric(both,R.string.ui_tx,data.all[1],positive(),false);
        LinearLayout bar=pairRow(totals,13);bar.setPadding(0,0,0,dp(9));
        double sum=(double)data.all[0]+data.all[1];
        if(sum>0){
            for(int i=0;i<2;i++)if(data.all[i]>0){
                View part=new View(this);part.setBackground(shape(i==0?accent():positive(),4));
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(7),(float)(data.all[i]/sum));
                if(i==1&&data.all[0]>0)p.leftMargin=dp(3);bar.addView(part,p);
            }
        }else add(bar,new View(this),-1,dp(7),0).setBackground(shape(rule(),4));
        if(data.days.isEmpty()||sum==0)sheet.empty(getString(R.string.ui_no_data),getString(R.string.ui_empty_traffic),R.drawable.ui_chart);
        else{
            LinearLayout days=sheet.group();
            usageRow(days,getString(R.string.ui_daily),getString(R.string.ui_rx),getString(R.string.ui_tx),true);
            for(java.util.Map.Entry<String,long[]> e:data.days.entrySet()){
                long[] v=e.getValue();String day=e.getKey();divider(days);
                usageRow(days,day.substring(0,4)+"-"+day.substring(4,6)+"-"+day.substring(6),PhoneState.unit(v[0]),PhoneState.unit(v[1]),false);
            }
        }
        sheet.hint(getString(R.string.msg_includes_previews_and_transfers_since_the).trim());sheet.show();
    }
    private void usageRow(LinearLayout box,String a,String b,String c,boolean heading){
        LinearLayout row=pairRow(box,0);row.setPadding(0,dp(12),0,dp(12));
        String[] values={a,b,c};
        for(int i=0;i<3;i++){
            int color=heading?i==1?accent():i==2?positive():GREY:INK;
            TextView t=label(row,values[i],13,color,0,heading);
            t.setLayoutParams(new LinearLayout.LayoutParams(0,-2,i==0?1.2f:1));
            t.setGravity(i==0?Gravity.START:Gravity.END);
        }
    }
    private GradientDrawable gradient(int radius){
        GradientDrawable grad=new GradientDrawable(GradientDrawable.Orientation.TL_BR,night?new int[]{0xff22374d,0xff192a40}:new int[]{BLUE,0xff173fae});
        grad.setCornerRadius(dp(radius));return grad;
    }
    private void stopSharing(ShareServer s){
        if(active!=s)return;
        Runnable stop=()->{if(active==s)stopService(new Intent(this,LanService.class));};
        if(s.transfers.get()>0)confirm(R.string.msg_stop_active_transfers,getString(R.string.msg_unfinished_transfers_will_be_interrupted),R.string.msg_keep_transferring,R.string.msg_stop_sharing,true,stop);
        else stop.run();
    }
    private int verificationLabel(int status){
        return status==3?R.string.prep_both:status==2?R.string.prep_short:status==1?R.string.prep_ip:R.string.prep_wait;
    }
    private void preparation(LinearLayout hero,ShareServer server,String alias,int pale){
        boolean fallback=server!=null&&server.nameUnavailable&&alias.isEmpty();
        int step=server==null?stage:!alias.isEmpty()||fallback?6:server.announcing?5:4;
        int[] titles={R.string.prep_wifi,R.string.prep_storage,R.string.prep_server,
            R.string.prep_home,R.string.prep_probing,R.string.prep_announce,
            fallback?R.string.prep_timeout:R.string.prep_done};
        int percent=new int[]{0,15,30,50,70,85,100}[step];
        LinearLayout row=pairRow(hero,16);
        int mint=night?0xff88c8bb:0xffa8ffe3;
        TextView task=stretch(label(row,getString(titles[step]),14,WHITE,0,true),0);
        task.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        TextView amount=label(row,percent+"%",14,mint,0,true);
        amount.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        LinearLayout track=pairRow(hero,8);
        track.setBackground(shape(0x46ffffff,8));track.setWeightSum(100f);
        if(percent>0){
            View completed=new View(this);completed.setBackground(shape(mint,8));
            track.addView(completed,new LinearLayout.LayoutParams(0,dp(6),percent));
        }
        track.setMinimumHeight(dp(6));
        if(server!=null&&alias.isEmpty())label(hero,getString(fallback?R.string.prep_failed:R.string.prep_hint),13,pale,10,false);
    }
    private boolean sharingNotificationHidden(){
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                !=PackageManager.PERMISSION_GRANTED)return true;
        NotificationManager manager=getSystemService(NotificationManager.class);
        if(manager==null||!manager.areNotificationsEnabled())return true;
        NotificationChannel channel=manager.getNotificationChannel(LanService.CHANNEL);
        return channel!=null&&channel.getImportance()==NotificationManager.IMPORTANCE_NONE;
    }
    private void notificationHint(LinearLayout hero,int strong){
        LinearLayout row=pairRow(hero,12);
        row.setPadding(dp(12),dp(9),dp(10),dp(9));
        row.setMinimumHeight(dp(48));
        glyph(row,R.drawable.ui_warning,23,1,night?0xffffd499:0xffffe0a4,Color.TRANSPARENT);
        TextView hint=stretch(label(row,getString(R.string.sharing_without_notice),14,strong,0,false),9);
        hint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        glyph(row,R.drawable.ui_next,20,1,strong,Color.TRANSPARENT);
        row.setContentDescription(getString(R.string.sharing_without_notice)+" "+getString(R.string.open_notifications));
        row.setFocusable(true);
        press(row,night?0xff3b4149:0x22ffffff,13,v->{
            try{
                startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
            }catch(Exception unavailable){
                try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
                catch(Exception ignored){Toast.makeText(this,R.string.open_notifications,Toast.LENGTH_LONG).show();}
            }
        });
    }
    private void render(){
        ShareServer s=active;
        String saved=prefs.getString(TREE,"");
        boolean all=prefs.getBoolean(ALL,false);
        boolean on=s!=null, chosen=all?AllStorage.granted(this):!saved.isEmpty();
        String alias=on?s.alias:"";
        int verified=on?s.centerStatus():0;
        String state=saved+starting+stage+message+all+chosen+(on?verified+"/"+s.announcing+"/"+s.nameUnavailable:"")+(on?s.host+alias+s.code+s.received.get()+"/"+s.devices.size()+"/"+s.notes.size():"");
        if(state.equals(last)){if(on&&flow!=null){flow.setText(Lang.rates(this,s.rates));if(chart!=null)chart.invalidate();if(++lastSample%4==0&&totals!=null)totals.setText(stats.counters(false));}return;}last=state;
        page.removeAllViews();chart=null;totals=null;flow=null;
        LinearLayout bar=panel(page,0,0);bar.setOrientation(LinearLayout.HORIZONTAL);bar.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=add(bar,new ImageView(this),dp(42),dp(42),0);logo.setImageResource(R.drawable.celadon);
        logo.setBackground(shape(0xffdef4ea,11));logo.setClipToOutline(true);
        TextView title=label(bar,getString(R.string.msg_home_title),25,INK,0,true);
        title.setGravity(Gravity.CENTER_VERTICAL);title.setPadding(dp(10),0,dp(4),0);title.setSingleLine(true);title.setAutoSizeTextTypeUniformWithConfiguration(12,25,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,dp(46),1));
        TextView lang=label(bar,getString(R.string.lang_code)+" ▾",14,INK,0,true);
        lang.setContentDescription(getString(R.string.msg_change_language));lang.setGravity(Gravity.CENTER);lang.setFocusable(true);
        lang.setLayoutParams(new LinearLayout.LayoutParams(dp(68),dp(42)));lang.setBackground(shape(card,14));
        press(lang,card,14,v->languageMenu());
        TextView moon=label(bar,night?"☀":"☾",24,INK,0,false);moon.setGravity(Gravity.CENTER);
        moon.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(46)));moon.setContentDescription(getString(R.string.msg_toggle_theme));
        press(moon,Color.TRANSPARENT,24,v->{prefs.edit().putInt("theme",night?1:2).apply();recreate();});
        TextView badge=label(page,on?s.readOnly?getString(R.string.msg_read_only_2):getString(R.string.msg_sharing):starting?getString(R.string.msg_starting):getString(R.string.msg_off_2),13,on?positive():GREY,0,true);
        LinearLayout.LayoutParams statusParams=new LinearLayout.LayoutParams(-2,-2);statusParams.topMargin=dp(12);badge.setLayoutParams(statusParams);badge.setPadding(dp(12),dp(7),dp(12),dp(7));
        badge.setBackground(shape(on?goodBg():card,30));
        LinearLayout hero=panel(page,12,21);
        hero.setBackground(gradient(24));
        int pale=night?0xffb3c5da:0xffdbe6ff;
        int strong=night?0xffdce8f6:WHITE;
        // Keep the same heading and primary slot above all connection-specific details.
        label(hero,getString(R.string.msg_share_files_over_wi_fi),23,strong,0,true);
        int cta=on?R.string.msg_stop_sharing:starting?R.string.msg_starting_2:chosen?R.string.msg_start_sharing:all?R.string.msg_allow_access_to_all_files:R.string.msg_select_a_folder;
        button(hero,starting&&!on?getString(R.string.prep_title):getString(cta),
            night?(on?STOP_NIGHT_BG:0xff304f73):WHITE,
            night?(on?STOP_NIGHT_TEXT:0xffdae9ff):(on?0xffb63638:BLUE),v->{
            if(on){stopSharing(s);return;}
            if(starting||active!=null)return;
            if(chosen)requestStart();else if(all)authorize();else choose();
        });
        if(on&&sharingNotificationHidden())notificationHint(hero,strong);
        if(on||starting)preparation(hero,s,alias,pale);
        if(on){
            if(!alias.isEmpty())label(hero,device(prefs)+getString(R.string.msg_open_in_browser),14,pale,13,false);
            TextView url=label(hero,s.scheme+(alias.isEmpty()?s.host:alias),22,strong,8,true);
            url.setMaxLines(1);url.setAutoSizeTextTypeUniformWithConfiguration(10,22,1,1);
            url.setMinHeight(dp(32));url.setTextIsSelectable(true);
            if(!alias.isEmpty()){
                TextView fallback=label(hero,getString(R.string.msg_backup)+s.scheme+s.host,15,pale,5,false);
                fallback.setTextIsSelectable(true);
            }
            TextView check=label(hero,(verified==0?"":"✓  ")+getString(verificationLabel(verified)),13,verified==0?pale:(night?0xff98d2c7:0xffa8ffe3),8,verified!=0);
            check.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            label(hero,getString(R.string.msg_pairing_code),14,pale,14,false);
            TextView pin=label(hero,s.code.substring(0,3)+" "+s.code.substring(3),36,strong,4,true);
            pin.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);pin.setLetterSpacing(.08f);
            LinearLayout help=pairRow(hero,10);
            help.setMinimumHeight(dp(48));help.setPadding(dp(12),dp(6),dp(9),dp(6));
            glyph(help,R.drawable.ui_wifi,21,0,strong,Color.TRANSPARENT);
            stretch(label(help,getString(R.string.help_title),15,strong,0,true),10);
            glyph(help,R.drawable.ui_next,22,2,pale,Color.TRANSPARENT);
            press(help,night?0x10ffffff:0x24ffffff,14,v->connectionHelp());
            int mins=prefs.getInt("idle",30);

            label(hero,getString(R.string.msg_files_received)+s.received.get()+getString(R.string.msg_label_)+(mins==0?getString(R.string.msg_stop_manually):getString(R.string.msg_stop_after)+mins+getString(R.string.msg_min_idle)),13,pale,14,false);
            if(!s.fingerprint.isEmpty())button(hero,getString(R.string.msg_view_https_fingerprint),night?0xff2c435c:WHITE,night?strong:BLUE,v->fingerprint(s));
        }else if(!starting){
            label(hero,getString(R.string.msg_join_the_same_wi_fi_network),15,pale,15,false)
                .setBreakStrategy(android.text.Layout.BREAK_STRATEGY_BALANCED);
        }
        if(!message.isEmpty()){
            label(page,message,14,danger(),16,true);
            if(!on&&!starting)action(pairRow(page,10),getString(R.string.help_title),tint(),accent(),v->connectionHelp());
        }
        if(on){
            LinearLayout activity=panel(page,14,16);activity.setBackground(shape(card,20));
            LinearLayout top=pairRow(activity,0);
            label(top,getString(R.string.msg_live_speed_60_s),14,INK,0,true).setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
            label(top,getString(R.string.msg_history),13,night?0xff95b8ff:BLUE,0,true).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
            flow=label(activity,Lang.rates(this,s.rates),14,INK,12,true);
            chart=add(activity,new TrafficChart(this,s,night),-1,dp(80),8);
            totals=label(activity,stats.counters(false),12,GREY,6,false);
            activity.setOnClickListener(v->usage());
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
            button(folder,all?getString(R.string.msg_share_one_folder):getString(R.string.msg_share_all_accessible_storage),tint(),accent(),v->scope(!all));
            if(!all && chosen)button(folder,getString(R.string.msg_change_folder),soft(),GREY,v->choose());
        }
        if(on){
            button(page,getString(R.string.msg_shared_text)+s.notes.size(),card,INK,v->notes(s));

        }else if(!starting)button(page,getString(R.string.msg_settings)+prefs.getString("label","jc")+".local:"+prefs.getInt("port",8787),card,INK,v->settings());
        LinearLayout history=pairRow(page,14);
        cell(history,getString(R.string.msg_transfer_log),card,INK,v->history());
        cell(history,getString(R.string.msg_data_usage_2),card,INK,v->usage());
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

