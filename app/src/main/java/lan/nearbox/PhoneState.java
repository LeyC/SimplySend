package lan.nearbox;

import android.content.*;
import android.graphics.*;
import java.io.*;

final class PhoneState extends ShareServer.State {
    private final SharedPreferences prefs;
    PhoneState(Context ctx){prefs=ctx.getSharedPreferences("v2",0);}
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
