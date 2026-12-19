package lan.nearbox;

import android.content.*;
import android.graphics.*;
import java.io.*;
import java.util.StringJoiner;
import org.json.*;

final class PhoneState extends ShareServer.State {
    private final SharedPreferences prefs;
    final Context ctx;
    PhoneState(Context c){ctx=c.getApplicationContext();prefs=ctx.getSharedPreferences("v2",0);}
    @Override File scratch(){return ctx.getCacheDir();}
    @Override String publicId(){return ctx.getSharedPreferences("local",0).getString("deviceId","");}
    @Override void connected(String ip){
        if(!ctx.getSharedPreferences("local",0).getBoolean("notify",true))return;
        try{
            android.app.NotificationManager nm=ctx.getSystemService(android.app.NotificationManager.class);
            nm.createNotificationChannel(new android.app.NotificationChannel("connections",Lang.text(ctx, R.string.msg_device_connections),android.app.NotificationManager.IMPORTANCE_DEFAULT));
            android.app.PendingIntent view=android.app.PendingIntent.getActivity(ctx,3,new Intent(ctx,Home.class),android.app.PendingIntent.FLAG_IMMUTABLE);
            nm.notify(3,new android.app.Notification.Builder(ctx,"connections").setSmallIcon(R.drawable.arrows)
                .setContentTitle(Lang.text(ctx, R.string.msg_simply_send_device_connected)).setContentText(ip+Lang.text(ctx, R.string.msg_paired_tap_to_manage_connections)).setAutoCancel(true)
                .setVisibility(android.app.Notification.VISIBILITY_PRIVATE).setContentIntent(view).build());
        }catch(Exception ignored){}
    }
    static String day(){return new java.text.SimpleDateFormat("yyyyMMdd",java.util.Locale.US).format(new java.util.Date());}
    @Override void sample(long rx,long tx){
        String k="traffic"+day();
        prefs.edit().putLong(k+"R",prefs.getLong(k+"R",0)+rx).putLong(k+"T",prefs.getLong(k+"T",0)+tx).apply();
    }
    static String unit(long x){
        double n=x;int i=0;while(n>=1024&&i<4){n/=1024;i++;}
        return String.format(java.util.Locale.US,i==0?"%.0f %s":"%.1f %s",n,new String[]{"B","KB","MB","GB","TB"}[i]);
    }
    static final class Usage{
        final long[] today=new long[2],month=new long[2],all=new long[2];
        final java.util.TreeMap<String,long[]> days=new java.util.TreeMap<>(java.util.Collections.reverseOrder());
    }
    Usage usage(boolean full){
        Usage data=new Usage();
        String today=day(),month=today.substring(0,6);
        for(java.util.Map.Entry<String,?> e:prefs.getAll().entrySet()){
            String k=e.getKey();if(!k.matches("traffic[0-9]{8}[RT]"))continue;
            int col=k.endsWith("R")?0:1;long n=(Long)e.getValue();
            data.all[col]+=n;
            String date=k.substring(7,15);
            if(date.equals(today))data.today[col]+=n;
            if(date.startsWith(month))data.month[col]+=n;
            if(full)data.days.computeIfAbsent(date,d->new long[2])[col]+=n;
        }
        return data;
    }
    String counters(boolean full){
        Usage data=usage(full);
        long[] day=data.today,m=data.month,all=data.all;
        java.util.Map<String,long[]> rows=data.days;
        String text=Lang.text(ctx, R.string.msg_today)+unit(day[0])+Lang.text(ctx, R.string.msg_label__2)+unit(day[1])+Lang.text(ctx, R.string.msg_month)+unit(m[0]+m[1]);
        if(!full)return text;
        StringBuilder line=new StringBuilder(Lang.text(ctx, R.string.msg_today_2)+unit(day[0]+day[1])+Lang.text(ctx, R.string.msg_month_2)+unit(m[0]+m[1])+Lang.text(ctx, R.string.msg_total_received)+unit(all[0])+Lang.text(ctx, R.string.msg_sent)+unit(all[1])+Lang.text(ctx, R.string.msg_date_received_sent));
        for(java.util.Map.Entry<String,long[]> e:rows.entrySet()){
            String d=e.getKey();line.append(d.substring(0,4)+"-"+d.substring(4,6)+"-"+d.substring(6)+"    "+unit(e.getValue()[0])+"    "+unit(e.getValue()[1])+"\n");
        }
        return line.toString()+Lang.text(ctx, R.string.msg_includes_previews_and_transfers_since_the);
    }
    @Override String get(String name){return prefs.getString(name,"");}
    @Override boolean commitBin(String name,String value){return prefs.edit().putString(name,value).commit();}
    // All live and retiring server instances share this single phone log (100 rows).
    // Keep text, owner and optional open-file grant together in one preferences edit.
    private static final Object LOG_LOCK=new Object();
    @Override void record(String scope,String row,ShareServer.Storage fs,ShareServer.Entry file){
        synchronized(LOG_LOCK){
            String text=prependLog(get("history"),row);
            String index=HistoryProvider.prepend(get(HistoryProvider.INDEX),text,scope,fs,file);
            prefs.edit().putString("history",text).putString(HistoryProvider.INDEX,index).apply();
        }
    }
    @Override String webHistory(String scope,boolean clear){
        if(scope==null||scope.isEmpty())return "";
        synchronized(LOG_LOCK){
            String[] rows=get("history").split("\n");
            JSONArray index=HistoryProvider.parse(get(HistoryProvider.INDEX));
            StringJoiner visible=new StringJoiner("\n"),remaining=new StringJoiner("\n");
            JSONArray kept=new JSONArray();
            boolean changed=false;
            for(int i=0;i<rows.length;i++){
                if(rows[i].isEmpty())continue;
                JSONObject item=index.optJSONObject(i);
                // Never infer ownership from a matching file name, timestamp or old folder path.
                boolean aligned=item!=null&&rows[i].equals(item.optString("row"));
                if(aligned&&scope.equals(item.optString("scope"))){
                    if(clear)changed=true;else visible.add(rows[i]);
                }else if(clear){
                    remaining.add(rows[i]);
                    kept.put(aligned?item:JSONObject.NULL);
                }
            }
            if(changed)prefs.edit().putString("history",remaining.toString())
                .putString(HistoryProvider.INDEX,kept.toString()).apply();
            return visible.toString();
        }
    }
    void clearPhoneHistory(){
        synchronized(LOG_LOCK){prefs.edit().remove("history").remove(HistoryProvider.INDEX).apply();}
    }
    @Override void put(String name,String value){
        SharedPreferences.Editor editor=prefs.edit().putString(name,value);
        if("history".equals(name))editor.remove(HistoryProvider.INDEX);
        if(name.startsWith("bin:"))editor.commit();else editor.apply();
    }
    @Override byte[] thumbnail(ShareServer.Storage fs,ShareServer.Entry file)throws IOException{
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
        try(InputStream in=fs.read(file)){BitmapFactory.decodeStream(in,null,o);}
        if(o.outWidth<1||o.outHeight<1)throw new IOException();
        o.inJustDecodeBounds=false;o.inSampleSize=1;
        while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>512)o.inSampleSize*=2;
        try(InputStream in=fs.read(file)){
            Bitmap img=BitmapFactory.decodeStream(in,null,o);if(img==null)throw new IOException();
            try{ByteArrayOutputStream b=new ByteArrayOutputStream();img.compress(Bitmap.CompressFormat.JPEG,83,b);return b.toByteArray();}
            finally{img.recycle();}
        }
    }
}
