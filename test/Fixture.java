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
    public static void main(String[] args)throws Exception{
        Map<String,byte[]> assets=new HashMap<>();
        for(String f:new String[]{"index.html","app.js","style.css"})
            assets.put(f.equals("index.html")?"/":"/"+f,Files.readAllBytes(Paths.get(args[0],f)));
        Fixture store=new Fixture();
        try(ShareServer s=new ShareServer(InetAddress.getByName("127.0.0.1"),8,store,assets)){
            s.start();System.out.println("http://"+s.host+" "+s.code+" "+store.root.toAbsolutePath().normalize());
            System.in.read();
        }
    }
}
