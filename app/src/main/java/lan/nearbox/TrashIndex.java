package lan.nearbox;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.regex.*;
import lan.nearbox.ShareServer.Entry;
import lan.nearbox.ShareServer.Storage;

/** The only location authority is a current Storage listing, never a path in a sidecar. */
final class TrashIndex {
    static final String PREFIX="NBTrash-";
    private static final String VERSION="SimplySend-Trash-1";
    private static final Pattern ITEM=Pattern.compile("NBTrash-([A-Za-z0-9_-]{32})(?:\\.[^/\\\\]+)?");
    static String marker(String id){return PREFIX+"meta-"+id+".txt";}
    static boolean isPayload(String name){return ITEM.matcher(name).matches();}
    private static byte[] utf(String s){return s.getBytes(StandardCharsets.UTF_8);}
    private static String pack(String name){return Base64.getUrlEncoder().withoutPadding().encodeToString(utf(name));}
    private static String unpack(String s){return new String(Base64.getUrlDecoder().decode(s),StandardCharsets.UTF_8);}
    private static String checksum(String s)throws IOException{
        try{return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(utf(s)));}
        catch(Exception e){throw new IOException(e);}
    }
    final String id,name,parent,path,flag;
    final long size,time;
    final boolean dir;
    TrashIndex(String id,String name,String parent,String path,boolean dir,long size,long time,String flag){
        this.id=id;this.name=name;this.parent=parent;this.path=path;this.dir=dir;
        this.size=size;this.time=time;this.flag=flag;
    }
    String row(){
        return id+" "+pack(parent)+" "+pack(path)+" "+pack(name)+" "+dir+" "+size+" "+time+(flag.isEmpty()?"":" "+flag);
    }
    static TrashIndex parse(String row){
        try{
            String[] f=row.split(" ");
            if((f.length!=7&&f.length!=8)||!f[0].matches("[a-zA-Z0-9_-]{32}")||
                !f[4].matches("true|false")||(f.length==8&&!f[7].matches("R|U")))return null;
            return new TrashIndex(f[0],unpack(f[3]),unpack(f[1]),unpack(f[2]),Boolean.parseBoolean(f[4]),
                Long.parseLong(f[5]),Long.parseLong(f[6]),f.length==8?f[7]:"");
        }catch(IllegalArgumentException bad){return null;}
    }
    boolean matches(Entry item){
        Matcher m=ITEM.matcher(item.name);
        return m.matches()&&m.group(1).equals(id)&&item.dir==dir&&item.id.equals(path);
    }
    private String body(){
        return VERSION+"\n"+id+"\n"+(dir?"D":"F")+"\n"+size+"\n"+time+"\n"+pack(name)+"\n";
    }
    static Entry find(Storage fs,Entry parent,String id)throws IOException{
        for(Entry e:fs.list(parent))if(e.name.equals(marker(id)))return e;
        return null;
    }
    // Read back from storage before moving the original. No names, paths or tokens from the network.
    Entry write(Storage fs,Entry folder)throws IOException{
        String data=body();
        byte[] bytes=utf(data+checksum(data)+"\n");
        Entry meta=fs.create(folder,marker(id),false);
        boolean ok=false;
        try{
            if(!meta.name.equals(marker(id))||meta.dir)throw new IOException();
            try(OutputStream out=fs.write(meta)){out.write(bytes);}
            if(!Arrays.equals(bytes,read(fs,meta)))throw new IOException();
            ok=true;return meta;
        }finally{if(!ok)discard(fs,meta);}
    }
    static void discard(Storage fs,Entry meta){
        try{if(meta!=null&&!meta.dir)fs.discard(meta);}catch(Exception ignored){}
    }
    private static byte[] read(Storage fs,Entry meta)throws IOException{
        if(meta==null||meta.dir||meta.size>2048)throw new IOException();
        try(InputStream in=fs.read(meta)){
            byte[] b=new byte[2049];int pos=0,n;
            while(pos<b.length&&(n=in.read(b,pos,b.length-pos))>0)pos+=n;
            if(pos>=b.length)throw new IOException();
            return Arrays.copyOf(b,pos);
        }
    }
    private static TrashIndex verified(Storage fs,Entry meta,Entry folder,Entry item,String id)throws IOException{
        String[] f=new String(read(fs,meta),StandardCharsets.UTF_8).split("\n",-1);
        if(f.length!=8||!f[0].equals(VERSION)||!f[1].equals(id)||!f[7].isEmpty())throw new IOException();
        TrashIndex t=new TrashIndex(id,unpack(f[5]),folder.id,item.id,item.dir,Long.parseLong(f[3]),Long.parseLong(f[4]),"R");
        if(!ShareServer.valid(t.name)||t.time<=0||!f[2].equals(item.dir?"D":"F")||
            (!item.dir&&item.size>=0&&t.size>=0&&item.size!=t.size)||!checksum(t.body()).equals(f[6]))throw new IOException();
        return t;
    }
    void clean(Storage fs,Entry folder,Entry item){
        try{
            Entry meta=find(fs,folder,id);
            if(meta!=null&&verified(fs,meta,folder,item,id).name.equals(name))discard(fs,meta);
        }catch(Exception ignored){} // Never delete an unrelated or unrecognized file.
    }
    static final class Scan {
        final Map<String,TrashIndex> items=new LinkedHashMap<>();
        private final Set<String> repeated=new HashSet<>();
        int missed;
        void walk(Storage fs,Entry folder,int depth,BooleanSupplier stopped)throws IOException{
            if(stopped.getAsBoolean())throw new InterruptedIOException();
            if(depth>128){missed++;return;}
            List<Entry> children;
            try{children=fs.list(folder);}catch(IOException|SecurityException e){missed++;return;}
            Map<String,Entry> metadata=new HashMap<>();
            for(Entry e:children)if(e.name.startsWith(PREFIX+"meta-"))metadata.put(e.name,e);
            for(Entry e:children){
                if(stopped.getAsBoolean())throw new InterruptedIOException();
                if(!ShareServer.internal(e.name)){
                    if(e.dir)walk(fs,e,depth+1,stopped);
                    continue;
                }
                Matcher m=ITEM.matcher(e.name);
                if(!m.matches())continue;
                String id=m.group(1);
                if(repeated.contains(id)||items.remove(id)!=null){repeated.add(id);missed++;continue;}
                TrashIndex t;
                try{t=verified(fs,metadata.get(marker(id)),folder,e,id);}
                catch(IOException|IllegalArgumentException|SecurityException bad){
                    // Lost or damaged metadata. Require a new name and exclude from purge and expiry.
                    t=new TrashIndex(id,"Recovered-"+id,folder.id,e.id,e.dir,e.size,e.time,"U");
                }
                items.put(id,t);
            }
        }
    }
}
