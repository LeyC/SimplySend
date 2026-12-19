package lan.nearbox;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.BooleanSupplier;
import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.*;
import net.lingala.zip4j.model.enums.*;
import net.lingala.zip4j.io.outputstream.ZipOutputStream;
import org.apache.commons.compress.archivers.sevenz.*;
import lan.nearbox.ShareServer.Entry;
import static lan.nearbox.ShareServer.quote;

final class Archives {
    Entry savedEntry;
    static class Problem extends IOException{Problem(String msg){super(msg);}}
    private final ShareServer.Storage fs;
    private final BooleanSupplier stopped;
    private final File scratch;
    private volatile boolean cancel;
    private volatile String stage="准备";
    private volatile int count;
    private volatile long bytes;
    private long limit;
    private final byte[] buf=new byte[131072];
    private final Map<String,Entry> folders=new HashMap<>();
    private final Set<String> names=new HashSet<>();
    private final StringJoiner preview=new StringJoiner(",","[","]");
    Archives(ShareServer.Storage fs,File scratch,BooleanSupplier stopped){this.fs=fs;this.scratch=scratch;this.stopped=stopped;}
    String status(boolean stop){
        if(stop)cancel=true;
        return "{\"step\":"+quote(stage)+",\"count\":"+count+",\"bytes\":"+bytes+"}";
    }
    private void check()throws Problem{
        if(cancel||stopped.getAsBoolean()||Thread.currentThread().isInterrupted())throw new Problem("任务已停止");
    }
    private void next()throws Problem{
        check();if(++count>50000)throw new Problem("压缩包项目超过 5 万个");
    }
    private void pipe(InputStream in,OutputStream out,long expected)throws IOException{
        long n=0;
        for(int r;(r=in.read(buf))!=-1;){
            check();if(r>limit-bytes)throw new Problem("剩余空间或解压容量不足");
            out.write(buf,0,r);bytes+=r;n+=r;
        }
        if(expected>=0&&n!=expected)throw new Problem("数据长度不符，已中止");
    }
    private void pack(Entry e,String parent,ZipOutputStream zip,boolean encrypted,int depth)throws IOException{
        next();
        if(depth>80||!ShareServer.valid(e.name))throw new Problem("文件名或目录层级不支持");
        String path=parent+e.name+(e.dir?"/":"");
        if(!names.add(path))throw new Problem("所选项目存在同名路径");
        ZipParameters p=new ZipParameters();p.setFileNameInZip(path);
        if(e.time>0)p.setLastModifiedFileTime(e.time);
        if(encrypted&&!e.dir){
            p.setEncryptFiles(true);p.setEncryptionMethod(EncryptionMethod.AES);
            p.setAesKeyStrength(AesKeyStrength.KEY_STRENGTH_256);
        }
        zip.putNextEntry(p);
        if(!e.dir)try(InputStream in=fs.read(e)){pipe(in,zip,e.size);}
        zip.closeEntry();
        if(e.dir)for(Entry c:fs.list(e))if(!ShareServer.internal(c.name))pack(c,path,zip,encrypted,depth+1);
    }
    private Entry output(String original,boolean folder,long size,boolean selected)throws IOException{
        next();
        if(original==null||original.isEmpty()||original.length()>3000)throw new Problem("压缩包中有无效路径");
        String n=original.replace('\\','/');
        if(folder&&n.endsWith("/"))n=n.substring(0,n.length()-1);
        String[] parts=n.split("/",-1);
        if(parts.length>80)throw new Problem("目录嵌套过深");
        for(String part:parts)if(!ShareServer.valid(part))throw new Problem("包含不安全或不支持的文件名");
        if(!names.add(n))throw new Problem("压缩包包含同名文件");
        if(count<=2000)preview.add("["+quote(n)+","+size+","+folder+","+(count-1)+"]");
        if(!selected)return null;
        if(size>limit-bytes)throw new Problem("可用空间不足或内容过大");
        String prefix="";Entry dest=folders.get("");
        for(int i=0;i<parts.length;i++){
            prefix+=parts[i]+"/";
            Entry child=folders.get(prefix);
            boolean d=folder||i<parts.length-1;
            if(child==null){
                child=fs.create(dest,parts[i],d);
                if(!child.name.equals(parts[i]))throw new Problem("解压路径重名，已停止");
                if(d)folders.put(prefix,child);
            }else if(!d)throw new Problem("文件与目录同名");
            dest=child;
        }
        return folder?null:dest;
    }
    private void unpack(File local,boolean seven,char[] pass,boolean extract,Set<Integer> pick)throws IOException{
        stage=extract?"解压中":"读取清单";bytes=0;
        if(seven){
            SevenZFileOptions options=SevenZFileOptions.builder().withMaxMemoryLimitInKb(98304).build();
            try(SevenZFile z=new SevenZFile(local,pass.length==0?null:pass,options)){
                for(SevenZArchiveEntry f:z.getEntries()){
                    boolean selected=extract&&(pick.isEmpty()||pick.contains(count));
                    Entry dest=output(f.getName(),f.isDirectory(),f.getSize(),selected);
                    if(dest!=null)try(InputStream in=z.getInputStream(f); OutputStream out=fs.write(dest)){pipe(in,out,f.getSize());}
                }
            }
        }else{
            try(ZipFile z=new ZipFile(local,pass)){
                for(FileHeader f:z.getFileHeaders()){
                    Entry dest=output(f.getFileName(),f.isDirectory(),f.getUncompressedSize(),extract&&(pick.isEmpty()||pick.contains(count)));
                    if(dest!=null)try(InputStream in=z.getInputStream(f);OutputStream out=fs.write(dest)){
                        pipe(in,out,f.getUncompressedSize());
                    }
                }
            }
        }
    }
    private void cleanup(Entry temp){
        try{
            if(temp.dir)for(Entry e:fs.list(temp))cleanup(e);
            fs.discard(temp);
        }catch(Exception ignored){}
    }
    String run(Entry dir,List<Entry> items,String op,String name,char[] pass,Set<Integer> pick)throws IOException{
        boolean create="create".equals(op),extract="extract".equals(op),peek="list".equals(op);
        if(items.isEmpty()||!create&&!extract&&!peek||!dir.dir)throw new Problem("请选择压缩项目");
        if(!peek){
            if(!ShareServer.valid(name)||!fs.writable(dir))throw new Problem("需要有效名称和可写目录");
            for(Entry e:fs.list(dir))if(e.name.equalsIgnoreCase(name))throw new Problem("目标名称已存在，请换个名称");
        }
        Entry temp=null;
        File local=null;
        long free=fs.space(dir)[1];
        limit=free>0?Math.max(0,free-1048576):Long.MAX_VALUE;
        try{
            if(!peek)temp=fs.create(dir,"NBPart-"+UUID.randomUUID().toString()+".part",extract);
            if(create){
                stage="压缩中";
                if(!name.toLowerCase(Locale.ROOT).endsWith(".zip"))throw new Problem("请输入 ZIP 文件名");
                try(ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(fs.write(temp),131072),pass)){
                    for(Entry e:items)pack(e,"",z,pass.length!=0,0);
                }
            }else{
                Entry e=items.get(0);
                if(e.dir||!e.name.toLowerCase(Locale.ROOT).matches(".*\\.(zip|7z)"))throw new Problem("请选择 ZIP 或 7Z 文件");
                stage="读取压缩包";
                File source;
                if(fs instanceof DiskFiles){source=((DiskFiles)fs).archiveFile(e);}
                else{
                    local=File.createTempFile("nb-",".arc",scratch);
                    if(local.getUsableSpace()>0&&e.size>local.getUsableSpace()-1048576)throw new Problem("缓存空间不足");
                    limit=Long.MAX_VALUE;
                    try(InputStream in=fs.read(e);OutputStream out=new FileOutputStream(local)){pipe(in,out,e.size);}
                    source=local;
                }
                limit=Math.min(64L<<30,free>0?Math.max(0,free-1048576):Long.MAX_VALUE);
                if(extract)folders.put("",temp);
                unpack(source,e.name.toLowerCase(Locale.ROOT).endsWith(".7z"),pass,extract,pick);
                if(peek)return "{\"items\":"+preview.toString()+",\"count\":"+count+"}";
            }
            check();
            Entry saved=fs.relocate(temp,dir,dir,name);temp=null;fs.complete(saved);savedEntry=saved;
            return "{\"name\":"+quote(saved.name)+",\"count\":"+count+"}";
        }catch(Problem ex){throw ex;}
        catch(Exception|LinkageError ex){throw new Problem("未完成。请检查密码、格式、可用空间及文件是否损坏");}
        finally{Arrays.fill(pass,'\0');if(local!=null)local.delete();if(temp!=null)cleanup(temp);}
    }
}
