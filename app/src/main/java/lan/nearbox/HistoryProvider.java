package lan.nearbox;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import org.json.*;
import lan.nearbox.ShareServer.Entry;
import lan.nearbox.ShareServer.Storage;

/** Only an explicitly granted, single history item is readable. The URI contains no storage path. */
public final class HistoryProvider extends ContentProvider {
    static final String INDEX="historyFiles";
    private static final String AUTHORITY="lan.nearbox.history";
    private static final String[] COLUMNS={OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};

    static JSONArray parse(String json){
        if(json==null||json.isEmpty())return new JSONArray();
        try{return new JSONArray(json);}catch(JSONException invalid){return new JSONArray();}
    }
    private static String fileKey(Storage fs,Entry file)throws IOException{
        if(!(fs instanceof DiskFiles))return "";
        Path path=((DiskFiles)fs).archiveFile(file).toPath();
        Object key=Files.readAttributes(path,BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS).fileKey();
        return key==null?"":key.toString();
    }
    // Align with the plain text log. Neither storage IDs nor grants are sent to the web client.
    static String prepend(String old,String text,String scope,Storage fs,Entry file){
        String[] rows=text.split("\n");
        JSONArray previous=parse(old),next=new JSONArray();
        JSONObject first=null;
        if(file!=null&&!file.dir&&(fs instanceof DiskFiles||fs instanceof PhoneFiles)){
            try{
                Entry actual=fs.stat(file);
                if(!actual.dir&&file.id.equals(actual.id)&&actual.name.equals(file.name)){
                    first=new JSONObject().put("row",rows[0]).put("token",UUID.randomUUID().toString())
                        .put("tree",fs instanceof PhoneFiles?((PhoneFiles)fs).sourceTree():"")
                        .put("id",actual.id).put("name",actual.name).put("size",actual.size)
                        .put("time",actual.time).put("key",fileKey(fs,actual));
                }
            }catch(Exception unavailable){/* A metadata failure must not fail a completed transfer. */}
        }
        // Operations without an openable file (e.g. folders, trash or a ZIP download)
        // also have a scope, but never receive a content URI.
        try{
            if(first==null)first=new JSONObject().put("row",rows[0]);
            first.put("scope",scope);
        }catch(JSONException invalid){first=null;}
        next.put(first==null?JSONObject.NULL:first);
        for(int i=1;i<rows.length&&i<100;i++){
            JSONObject prior=previous.optJSONObject(i-1);
            next.put(prior!=null&&rows[i].equals(prior.optString("row"))?prior:JSONObject.NULL);
        }
        return next.toString();
    }
    static Uri link(JSONObject item,String row){
        if(item==null||!row.equals(item.optString("row"))||item.optString("token").isEmpty())return null;
        return new Uri.Builder().scheme("content").authority(AUTHORITY)
            .appendPath(item.optString("token")).appendPath(item.optString("name")).build();
    }
    private static JSONObject lookup(Context ctx,Uri uri)throws FileNotFoundException{
        JSONArray data=parse(ctx.getSharedPreferences("v2",0).getString(INDEX,""));
        for(int i=0;i<data.length();i++){
            JSONObject item=data.optJSONObject(i);
            if(item!=null&&uri.equals(link(item,item.optString("row"))))return item;
        }
        throw new FileNotFoundException();
    }
    static final String APK="application/vnd.android.package-archive";
    static String typeForOpen(Context ctx,Uri uri)throws Exception{
        if(AUTHORITY.equals(uri.getAuthority()))return validate(ctx,uri);
        // Older records use the local file explicitly selected in the system picker.
        ContentResolver resolver=ctx.getContentResolver();
        String type=resolver.getType(uri);
        if(APK.equalsIgnoreCase(type))return APK;
        if(type==null||"application/octet-stream".equalsIgnoreCase(type)||"application/zip".equalsIgnoreCase(type)){
            try(Cursor c=resolver.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                if(c!=null&&c.moveToFirst()&&isApk(c.getString(0)))return APK;
            }catch(RuntimeException noName){/* Keep the provider's original type. */}
        }
        return type;
    }
    private static boolean isApk(String name){
        return name!=null&&name.toLowerCase(Locale.ROOT).endsWith(".apk");
    }
    static String mime(String name){
        if(isApk(name))return APK;
        int dot=name.lastIndexOf('.');
        String type=dot<0?null:MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substring(dot+1).toLowerCase(Locale.ROOT));
        if(type!=null)return type;
        if(name.toLowerCase(Locale.ROOT).matches(".*\\.(txt|md|log|csv)"))return "text/plain";
        return ShareServer.mime(name);
    }
    private static final class Source {
        final Storage fs;
        final Entry file;
        Source(Context ctx,Uri uri)throws Exception{
            JSONObject item=lookup(ctx,uri);
            SharedPreferences prefs=ctx.getSharedPreferences(LanService.PREFS,0);
            String tree=item.getString("tree");
            if(tree.isEmpty()!=prefs.getBoolean(LanService.ALL,false))throw new IOException();
            if(tree.isEmpty())fs=AllStorage.open(ctx);
            else{
                if(!tree.equals(prefs.getString(LanService.TREE,"")))throw new IOException();
                fs=new PhoneFiles(ctx,Uri.parse(tree));
            }
            String id=item.getString("id");
            file=fs.stat(new Entry(id,"",false,0,0));
            if(file.dir||!id.equals(file.id)||!file.name.equals(item.getString("name"))||
               file.size!=item.getLong("size")||file.time!=item.getLong("time")||
               !fileKey(fs,file).equals(item.getString("key")))throw new IOException();
        }
        ParcelFileDescriptor read(Context ctx)throws IOException{
            if(fs instanceof DiskFiles)return ParcelFileDescriptor.open(((DiskFiles)fs).archiveFile(file),ParcelFileDescriptor.MODE_READ_ONLY);
            ParcelFileDescriptor fd=ctx.getContentResolver().openFileDescriptor(((PhoneFiles)fs).uri(file.id),"r");
            if(fd==null)throw new FileNotFoundException();
            return fd;
        }
    }
    static String validate(Context ctx,Uri uri)throws Exception{
        Source src=new Source(ctx,uri);
        try(ParcelFileDescriptor ignored=src.read(ctx)){return mime(src.file.name);}
    }
    @Override public boolean onCreate(){return true;}
    @Override public String getType(Uri uri){
        try{return mime(lookup(getContext(),uri).optString("name"));}
        catch(FileNotFoundException e){return null;}
    }
    @Override public Cursor query(Uri uri,String[] columns,String selection,String[] args,String order){
        if(columns==null)columns=COLUMNS;
        MatrixCursor cursor=new MatrixCursor(columns);
        try{
            JSONObject item=lookup(getContext(),uri);
            MatrixCursor.RowBuilder row=cursor.newRow();
            for(String col:columns){
                if(OpenableColumns.DISPLAY_NAME.equals(col))row.add(item.optString("name"));
                else if(OpenableColumns.SIZE.equals(col)&&item.optLong("size",-1)>=0)row.add(item.optLong("size"));
                else row.add(null);
            }
        }catch(FileNotFoundException ignored){}
        return cursor;
    }
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!"r".equals(mode))throw new FileNotFoundException();
        long caller=Binder.clearCallingIdentity();
        try{return new Source(getContext(),uri).read(getContext());}
        catch(Exception inaccessible){throw new FileNotFoundException();}
        finally{Binder.restoreCallingIdentity(caller);}
    }
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
