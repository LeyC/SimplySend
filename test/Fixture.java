package lan.nearbox;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import lan.nearbox.ShareServer.Entry;

public class Fixture implements ShareServer.Storage {
    final Path root=Files.createTempDirectory(Paths.get("."),"testfiles");
    Fixture() throws Exception {}
    Entry entry(Path p)throws IOException {
        return new Entry(p.toString(),p.equals(root)?"我的共享":p.getFileName().toString(),Files.isDirectory(p),
          Files.size(p),Files.getLastModifiedTime(p).toMillis());
    }
    public Entry root()throws IOException{return entry(root);}
    public Entry stat(Entry e)throws IOException{return entry(Paths.get(e.id));}
    public List<Entry> list(Entry p)throws IOException {
        List<Entry> result=new ArrayList<>();
        try(DirectoryStream<Path> children=Files.newDirectoryStream(Paths.get(p.id))){
            for(Path child:children)result.add(entry(child));
        }
        return result;
    }
    public synchronized Entry create(Entry p,String name,boolean dir)throws IOException{
        Path parent=Paths.get(p.id),file=parent.resolve(name);
        for(int i=1;Files.exists(file);i++)file=parent.resolve("("+i+") "+name);
        return entry(dir?Files.createDirectory(file):Files.createFile(file));
    }
    public InputStream read(Entry e)throws IOException{return Files.newInputStream(Paths.get(e.id));}
    public OutputStream write(Entry e)throws IOException{return Files.newOutputStream(Paths.get(e.id));}
    public void discard(Entry e)throws IOException{Files.delete(Paths.get(e.id));}
    public Entry relocate(Entry e,Entry p,Entry into,String name)throws IOException{
        return entry(Files.move(Paths.get(e.id),Paths.get(into.id).resolve(name)));
    }
    public OutputStream append(Entry e)throws IOException{return Files.newOutputStream(Paths.get(e.id),StandardOpenOption.APPEND);}
    public static void main(String[] args)throws Exception{
        Map<String,byte[]> assets=new HashMap<>();
        for(String f:new String[]{"index.html","app.js","style.css","tools.js","tools.css","plus.js","plus.css","hash.js","manifest.webmanifest","manifest-en.webmanifest","celadon.png","language.js","language.css","hub.js","hub.css","queue.js"})
            assets.put(f.equals("index.html")?"/":"/"+f,Files.readAllBytes(Paths.get(args[0],f)));
        Fixture store=new Fixture();
        ShareServer.Storage backend=store;
        if(args.length>1){
            Map<File,String> volumes=new LinkedHashMap<>();
            volumes.put(store.root.toFile(),"内部存储");
            DiskFiles virtual=new DiskFiles(volumes,p->{});
            Files.createDirectories(store.root.resolve("Android/data"));
            Files.createDirectories(store.root.resolve("Android/media"));
            Files.createDirectories(store.root.resolve("Android/obb"));
            Entry android=virtual.list(virtual.root()).get(0);
            if(virtual.list(android).size()!=1 || !virtual.list(android).get(0).name.equals("media"))throw new AssertionError();
            volumes.put(Files.createTempDirectory(Paths.get("."),"card").toFile(),"SD 卡");
            DiskFiles multi=new DiskFiles(volumes,p->{});
            if(multi.writable(multi.root()) || multi.list(multi.root()).size()!=2)throw new AssertionError();
            backend=virtual;
        }
        InetAddress ip=InetAddress.getByName("127.0.0.1");
        LocalTls tls=args.length>2?new LocalTls(Files.createTempDirectory(Paths.get("."),"cert").toFile(),"jc",ip):null;
        try(ShareServer s=new ShareServer(ip,8,backend,assets,8787,tls==null?null:tls.context,new ShareServer.State())){
            s.deviceName="Android";s.readOnly=Boolean.getBoolean("nearbox.readonly");
            s.alias="jc.local:"+s.port();
            s.start();s.checkHome(tls);System.out.println(s.scheme+s.host+" "+s.code+" "+store.root.toAbsolutePath().normalize());
            System.in.read();
        }
    }
}
