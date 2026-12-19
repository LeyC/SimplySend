package lan.nearbox;
import android.content.*;
import android.net.Uri;
import java.io.*;
import org.json.JSONObject;
import java.util.*;

final class SettingsFile {
    private static final String[] fields={"label","device","port","theme","idle","readonly","notify","stopOnExit","tls","retention"};
    static void save(Context c,Uri file,SharedPreferences p)throws Exception{
        JSONObject json=new JSONObject();json.put("nearbox",3);
        for(String field:fields)if(p.contains(field))json.put(field,p.getAll().get(field));
        try(OutputStream out=c.getContentResolver().openOutputStream(file,"wt")){out.write(json.toString(2).getBytes("UTF-8"));}
    }
    static void load(Context c,Uri file,SharedPreferences p)throws Exception{
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        try(InputStream in=c.getContentResolver().openInputStream(file)){
            byte[] b=new byte[1024];int n;
            while((n=in.read(b))!=-1){if(buf.size()>16384)throw new IOException();buf.write(b,0,n);}
        }
        JSONObject json=new JSONObject(buf.toString("UTF-8"));
        if(json.getInt("nearbox")!=3)throw new IOException();
        SharedPreferences.Editor ed=p.edit();
        for(String k:fields)if(json.has(k)){
            String v=json.getString(k);
            if(k.equals("label")||k.equals("device")){
                if(k.equals("label")?!v.matches("[a-z][a-z0-9]{0,23}"):v.trim().isEmpty()||v.length()>40)throw new IOException();
                ed.putString(k,v);
            }else if(k.equals("port")||k.equals("theme")||k.equals("idle")||k.equals("retention")){
                int n=json.getInt(k);
                if(k.equals("port")?(n<1024||n>65535):k.equals("theme")?(n<0||n>2):k.equals("idle")?!Arrays.asList(0,15,30,60).contains(n):!Arrays.asList(0,7,30,90).contains(n))throw new IOException();
                // Never enable permanent automatic deletion by importing a file.
                if(!k.equals("retention")||n==0)ed.putInt(k,n);
            }else ed.putBoolean(k,json.getBoolean(k));
        }
        ed.apply();
    }
}
