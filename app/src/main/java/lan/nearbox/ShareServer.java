package lan.nearbox;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

final class ShareServer implements Closeable {
    static final class Entry {
        final String id, name;
        final boolean dir;
        final long size, time;
        Entry(String id, String name, boolean dir, long size, long time) {
            this.id=id; this.name=name; this.dir=dir; this.size=size; this.time=time;
        }
    }
    interface Storage {
        Entry root() throws IOException;
        default boolean writable(Entry dir){return true;}
        default void complete(Entry e){}
        Entry stat(Entry e) throws IOException;
        List<Entry> list(Entry parent) throws IOException;
        Entry create(Entry parent,String name,boolean dir) throws IOException;
        InputStream read(Entry file) throws IOException;
        OutputStream write(Entry file) throws IOException;
        void discard(Entry file) throws IOException;
    }
    private final Storage fs;
    private final Map<String,byte[]> assets;
    private final ServerSocket listener = new ServerSocket();
    private final Set<Socket> clients = new HashSet<>();
    private final ExecutorService workers = Executors.newFixedThreadPool(8);
    private final SecureRandom random = new SecureRandom();
    private final Map<String,Entry> seen = new ConcurrentHashMap<>();
    private final Map<String,String> keys = new HashMap<>();
    private final String secret = token();
    private final int prefix;
    private int failures;
    private long retryAt;
    final String host, code;
    volatile String alias="";
    int port(){return listener.getLocalPort();}
    final AtomicInteger received=new AtomicInteger(), transfers=new AtomicInteger();
    volatile long lastUse=System.nanoTime();
    volatile boolean stopped;
    ShareServer(InetAddress address,int prefix,Storage storage,Map<String,byte[]> web) throws IOException {
        this.prefix=prefix;
        fs=storage; assets=web;
        code=String.format(Locale.US,"%06d",random.nextInt(1000000));
        seen.put("root",fs.root());
        listener.setReuseAddress(true);
        try { listener.bind(new InetSocketAddress(address,8787)); }
        catch(BindException busy) { listener.bind(new InetSocketAddress(address,0)); }
        host=address.getHostAddress()+":"+listener.getLocalPort();
    }
    void start() {
        new Thread(()->{
            try {
                while(!stopped) {
                    Socket s=listener.accept();
                    synchronized(clients) {
                        if(stopped || clients.size()>=8 || !local(s.getInetAddress())) { s.close(); continue; }
                        clients.add(s);
                        workers.execute(()->{
                            try(Socket sock=s) {
                                sock.setSoTimeout(30000);
                                handle(new BufferedInputStream(sock.getInputStream(),65536),sock.getOutputStream());
                            } catch(Exception ignored) {}
                            finally { synchronized(clients){clients.remove(s);} }
                        });
                    }
                }
            } catch(IOException ignored) {} finally { close(); }
        },"NearBox LAN").start();
    }
    private boolean local(InetAddress peer) {
        byte[] a=listener.getInetAddress().getAddress(), b=peer.getAddress();
        if(a.length!=4 || b.length!=4 || prefix<1 || prefix>32) return false;
        for(int i=0;i<prefix;i++) if(((a[i/8]^b[i/8]) & (128>>(i%8)))!=0) return false;
        return true;
    }
    @Override public void close() {
        synchronized(clients){
            stopped=true;
            try { listener.close(); } catch(IOException ignored){}
            for(Socket s:clients) try{s.close();} catch(IOException ignored){}
            workers.shutdownNow();
        }
    }
    private String token(){
        byte[] data=new byte[24]; random.nextBytes(data);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(data);
    }
    private synchronized String remember(Entry e){
        String key=keys.get(e.id);
        if(key==null){key=token();keys.put(e.id,key);}
        seen.put(key,e); return key;
    }
    private synchronized int login(String pin){
        long now=System.nanoTime();
        if(failures>=5 && now<retryAt) return 429;
        if(!code.equals(pin)){
            if(++failures>=5){retryAt=now+30000000000L;return 429;}
            return 403;
        }
        failures=0; return 200;
    }
    private static String quote(String s){
        StringBuilder b=new StringBuilder("\"");
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if(c<32)b.append(String.format(Locale.US,"\\u%04x",(int)c));
            else { if(c=='"' || c=='\\')b.append('\\'); b.append(c); }
        }
        return b.append('"').toString();
    }
    private String listing(Entry dir) throws IOException {
        StringBuilder b=new StringBuilder("{\"name\":").append(quote(dir.name))
            .append(",\"writable\":").append(fs.writable(dir)).append(",\"items\":[");
        boolean first=true;
        for(Entry e:fs.list(dir)){
            if(!first)b.append(',');
            first=false;
            b.append("{\"id\":").append(quote(remember(e))).append(",\"name\":").append(quote(e.name))
                .append(",\"dir\":").append(e.dir).append(",\"size\":").append(e.size)
                .append(",\"time\":").append(e.time).append('}');
        }
        return b.append("]}").toString();
    }
    private static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    private static String line(InputStream in) throws IOException {
        StringBuilder b=new StringBuilder();
        while(b.length()<4096){
            int c=in.read();
            if(c=='\r' && in.read()=='\n') return b.toString();
            if(c<32 || c>126)throw new IOException();
            b.append((char)c);
        }
        throw new IOException();
    }
    private static void header(OutputStream out,int status,String type,long length,String extra) throws IOException {
        out.write(bytes("HTTP/1.1 "+status+(status==200?" OK":" Error")+"\r\nConnection: close\r\n"+
            "Cache-Control: no-store\r\nContent-Type: "+type+"\r\n"+
            (length<0?"":"Content-Length: "+length+"\r\n")+extra+
            "X-Content-Type-Options: nosniff\r\nReferrer-Policy: same-origin\r\n"+
            "Content-Security-Policy: default-src 'self'; img-src 'self' data:; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'self'\r\n\r\n"));
    }
    private static void json(OutputStream out,int status,String json) throws IOException{
        byte[] data=bytes(json);header(out,status,"application/json; charset=utf-8",data.length,"");out.write(data);
    }
    private static void error(OutputStream out,int status,String msg) throws IOException{
        json(out,status,"{\"error\":"+quote(msg)+"}");
    }
    private static void copy(InputStream in,OutputStream out,long count) throws IOException{
        byte[] buf=new byte[131072];
        while(count!=0){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            int n=in.read(buf,0,count<0?buf.length:(int)Math.min(count,buf.length));
            if(n<0){if(count>0)throw new EOFException();break;}
            out.write(buf,0,n); if(count>0)count-=n;
        }
        out.flush();
    }
    private static boolean valid(String name){
        return !name.isEmpty() && !name.equals(".") && !name.equals("..") && bytes(name).length<=240 &&
            !name.matches(".*[\\\\/:*?\"<>|\\p{Cntrl}].*") && name.indexOf('\n')<0 && name.indexOf('\r')<0 &&
            !name.endsWith(".") && name.trim().equals(name);
    }
    private void handle(InputStream in,OutputStream out) throws IOException {
        String[] req=line(in).split(" ");
        if(req.length!=3)return;
        String path=req[1];
        Map<String,String> h=new HashMap<>();
        for(int i=0;;i++){
            String row=line(in);if(row.isEmpty())break;
            int p=row.indexOf(':'); if(i>=64 || p<1)return;
            String k=row.substring(0,p).toLowerCase(Locale.US);
            if(h.put(k,row.substring(p+1).trim())!=null)return;
        }
        String authority=h.get("host"), localName=alias;
        if((!host.equals(authority) && (localName.isEmpty() || !localName.equalsIgnoreCase(authority))) ||
           (h.containsKey("origin") && !("http://"+authority).equalsIgnoreCase(h.get("origin"))) ||
           h.containsKey("transfer-encoding")){error(out,403,"仅允许通过手机显示的地址访问");return;}
        if("GET".equals(req[0]) && assets.containsKey(path)){
            byte[] data=assets.get(path);
            header(out,200,path.endsWith(".js")?"text/javascript; charset=utf-8":path.endsWith(".css")?"text/css; charset=utf-8":"text/html; charset=utf-8",data.length,"");
            out.write(data);return;
        }
        if(!"POST".equals(req[0])){error(out,404,"页面不存在");return;}
        long len;
        try {len=Long.parseLong(h.get("content-length"));}catch(Exception e){len=-1;}
        if(len<0){error(out,411,"缺少文件大小");return;}
        if(path.equals("/pair")){
            int status=login(h.get("x-code"));
            if(status!=200){error(out,status,status==429?"尝试过多，请等 30 秒再试":"配对码错误，请查看手机");return;}
            lastUse=System.nanoTime();
            json(out,200,"{\"key\":"+quote(secret)+"}");return;
        }
        String key=h.get("x-key"),id=h.get("x-id");
        boolean download=path.equals("/download");
        if(download && len>0 && len<=256){
            ByteArrayOutputStream body=new ByteArrayOutputStream();
            copy(in,body,len);
            String[] parts=body.toString("UTF-8").split("&");
            if(parts.length==2 && parts[0].startsWith("key=") && parts[1].startsWith("id=")){
                key=parts[0].substring(4); id=parts[1].substring(3);
            }
        }
        if(!secret.equals(key)){error(out,401,"请重新配对");return;}
        Entry entry=id==null?null:seen.get(id);
        if(entry==null){error(out,404,"请刷新目录后重试");return;}
        lastUse=System.nanoTime();
        transfers.incrementAndGet();
        boolean sending=false;
        try {
            if(download && !entry.dir){
                entry=fs.stat(entry);
                if(entry.dir)throw new IOException();
                try(InputStream file=fs.read(entry)){
                    String enc=URLEncoder.encode(entry.name,"UTF-8").replace("+","%20");
                    sending=true;
                    header(out,200,"application/octet-stream",entry.size,"Content-Disposition: attachment; filename=\"download\"; filename*=UTF-8''"+enc+"\r\n");
                    copy(file,out,entry.size);
                }
            } else if(path.equals("/list") && entry.dir){
                json(out,200,listing(entry));
            } else if((path.equals("/upload") || path.equals("/mkdir")) && entry.dir){
                if(!fs.writable(entry)){error(out,403,"请选择可写入的存储目录");return;}
                String name=URLDecoder.decode(h.getOrDefault("x-name",""),"UTF-8");
                if(!valid(name)){error(out,400,"名称过长或包含不支持的字符");return;}
                boolean dir=path.equals("/mkdir");
                if("100-continue".equalsIgnoreCase(h.get("expect")))out.write(bytes("HTTP/1.1 100 Continue\r\n\r\n"));
                Entry created=fs.create(entry,name,dir);
                if(!dir){
                    boolean ok=false;
                    try {
                        try(OutputStream dest=fs.write(created)){copy(in,dest,len);}
                        ok=true;
                    } finally {if(!ok)fs.discard(created);}
                    received.incrementAndGet();
                    fs.complete(created);
                }
                json(out,200,"{\"name\":"+quote(created.name)+"}");
            } else error(out,404,"请刷新目录");
        } catch(Exception e){
            if(!sending)error(out,500,"读写失败，请检查手机存储空间、文件和目录权限");
        } finally {lastUse=System.nanoTime();transfers.decrementAndGet();}
    }
}

