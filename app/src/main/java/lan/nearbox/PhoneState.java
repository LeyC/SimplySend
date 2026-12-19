package lan.nearbox;

import android.content.*;
import android.graphics.*;
import java.io.*;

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
            nm.createNotificationChannel(new android.app.NotificationChannel("connections","设备连接",android.app.NotificationManager.IMPORTANCE_DEFAULT));
            android.app.PendingIntent view=android.app.PendingIntent.getActivity(ctx,3,new Intent(ctx,Home.class),android.app.PendingIntent.FLAG_IMMUTABLE);
            nm.notify(3,new android.app.Notification.Builder(ctx,"connections").setSmallIcon(R.drawable.arrows)
                .setContentTitle("近传 · 有设备已连接").setContentText(ip+"  已配对，点此管理连接").setAutoCancel(true)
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
    String counters(boolean full){
        String today=day(),month=today.substring(0,6);
        long[] day=new long[2],m=new long[2],all=new long[2];
        java.util.TreeMap<String,long[]> rows=new java.util.TreeMap<>(java.util.Collections.reverseOrder());
        for(java.util.Map.Entry<String,?> e:prefs.getAll().entrySet()){
            String k=e.getKey();if(!k.matches("traffic[0-9]{8}[RT]"))continue;
            int col=k.endsWith("R")?0:1;long n=(Long)e.getValue();
            all[col]+=n;
            String date=k.substring(7,15);
            if(date.equals(today))day[col]+=n;
            if(date.startsWith(month))m[col]+=n;
            if(full)rows.computeIfAbsent(date,d->new long[2])[col]+=n;
        }
        String text="今日接收 "+unit(day[0])+"    发送 "+unit(day[1])+"    本月 "+unit(m[0]+m[1]);
        if(!full)return text;
        StringBuilder line=new StringBuilder("今日    "+unit(day[0]+day[1])+"     本月    "+unit(m[0]+m[1])+"\n累计接收 "+unit(all[0])+"     发送 "+unit(all[1])+"\n\n日期                接收           发送\n");
        for(java.util.Map.Entry<String,long[]> e:rows.entrySet()){
            String d=e.getKey();line.append(d.substring(0,4)+"-"+d.substring(4,6)+"-"+d.substring(6)+"    "+unit(e.getValue()[0])+"    "+unit(e.getValue()[1])+"\n");
        }
        return line.toString()+"\n含预览和文件传输流量，自升级后开始记录。";
    }
    @Override String get(String name){return prefs.getString(name,"");}
    @Override void put(String name,String value){
        SharedPreferences.Editor editor=prefs.edit().putString(name,value);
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
