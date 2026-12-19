package lan.nearbox;

import android.content.Context;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.LinkedBlockingQueue;
import android.graphics.Color;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.Executor;
import static lan.nearbox.R.string.*;

/** One sheet and a small, in-memory decision tree. Closing it discards the answers. */
final class ConnectionHelp {
    private static final Executor workers=new ThreadPoolExecutor(0,1,20L,TimeUnit.SECONDS,new LinkedBlockingQueue<>(),r->new Thread(r,"Simply Send diagnostics"));
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Home h;
    private final SheetHost.Sheet sheet;
    private final ArrayDeque<Runnable> pages=new ArrayDeque<>();
    private ConnectionCheck check;
    private ShareServer server;
    private int request;
    private LinearLayout options;
    ConnectionHelp(Home home){
        h=home;sheet=h.new Sheet(help_title,R.drawable.ui_wifi);
        sheet.dialog.setOnKeyListener((d,k,e)->{
            if(k!=KeyEvent.KEYCODE_BACK||pages.size()<2)return false;
            if(e.getAction()==KeyEvent.ACTION_UP&&!e.isCanceled())back();
            return true;
        });
    }
    void open(){sheet.show();scan();}
    private void scan(){
        final int id=++request;pages.clear();clear();
        sheet.footer.setVisibility(View.GONE);
        sheet.empty(text(help_checking),text(help_scope),R.drawable.ui_wifi);
        final Context app=h.getApplicationContext();
        final ShareServer current=LanService.active;
        workers.execute(()->{
            ConnectionCheck status=ConnectionCheck.read(app,current);
            ui.post(()->{
                if(id!=request||!sheet.dialog.isShowing()||h.isDestroyed())return;
                if(current!=LanService.active){scan();return;}
                show(status);
            });
        });
    }
    void show(ConnectionCheck report){
        server=LanService.active;
        if(!sheet.dialog.isShowing())sheet.show();
        check=report;pages.clear();push(this::overview);
    }
    private String text(int id){return h.getString(id);}
    private void clear(){
        options=null;sheet.body.removeAllViews();sheet.footer.removeAllViews();
        sheet.scroll.scrollTo(0,0);
    }
    private void push(Runnable page){
        if(pages.size()>=12)while(pages.size()>1)pages.pop();
        pages.push(page);paint();
    }
    private void back(){if(pages.size()>1)pages.pop();paint();}
    private void paint(){
        if(server!=LanService.active){scan();return;}
        clear();pages.peek().run();
        if(pages.size()==1)sheet.cancel(msg_close);
        else h.action(sheet.footer,text(help_back),h.card,h.INK,v->back());
        sheet.submit(help_recheck,false,this::scan);
        sheet.scroll.post(()->sheet.scroll.scrollTo(0,0));
    }
    private void topic(int id){
        options=null;
        TextView title=h.label(sheet.body,text(id),16,h.INK,sheet.body.getChildCount()==0?0:15,true);
        title.setPadding(h.dp(5),0,h.dp(5),0);
        if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
    }
    private void option(int label,Runnable page){
        if(options==null)options=sheet.group();else h.divider(options);
        LinearLayout row=h.strip(options,0);
        h.stretch(h.label(row,text(label),15,h.INK,0,false),0);
        h.glyph(row,R.drawable.ui_next,25,3,h.accent(),Color.TRANSPARENT);
        h.press(row,Color.TRANSPARENT,12,v->{
            if(label==help_restart){while(pages.size()>1)pages.pop();paint();}
            else push(page);
        });
    }
    private void answer(int label,int advice){option(label,()->solution(advice));}
    private void recommendation(int id,boolean attention){
        String[] parts=(id==fix_wait?h.getString(id,check.waitSeconds):text(id)).split("\n",2);
        LinearLayout g=sheet.group();
        LinearLayout top=h.pairRow(g,4);
        int color=attention?h.danger():h.accent();
        h.glyph(top,attention?R.drawable.ui_warning:R.drawable.ui_wifi,24,2,color,Color.TRANSPARENT);
        h.stretch(h.label(top,parts[0],15,color,0,true),6);
        if(parts.length>1){
            TextView detail=h.label(g,parts[1],14,h.INK,7,false);
            detail.setLineSpacing(h.dp(4),1);detail.setPadding(h.dp(3),0,h.dp(3),h.dp(6));
        }
        if(id==fix_cert&&!check.fingerprint.isEmpty()){
            TextView hash=h.label(g,"SHA-256\n"+check.fingerprint,13,h.GREY,7,false);
            hash.setTextIsSelectable(true);
        }
        options=null;
    }
    private void address(){
        if(!check.running||check.url.isEmpty()||!check.listening||check.networkBlocked())return;
        LinearLayout row=h.strip(sheet.group(),0);
        LinearLayout pair=h.stretch(h.panel(row,0,0),0);
        h.label(pair,text(help_current),13,h.GREY,0,false);
        h.label(pair,check.url,16,h.accent(),4,true);
        h.glyph(row,R.drawable.ui_copy,32,6,h.accent(),h.tint());
        row.setContentDescription(text(help_copy)+" "+check.url);
        h.press(row,Color.TRANSPARENT,12,v->{
            if(server!=LanService.active){scan();return;}
            h.clipboard(check.url);
        });
        options=null;
    }
    private int center(){
        return check.verified==3?prep_both:check.verified==2?prep_short:check.verified==1?prep_ip:prep_unverified;
    }
    private void overview(){
        boolean blocked=check.blocked();
        int color=blocked?h.danger():h.positive();
        LinearLayout summary=sheet.group();
        summary.setBackground(h.shape(blocked?(h.night?0xff492d39:0xffffeee9):h.goodBg(),18));
        LinearLayout status=h.pairRow(summary,5);
        h.glyph(status,blocked?R.drawable.ui_warning:R.drawable.ui_check,23,2,color,Color.TRANSPARENT);
        h.stretch(h.label(status,text(!check.running?check.booting?help_checking:help_off:blocked?help_attention:help_ok),16,color,0,true),7);
        if(check.running){
            String network=check.unknown?text(fact_unknown):!check.wifi?text(fact_nowifi):check.ipv4?check.ipv6?"IPv4 + IPv6":"IPv4":check.ipv6?"IPv6":text(fact_no4);
            h.label(summary,network+"   ·   "+text(center()),13,h.INK,5,false).setPadding(h.dp(4),0,0,h.dp(5));
        }else if(!check.notice.isEmpty())h.label(summary,check.notice,14,h.INK,7,false);
        List<Integer> found=check.findings();
        for(int issue:found)recommendation(issue,blocked||issue==fix_wait||issue==fix_code);
        address();
        if(!blocked){
            topic(help_symptom);
            if(!check.pendingName&&!check.failedName)option(sym_short,this::shortName);
            option(sym_empty,this::proxy);
            option(sym_timeout,()->{sheet.hint(text(help_refused));address();network();});
            if(!check.wrongCode&&check.waitSeconds==0)answer(sym_pair,fix_pair);
            answer(sym_tls,check.secure?fix_cert:fix_http);
        }else topic(help_more);
        option(sym_more,this::more);
        option(help_details,this::details);
        sheet.hint(text(help_scope));
    }
    private void details(){
        topic(help_details);
        LinearLayout g=sheet.group();
        fact(g,fact_wifi,text(check.unknown?fact_unknown:check.wifi?fact_active:fact_nowifi));
        fact(g,fact_family,check.unknown?text(fact_unknown):check.ipv4?(check.ipv6?"IPv4 + IPv6":"IPv4"):check.ipv6?"IPv6":text(fact_no4));
        fact(g,fact_vpn,text(check.vpn?fact_active:check.unknown?fact_unknown:fact_none));
        fact(g,fact_proxy,text(check.proxy?fact_config:check.unknown?fact_unknown:fact_none));
        fact(g,fact_portal,text(check.portal?fact_detected:check.unknown?fact_unknown:fact_none));
        if(check.saver)fact(g,fact_battery,text(fact_active));
        fact(g,fact_storage,text(check.noFolder?fact_notset:check.denied?fact_denied:fact_ready));
        if(check.running){
            fact(g,fact_listener,text(check.listening?fact_ready:help_off));
            fact(g,fact_home,text(check.responding?fact_pass:fact_fail));
            fact(g,fact_alias,check.alias.isEmpty()?text(check.failedName?prep_manual:prep_check_name):check.alias);
            fact(g,prep_center,text(center()));
            fact(g,fact_access,text(check.readonly?msg_read_only:msg_read_and_write));
        }
        sheet.hint(text(help_limits));address();
    }
    private void fact(LinearLayout g,int title,String value){
        if(g.getChildCount()>0)h.divider(g);
        LinearLayout row=h.strip(g,0);
        TextView left=h.label(row,text(title),14,h.GREY,0,false);
        left.setLayoutParams(new LinearLayout.LayoutParams(0,-2,.72f));
        TextView right=h.stretch(h.label(row,value,14,h.INK,0,true),7);
        right.setGravity(Gravity.END);right.setTextIsSelectable(true);
    }
    private void shortName(){
        if(check.ipConfirmed()){
            recommendation(fix_name,false);address();topic(help_pc);
            proxyOptions();
        }else{
            address();topic(help_try_ip);
            option(ans_ip_ok,()->{recommendation(fix_name,false);topic(help_pc);proxyOptions();});
            option(ans_ip_no,()->{sheet.hint(text(help_refused));network();});
            option(ans_not_sure,this::proxy);
        }
    }
    private void proxy(){
        topic(help_pc);sheet.hint(text(help_tun_note));proxyOptions();
    }
    private void proxyOptions(){
        answer(ans_tun,fix_tun);
        answer(ans_system,fix_pc_proxy);
        answer(ans_corp,fix_corp);
        option(ans_no_proxy,this::network);
        answer(ans_not_sure,fix_compare);
    }
    private void network(){
        if(check.portal){solution(fix_portal);return;}
        if(check.otherSubnet){solution(fix_subnet);return;}
        if(check.verified==3)sheet.hint(text(help_received));
        topic(help_where);
        answer(ans_public,fix_public);
        option(ans_home,this::computer);
        answer(ans_other,fix_other);
        answer(ans_hotspot,fix_hotspot);
        answer(ans_not_sure,fix_compare);
    }
    private void computer(){
        topic(help_computer);
        answer(ans_v6,fix_pc_v6);
        answer(ans_wired,fix_wired);
        answer(ans_mixed,fix_isolation);
        answer(ans_not_sure,fix_compare);
    }
    private void more(){
        topic(help_more);
        answer(sym_forbidden,fix_forbidden);
        answer(sym_conflict,fix_device);
        answer(sym_sleep,check.saver?fix_battery:fix_sleep);
        answer(sym_blank,fix_browser);
        answer(sym_upload,check.readonly?fix_readonly:fix_write);
        answer(sym_blocked,fix_firewall);
        answer(sym_center,fix_center);
        answer(sym_old,fix_bookmark);
        if(!check.vpn&&!check.proxy)answer(sym_phone,fix_hidden);
        answer(sym_slow,fix_speed);
        answer(sym_unknown,fix_compare);
    }
    private void solution(int id){
        recommendation(id,false);
        if(id==fix_sleep||id==fix_battery){
            if(check.idle>0)sheet.hint(h.getString(help_idle,check.idle));
            if(check.stopOnExit)sheet.hint(text(help_disconnect));
        }else if(id!=fix_write&&id!=fix_readonly)address();
        if(id==fix_tun||id==fix_pc_proxy||id==fix_compare||id==fix_name)sheet.hint(text(help_proxy_hint));
        topic(help_next);
        if((id==fix_tun||id==fix_pc_proxy||id==fix_compare||id==fix_name||id==fix_firewall||id==fix_browser)&&check.verified!=3)
            option(sym_network,this::network);
        if(id!=fix_tun&&id!=fix_pc_proxy&&id!=fix_corp)option(sym_proxy,this::proxy);
        option(help_restart,this::overview);
    }
}
