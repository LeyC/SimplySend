package lan.nearbox;

import android.app.Activity;
import android.app.LocaleManager;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.os.LocaleList;
import java.util.Locale;

final class Lang {
    static final String KEY="uiLanguage";
    private static final String[] tags={"","zh-CN","en","fr","de","es","ja","ko","zh-Hant"};
    static String[] choices(Context c){
        return new String[]{c.getString(R.string.msg_system_language),"简体中文","English","Français","Deutsch","Español","日本語","한국어","繁體中文"};
    }
    static int mode(Context c){
        if(Build.VERSION.SDK_INT>=33){
            LocaleList list=c.getSystemService(LocaleManager.class).getApplicationLocales();
            if(list==null||list.isEmpty())return 0;
            Locale locale=list.get(0);
            String language=locale.getLanguage();
            if("zh".equals(language)&&("Hant".equals(locale.getScript())||
                (locale.getScript().isEmpty()&&java.util.Arrays.asList("TW","HK","MO").contains(locale.getCountry()))))return 8;
            for(int i=1;i<tags.length;i++)if(Locale.forLanguageTag(tags[i]).getLanguage().equals(language))return i;
            return 0;
        }
        int n=c.getSharedPreferences(LanService.PREFS,0).getInt(KEY,0);
        return n>=0&&n<tags.length?n:0;
    }
    static void choose(Activity c,int n){
        if(n<0||n>=tags.length||mode(c)==n)return;
        if(Build.VERSION.SDK_INT>=33){
            c.getSystemService(LocaleManager.class).setApplicationLocales(LocaleList.forLanguageTags(tags[n]));
        }else{
            c.getSharedPreferences(LanService.PREFS,0).edit().putInt(KEY,n).apply();
            c.recreate();
        }
        try{android.service.quicksettings.TileService.requestListeningState(c,new android.content.ComponentName(c,QuickTile.class));}catch(Exception ignored){}
    }
    static Context localized(Context c){
        if(Build.VERSION.SDK_INT>=33)return c;
        int n=mode(c);
        if(n==0)return c;
        Locale locale=Locale.forLanguageTag(tags[n]);
        if(locale.equals(c.getResources().getConfiguration().getLocales().get(0)))return c;
        Configuration delta=new Configuration();
        delta.setLocale(locale);
        return c.createConfigurationContext(delta);
    }
    static String text(Context c,int id){return localized(c).getString(id);}
    static String rates(Context c,String value){
        return value.replace("接收 ",c.getString(R.string.lang_speed_in)+" ").replace("发送 ",c.getString(R.string.lang_speed_out)+" ");
    }
    // Only translate the verb at the start of a log record. Leave names untouched.
    private static final String[] verbs={"移入回收站","清除","还原","撤销","复制","重命名","移动","接收","解压","压缩","打包下载","发送"};
    private static final int[] labels={R.string.lang_trashed,R.string.lang_purged,R.string.lang_restored,R.string.lang_undone,R.string.lang_copied,R.string.lang_renamed,R.string.lang_moved,R.string.lang_received,R.string.lang_extracted,R.string.lang_compressed,R.string.lang_downloaded,R.string.lang_sent};
    static String history(Context c,String raw){
        String[] rows=raw.split("\n",-1);
        for(int i=0;i<rows.length;i++){
            String row=rows[i];
            if(row.length()<14)continue;
            for(int k=0;k<verbs.length;k++){
                if(row.startsWith(verbs[k]+"  ",13)){
                    String name=row.substring(15+verbs[k].length());
                    if(verbs[k].equals("打包下载"))name=name.replaceFirst("^(\\d+) 项$","$1 "+c.getString(R.string.lang_items));
                    rows[i]=row.substring(0,13)+c.getString(labels[k])+"  "+name;
                    break;
                }
            }
        }
        return String.join("\n",rows);
    }
}

