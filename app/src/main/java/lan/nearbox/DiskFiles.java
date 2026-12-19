package lan.nearbox;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.function.Consumer;
import lan.nearbox.ShareServer.Entry;

/** File identities are issued from directory listings, never browser-supplied paths. */
final class DiskFiles implements ShareServer.Storage {
    private final Map<Path,String> volumes=new LinkedHashMap<>();
    private final Entry chooser=new Entry("volumes","手机存储",true,0,0);
    private final Consumer<String> scan;
    DiskFiles(Map<File,String> roots, Consumer<String> scan) throws IOException {
        this.scan=scan;
        for(Map.Entry<File,String> volume:roots.entrySet()){
            File file=volume.getKey();
            if(file!=null && file.isDirectory() && file.canRead()){
                try {volumes.put(file.getCanonicalFile().toPath(),volume.getValue());}
                catch(IOException ignored){}
            }
        }
        if(volumes.isEmpty())throw new IOException("No readable volumes");
    }
    private boolean allowed(Path p){
        for(Path base:volumes.keySet()){
            if(!p.startsWith(base))continue;
            Path rel=base.relativize(p);
            if(rel.getNameCount()>=2 && rel.getName(0).toString().equalsIgnoreCase("Android")){
                String sub=rel.getName(1).toString();
                if(sub.equalsIgnoreCase("data") || sub.equalsIgnoreCase("obb"))return false;
            }
            return true;
        }
        return false;
    }
    private Path checked(Entry e) throws IOException {
        Path p=Paths.get(e.id);
        if(!allowed(p) || !p.equals(p.toFile().getCanonicalFile().toPath()) || Files.isSymbolicLink(p))
            throw new IOException("Out of scope");
        return p;
    }
    private Entry item(Path p)throws IOException{
        if(!allowed(p))throw new IOException();
        BasicFileAttributes attrs=Files.readAttributes(p,BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);
        if(!attrs.isDirectory() && !attrs.isRegularFile())throw new IOException();
        return new Entry(p.toString(),volumes.getOrDefault(p,p.getFileName().toString()),
            attrs.isDirectory(),attrs.size(),attrs.lastModifiedTime().toMillis());
    }
    public Entry root() throws IOException{
        return volumes.size()==1?item(volumes.keySet().iterator().next()):chooser;
    }
    public boolean writable(Entry dir){
        if(dir==chooser)return false;
        try {return checked(dir).toFile().canWrite();}catch(Exception e){return false;}
    }
    public Entry stat(Entry e)throws IOException{return item(checked(e));}
    public List<Entry> list(Entry parent)throws IOException {
        List<Entry> list=new ArrayList<>();
        if(parent==chooser){
            for(Path root:volumes.keySet())try{list.add(item(root));}catch(IOException ignored){}
        }else{
            try(DirectoryStream<Path> children=Files.newDirectoryStream(checked(parent))){
                for(Path child:children){
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                    try{if(Files.isReadable(child))list.add(item(child));}catch(IOException|SecurityException ignored){}
                }
            }
        }
        return list;
    }
    public Entry create(Entry parent,String name,boolean directory)throws IOException{
        Path folder=checked(parent);
        int dot=directory?-1:name.lastIndexOf('.');
        String stem=dot>0?name.substring(0,dot):name,ext=dot>0?name.substring(dot):"";
        for(int i=0;i<10000;i++){
            String next=i==0?name:stem+" ("+i+")"+ext;
            Path dest=folder.resolve(next).normalize();
            if(!folder.equals(dest.getParent()) || !allowed(dest))throw new IOException();
            try{
                if(directory)Files.createDirectory(dest);else Files.createFile(dest);
                return item(dest);
            }catch(FileAlreadyExistsException duplicate){/* atomically try another name */}
        }
        throw new IOException("Name unavailable");
    }
    File archiveFile(Entry e)throws IOException{return checked(e).toFile();}
    public InputStream read(Entry e)throws IOException{
        return Files.newInputStream(checked(e),StandardOpenOption.READ,LinkOption.NOFOLLOW_LINKS);
    }
    public OutputStream write(Entry e)throws IOException{
        return Files.newOutputStream(checked(e),StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);
    }
    public void discard(Entry e)throws IOException{Files.deleteIfExists(checked(e));}
    @Override public void purge(Entry e)throws IOException{
        Path root=checked(e);
        if(volumes.containsKey(root)||!root.getFileName().toString().matches("NBTrash-[A-Za-z0-9_-]{32}"))throw new IOException();
        // No FOLLOW_LINKS. Only the recorded recycled subtree can be removed.
        Files.walkFileTree(root,new SimpleFileVisitor<Path>(){
            private void check(Path p)throws IOException{
                if(Thread.currentThread().isInterrupted()||!p.startsWith(root)||!allowed(p)||Files.isSymbolicLink(p)
                    ||!p.equals(p.toFile().getCanonicalFile().toPath()))throw new IOException();
            }
            @Override public FileVisitResult preVisitDirectory(Path d,BasicFileAttributes a)throws IOException{
                check(d);return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult visitFile(Path f,BasicFileAttributes a)throws IOException{
                check(f);Files.delete(f);return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult postVisitDirectory(Path d,IOException error)throws IOException{
                if(error!=null)throw error;
                check(d);Files.delete(d);return FileVisitResult.CONTINUE;
            }
        });
    }
    public long[] space(Entry e)throws IOException{
        if(e==chooser)return new long[]{0,0};
        File d=checked(e).toFile();return new long[]{d.getTotalSpace(),d.getUsableSpace()};
    }
    public OutputStream append(Entry e)throws IOException{
        return Files.newOutputStream(checked(e),StandardOpenOption.APPEND,LinkOption.NOFOLLOW_LINKS);
    }
    public synchronized Entry relocate(Entry e,Entry parent,Entry into,String name)throws IOException{
        Path src=checked(e),dst=checked(into).resolve(name).normalize();
        if(volumes.containsKey(src.getParent())&&"Android".equalsIgnoreCase(e.name))throw new IOException();
        if(volumes.containsKey(src)||!src.getParent().equals(checked(parent))||
           !dst.getParent().equals(checked(into))||!allowed(dst)||dst.startsWith(src)||
           Files.exists(dst,LinkOption.NOFOLLOW_LINKS))throw new IOException();
        for(Path root:volumes.keySet())if(src.startsWith(root)!=dst.startsWith(root))throw new IOException();
        Files.move(src,dst);
        Entry result=item(dst);
        if(!e.dir){complete(e);complete(result);}
        return result;
    }
    public void complete(Entry e){try{scan.accept(e.id);}catch(RuntimeException ignored){}}
}
