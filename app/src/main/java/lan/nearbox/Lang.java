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
    private static final String[] tags={"","zh-CN","en"};
    static int mode(Context c){
        if(Build.VERSION.SDK_INT>=33){
            LocaleList list=c.getSystemService(LocaleManager.class).getApplicationLocales();
            return list==null||list.isEmpty()?0:"zh".equals(list.get(0).getLanguage())?1:2;
        }
        int n=c.getSharedPreferences(LanService.PREFS,0).getInt(KEY,0);
        return n==1||n==2?n:0;
    }
    static void choose(Activity c,int n){
        if(mode(c)==n)return;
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
        return "简传".equals(c.getString(R.string.app_name))?value:value.replace("接收 ","Receive ").replace("发送 ","Send ");
    }
    // Only translate the verb at the start of a log record. Leave names untouched.
    private static final String[] verbs={
        "移入回收站", "Moved to trash",
        "清除", "Permanently deleted",
        "还原", "Restored",
        "撤销", "Undid",
        "复制", "Copied",
        "重命名", "Renamed",
        "移动", "Moved",
        "接收", "Received",
        "解压", "Extracted",
        "压缩", "Compressed",
        "打包下载", "Downloaded ZIP",
        "发送", "Sent"
    };
    static String history(Context c,String raw){
        if("简传".equals(c.getString(R.string.app_name)))return raw;
        String[] rows=raw.split("\n",-1);
        for(int i=0;i<rows.length;i++){
            String row=rows[i];
            if(row.length()<14)continue;
            for(int k=0;k<verbs.length;k+=2){
                if(row.startsWith(verbs[k]+"  ",13)){
                    String name=row.substring(15+verbs[k].length());
                    if(verbs[k].equals("打包下载"))name=name.replaceFirst("^(\\d+) 项$","$1 items");
                    rows[i]=row.substring(0,13)+verbs[k+1]+"  "+name;
                    break;
                }
            }
        }
        return String.join("\n",rows);
    }
}

