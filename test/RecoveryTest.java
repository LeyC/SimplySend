package lan.nearbox;

import java.io.*;
import java.net.InetAddress;
import java.nio.file.*;
import java.util.*;
import java.lang.reflect.*;
import lan.nearbox.ShareServer.Entry;

/** Local-only failure injection, using fresh fixture directories for every run. */
public final class RecoveryTest {
    private static void check(boolean value){
        if(!value)throw new AssertionError();
    }
    private static String pack(String s){
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    public static void main(String[] args)throws Exception{
        InetAddress loopback=InetAddress.getByName("127.0.0.1");
        Fixture fs=new Fixture();
        ShareServer.State state=new ShareServer.State();
        try(ShareServer server=new ShareServer(loopback,8,fs,new HashMap<>(),0,null,state)){
            String key="bin:"+server.scope,id="a".repeat(32),other="b".repeat(32);
            Path hidden=Files.writeString(fs.root.resolve("NBTrash-"+id),"hello");
            Path marker=fs.root.resolve("NBTrash-meta-"+id+".txt");
            String legacy=id+" "+pack(fs.root().id)+" "+pack(hidden.toString())+" "+pack("升级前的笔记.txt")+" false 5 1\n";
            state.put(key,"bad record\n"+legacy);
            server.readOnly=true;server.upgradeTrash();check(!Files.exists(marker));
            server.readOnly=false;server.upgradeTrash();server.upgradeTrash();
            check(Files.exists(marker));
            TrashIndex.Scan scan=new TrashIndex.Scan();scan.walk(fs,fs.root(),0,()->false);
            TrashIndex original=scan.items.get(id);
            check(original.name.equals("升级前的笔记.txt")&&original.flag.equals("R"));
            Path old=Files.writeString(fs.root.resolve("NBTrash-"+other),"abc");
            TrashIndex unknown=new TrashIndex(other,"Recovered-"+other,fs.root().id,old.toString(),false,3,1,"U");
            state.put(key,original.row()+"\n"+unknown.row()+"\n");
            server.expireTrash(1);
            check(Files.exists(hidden)&&Files.exists(marker)&&Files.exists(old));
            state.put(key,legacy);
            server.expireTrash(1);
            check(!Files.exists(hidden)&&!Files.exists(marker)&&Files.exists(old));
            String parentId="c".repeat(32);
            Path parent=Files.createDirectory(fs.root.resolve("NBTrash-"+parentId));
            Path child=Files.writeString(parent.resolve("NBTrash-"+id),"child");
            state.put(key,new TrashIndex(parentId,"父文件夹",fs.root().id,parent.toString(),true,0,1,"").row()+"\n");
            server.expireTrash(1);check(Files.exists(child));
        }
        System.out.println("3.1 legacy migration, read-only, retained recovered items, expiry and nested trash protection OK");
        for(int test=0;test<2;test++){
            boolean failWrite=test==0;
            Fixture testFs=new Fixture(){
                @Override public OutputStream write(Entry e)throws IOException{
                    if(failWrite)throw new IOException("Simulated disk full");
                    return super.write(e);
                }
            };
            ShareServer.State broken=new ShareServer.State(){
                @Override boolean commitBin(String key,String value){return false;}
            };
            try(ShareServer s=new ShareServer(loopback,8,testFs,new HashMap<>(),0,null,broken)){
                Path file=Files.writeString(testFs.root.resolve("original.txt"),"unique");
                Entry e=testFs.entry(file);
                Field parents=ShareServer.class.getDeclaredField("parents");parents.setAccessible(true);
                @SuppressWarnings("unchecked") Map<String,Entry> map=(Map<String,Entry>)parents.get(s);
                map.put(e.id,testFs.root());
                Method trash=ShareServer.class.getDeclaredMethod("trash",Entry.class);trash.setAccessible(true);
                try{trash.invoke(s,e);throw new AssertionError("Expected a failed transaction");}
                catch(InvocationTargetException expected){check(expected.getCause() instanceof IOException);}
                check(Files.readString(file).equals("unique")&&testFs.list(testFs.root()).size()==1);
            }
        }
        System.out.println("Sidecar write failure and index commit rollback OK");
    }
}
