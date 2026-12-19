package lan.nearbox;

import android.content.Context;
import android.content.pm.PackageManager;
import android.media.MediaScannerConnection;
import android.os.Build;
import android.os.Environment;
import android.os.storage.*;
import java.io.*;
import java.util.*;

final class AllStorage {
    static boolean granted(Context ctx){
        try{
            if(Build.VERSION.SDK_INT>=30)return Environment.isExternalStorageManager();
            return ctx.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)==PackageManager.PERMISSION_GRANTED &&
                (Build.VERSION.SDK_INT<29 || Environment.isExternalStorageLegacy());
        }catch(RuntimeException unavailable){return false;}
    }
    static DiskFiles open(Context ctx)throws IOException {
        if(!granted(ctx))throw new IOException();
        Map<File,String> roots=new LinkedHashMap<>();
        if(Build.VERSION.SDK_INT>=30){
            for(StorageVolume v:ctx.getSystemService(StorageManager.class).getStorageVolumes()){
                if(v.getDirectory()!=null)roots.put(v.getDirectory(),v.isPrimary()?"内部存储":v.getDescription(ctx));
            }
        }else{
            File primary=Environment.getExternalStorageDirectory();
            roots.put(primary,"内部存储");
            for(File f:ctx.getExternalFilesDirs(null)){
                String suffix="/Android/data/"+ctx.getPackageName()+"/files";
                if(f==null || !f.getPath().endsWith(suffix))continue;
                File root=new File(f.getPath().substring(0,f.getPath().length()-suffix.length()));
                if(!root.equals(primary))roots.put(root,"外部存储 · "+root.getName());
            }
        }
        return new DiskFiles(roots,path->MediaScannerConnection.scanFile(ctx,new String[]{path},null,null));
    }
}
