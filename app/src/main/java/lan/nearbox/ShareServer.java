package lan.nearbox;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.zip.*;
import java.security.MessageDigest;
import javax.net.ssl.SSLContext;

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
        default long[] space(Entry e)throws IOException{return new long[]{0,0};}
        default OutputStream append(Entry e)throws IOException{throw new IOException();}
        default Entry relocate(Entry e,Entry parent,Entry dest,String name)throws IOException{throw new IOException();}
        Entry stat(Entry e) throws IOException;
        List<Entry> list(Entry parent) throws IOException;
        Entry create(Entry parent,String name,boolean dir) throws IOException;
        InputStream read(Entry file) throws IOException;
        OutputStream write(Entry file) throws IOException;
        void discard(Entry file) throws IOException;
        default void purge(Entry item)throws IOException{discard(item);}
    }
    private final Storage fs;
    private final Map<String,byte[]> assets;
    private final ServerSocket listener;
    private final Set<Socket> clients = new HashSet<>();
    private final ExecutorService workers = Executors.newFixedThreadPool(16);
    private final SecureRandom random = new SecureRandom();
    private final Map<String,Entry> seen = new ConcurrentHashMap<>();
    private final Map<String,String> keys = new HashMap<>();
    static class State {
        File scratch(){return null;}
        void connected(String ip){}
        void sample(long received,long sent){}
        String publicId(){return "local-fixture";}
        final Map<String,String> map=new ConcurrentHashMap<>();
        String get(String name){return map.getOrDefault(name,"");}
        void put(String name,String value){map.put(name,value);}
        static String prependLog(String previous,String row){
            String[] lines=previous.split("\n");
            StringBuilder b=new StringBuilder(row);
            for(int i=0;i<Math.min(99,lines.length);i++)if(!lines[i].isEmpty())b.append('\n').append(lines[i]);
            return b.toString();
        }
        // Use only the server's storage identity. Clients cannot select a different scope.
        synchronized void record(String scope,String row,Storage fs,Entry file){
            String key="history:"+scope;
            put(key,prependLog(get(key),row));
        }
        synchronized String webHistory(String scope,boolean clear){
            String key="history:"+scope;
            if(clear)put(key,"");
            return get(key);
        }
        boolean commitBin(String name,String value){put(name,value);return true;}
        byte[] thumbnail(Storage fs,Entry e)throws IOException{return null;}
    }
    final State state;
    final String scheme,scope;
    final Map<String,String> devices=new ConcurrentHashMap<>();
    private final Map<String,String> trusted=new ConcurrentHashMap<>();
    private final Map<String,Entry> parents=new ConcurrentHashMap<>();
    private final Map<String,String> media=new ConcurrentHashMap<>();
    private final Map<Socket,String> running=new ConcurrentHashMap<>();
    private final ThreadLocal<Socket> current=new ThreadLocal<>();
    final List<String> notes=new CopyOnWriteArrayList<>();
    private final Map<String,Part> parts=new ConcurrentHashMap<>();
    private static final String BIN=TrashIndex.PREFIX,PART="NBPart-";
    private final AtomicBoolean rebuilding=new AtomicBoolean();
    private static class Part{Entry dir,tmp;String name,mode,actual,owner,sha,base;long size,offset;boolean skipped;}
    private static final class Changed extends IOException{}
    private static final class RestoreCollision extends IOException{}
    private final Map<String,String> receipts=Collections.synchronizedMap(new LinkedHashMap<String,String>(){
        protected boolean removeEldestEntry(Map.Entry<String,String> e){return size()>1024;}
    });
    final AtomicLong incoming=new AtomicLong(),outgoing=new AtomicLong();
    volatile boolean readOnly;
    volatile String deviceName="简传",lastIssue="";
    volatile long pulse;
    final long[][] chart=new long[2][60];
    private final Map<String,Archives> archives=new ConcurrentHashMap<>();
    boolean listening(){return !stopped&&listener.isBound()&&!listener.isClosed();}
    private static final class Change{
        Entry original,after,parent,dest;
        String op,trash;
    }
    private final Map<String,Change> undo=new LinkedHashMap<String,Change>(){
        protected boolean removeEldestEntry(Map.Entry<String,Change> e){return size()>500;}
    };
    volatile String rates="接收 0 KB/s   ·   发送 0 KB/s";
    private long sampled=System.nanoTime();
    private final Map<String,FolderScan> scans=new ConcurrentHashMap<>();
    private static String speed(long bytes,double t){
        double kb=bytes/1024.0/t;
        return String.format(Locale.US,kb>=1024?"%.1f MB/s":"%.0f KB/s",kb>=1024?kb/1024:kb);
    }
    void sample(){
        long now=System.nanoTime();
        double dt=(now-sampled)/1e9;sampled=now;
        long rx=incoming.getAndSet(0),tx=outgoing.getAndSet(0);
        dt=Math.max(.001,dt);
        rates="接收 "+speed(rx,dt)+"   ·   发送 "+speed(tx,dt);
        for(long[] series:chart)System.arraycopy(series,1,series,0,59);
        chart[0][59]=(long)(rx/dt);chart[1][59]=(long)(tx/dt);
        if(rx+tx>0)state.sample(rx,tx);
    }
    private OutputStream counted(OutputStream out){
        return new FilterOutputStream(out){
            @Override public void write(byte[] b,int off,int len)throws IOException{this.out.write(b,off,len);outgoing.addAndGet(len);}
            @Override public void write(int b)throws IOException{this.out.write(b);outgoing.incrementAndGet();}
        };
    }
    private static final class BadHash extends IOException{}
    volatile String fingerprint="";
    String label="jc";
    private final int prefix;
    private int failures;
    private volatile long retryAt;
    final String host, code;
    volatile String alias="";
    int port(){return listener.getLocalPort();}
    final AtomicInteger received=new AtomicInteger(), transfers=new AtomicInteger();
    volatile long lastUse=System.nanoTime();
    volatile boolean stopped;
    ShareServer(InetAddress address,int prefix,Storage storage,Map<String,byte[]> web) throws IOException {
        this(address,prefix,storage,web,8787,null,new State());
    }
    ShareServer(InetAddress address,int prefix,Storage storage,Map<String,byte[]> web,int port,SSLContext tls,State settings)throws IOException{
        listener=tls==null?new ServerSocket():tls.getServerSocketFactory().createServerSocket();
        state=settings;scheme=tls==null?"http://":"https://";
        this.prefix=prefix;
        fs=storage; assets=prepareAssets(web);
        code=String.format(Locale.US,"%06d",random.nextInt(1000000));
        seen.put("root",fs.root());
        scope=storage.getClass().getSimpleName()+"-"+pack(seen.get("root").id);
        listener.setReuseAddress(true);
        try { listener.bind(new InetSocketAddress(address,port)); }
        catch(BindException busy) { listener.bind(new InetSocketAddress(address,0)); }
        host=address.getHostAddress()+":"+listener.getLocalPort();
    }
    // Only packaged JS, styles and images get immutable URLs. The HTML and all user data stay fresh.
    private final Map<String,String> staticPaths=new HashMap<>();
    private Map<String,byte[]> prepareAssets(Map<String,byte[]> source)throws IOException{
        Map<String,byte[]> result=new HashMap<>(source);
        if(!source.containsKey("/"))return result;
        String page=new String(source.get("/"),StandardCharsets.UTF_8);
        for(Map.Entry<String,byte[]> file:source.entrySet()){
            String path=file.getKey();
            if(!path.matches("/[A-Za-z0-9_-]+\\.(js|css|png)"))continue;
            String url;
            try{url=path+"?v="+hash(file.getValue()).substring(0,22).replace('+','-').replace('/','_');}
            catch(Exception unavailable){throw new IOException(unavailable);}
            staticPaths.put(url,path);
            page=page.replace("\""+path+"\"","\""+url+"\"");
            if(path.equals("/celadon.png")){
                for(String manifest:new String[]{"/manifest.webmanifest","/manifest-en.webmanifest"}){
                    if(source.containsKey(manifest))
                        result.put(manifest,bytes(new String(source.get(manifest),StandardCharsets.UTF_8).replace(path,url)));
                }
            }
        }
        byte[] englishManifest=result.get("/manifest-en.webmanifest");
        if(englishManifest!=null){
            String template=new String(englishManifest,StandardCharsets.UTF_8);
            for(String lang:new String[]{"fr","de","es","ja","ko"}){
                result.put("/manifest-"+lang+".webmanifest",bytes(template.replace("\"lang\": \"en\"","\"lang\": \""+lang+"\"")));
            }
        }
        byte[] chinese=result.get("/manifest.webmanifest");
        if(chinese!=null){
            String traditional=new String(chinese,StandardCharsets.UTF_8).replace("简传","簡傳")
                    .replace("\"lang\": \"zh\"","\"lang\": \"zh-Hant\"");
            result.put("/manifest-zh-Hant.webmanifest",bytes(traditional));
        }
        result.put("/",bytes(page));
        return result;
    }
    // Diagnostics keep only event timestamps for this share, never peer names, URLs or file data.
    private volatile LocalTls localTls;
    private volatile long outsideAt,wrongHostAt,fullAt;
    String localAddress(){return listener.getInetAddress().getHostAddress();}
    private boolean recentEvent(long t){return t!=0&&System.nanoTime()-t<45000000000L;}
    boolean outsideSubnet(){return recentEvent(outsideAt);}
    boolean rejectedHost(){return recentEvent(wrongHostAt);}
    boolean busyListener(){return recentEvent(fullAt);}
    int retrySeconds(){
        return (int)Math.max(0,(retryAt-System.nanoTime()+999999999L)/1000000000L);
    }
    boolean homeResponds(){
        if(!listening())return false;
        try{checkHome(localTls);return true;}catch(Exception unavailable){return false;}
    }
    // Verify the listener bound to the Wi-Fi address, including the entire landing page.
    void checkHome(LocalTls tls)throws IOException{
        byte[] expected=assets.get("/");
        if(expected==null||expected.length==0)throw new IOException("Missing home page");
        try(Socket plain=new Socket(Proxy.NO_PROXY)){
            plain.connect(new InetSocketAddress(listener.getInetAddress(),port()),2000);
            plain.setSoTimeout(2500);
            try(Socket probe=tls==null?plain:tls.checkSocket(plain,listener.getInetAddress().getHostAddress(),port())){
                probe.setSoTimeout(2500);
                probe.getOutputStream().write(bytes("GET / HTTP/1.1\r\nHost: "+host+"\r\nConnection: close\r\n\r\n"));
                DataInputStream input=new DataInputStream(new BufferedInputStream(probe.getInputStream()));
                if(!line(input).startsWith("HTTP/1.1 200 "))throw new IOException("Local HTTP check failed");
                for(int i=0;!line(input).isEmpty();i++)if(i>64)throw new IOException();
                byte[] page=new byte[expected.length];input.readFully(page);
                if(!Arrays.equals(expected,page))throw new IOException("Unexpected home page");
                localTls=tls;
            }
        }
    }

    volatile boolean announcing,nameUnavailable;
    private static final class Check {
        final String peer,authority,origin;
        final long started=System.nanoTime();
        Check(String peer,String authority,String origin){this.peer=peer;this.authority=authority;this.origin=origin;}
    }
    private final Map<String,Check> checks=Collections.synchronizedMap(new LinkedHashMap<String,Check>(){
        protected boolean removeEldestEntry(Map.Entry<String,Check> e){return size()>128;}
    });
    private volatile Check checkedIp,checkedName;
    private boolean recent(Check c,String address){
        return c!=null&&c.authority.equalsIgnoreCase(address)&&System.nanoTime()-c.started<45000000000L;
    }
    int centerStatus(){return (recent(checkedIp,host)?1:0)|(recent(checkedName,alias)?2:0);}
    private void presence(InputStream in,OutputStream out,String method,String path,Map<String,String> h,String authority)throws IOException{
        // Same-origin GET may omit Origin, while the corresponding POST includes it.
        String origin=h.getOrDefault("origin",scheme+authority).toLowerCase(Locale.ROOT);
        if(!origin.equals("null")&&!origin.matches("https?://([a-z0-9-]+\\.local|localhost|(?:10|127)\\.\\d+\\.\\d+\\.\\d+|192\\.168\\.\\d+\\.\\d+|172\\.(?:1[6-9]|2[0-9]|3[01])\\.\\d+\\.\\d+)(:[0-9]+)?")){
            error(out,403,"仅支持局域网设备中心");return;
        }
        // Reply only to a one-use challenge from this session, route, browser origin and peer.
        // This is liveness feedback, not a paired session. Never touch the idle timer or file state.
        byte[] marker;
        if(method.equals("GET")&&path.equals("/presence")){
            String ticket=token();
            checks.put(ticket,new Check(peer(),authority,origin));
            marker=bytes("{\"nearbox\":3,\"id\":"+quote(state.publicId())+",\"check\":"+quote(ticket)+"}");
        }else if(method.equals("POST")&&path.equals("/presence/confirm")&&"32".equals(h.get("content-length"))&&!h.containsKey("transfer-encoding")){
            byte[] ticket=new byte[32];new DataInputStream(in).readFully(ticket);
            Check c=checks.remove(new String(ticket,StandardCharsets.US_ASCII));
            if(c==null||!c.peer.equals(peer())||!c.origin.equals(origin)||!c.authority.equalsIgnoreCase(authority)
                ||System.nanoTime()-c.started>12000000000L){error(out,403,"验证已过期");return;}
            if(authority.equals(host))checkedIp=c;else checkedName=c;
            marker=bytes("{\"confirmed\":true}");
        }else{error(out,400,"请求无效");return;}
        header(out,200,"application/json",marker.length,"Access-Control-Allow-Origin: *\r\n");out.write(marker);
    }
    void start() {
        new Thread(()->{
            try {
                while(!stopped) {
                    Socket s=listener.accept();
                    synchronized(clients) {
                        if(stopped){s.close();continue;}
                        if(!local(s.getInetAddress())){outsideAt=System.nanoTime();s.close();continue;}
                        if(clients.size()>=20){fullAt=System.nanoTime();s.close();continue;}
                        clients.add(s);
                        workers.execute(()->{
                            try(Socket sock=s) {
                                sock.setSoTimeout(30000);
                                current.set(sock);
                                handle(new BufferedInputStream(sock.getInputStream(),65536),sock.getOutputStream());
                            } catch(Exception ignored) {}
                            finally {current.remove();running.remove(s); synchronized(clients){clients.remove(s);} }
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
            if(stopped)return;
            stopped=true;
            try { listener.close(); } catch(IOException ignored){}
            for(Socket s:clients) try{s.close();} catch(Exception ignored){}
            workers.shutdownNow();
            new Thread(()->{for(Part p:parts.values())synchronized(p){discardPart(p);}},"NearBox cleanup").start();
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
    static String quote(String s){
        StringBuilder b=new StringBuilder("\"");
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if(c<32)b.append(String.format(Locale.US,"\\u%04x",(int)c));
            else { if(c=='"' || c=='\\')b.append('\\'); b.append(c); }
        }
        return b.append('"').toString();
    }
    private String listing(Entry dir) throws IOException {
        long[] capacity=fs.space(dir);
        StringBuilder b=new StringBuilder("{\"name\":").append(quote(dir.name)).append(",\"time\":").append(dir.time)
            .append(",\"storageLabel\":").append(fs instanceof DiskFiles && (dir.id.equals("volumes") || dir.id.equals(seen.get("root").id)))
            .append(",\"total\":").append(capacity[0]).append(",\"free\":").append(capacity[1])
            .append(",\"scope\":").append(quote(scope))
            .append(",\"syncFolder\":").append(quote(stableFolderId(dir)))
            .append(",\"writable\":").append(!readOnly&&fs.writable(dir)).append(",\"items\":[");
        boolean first=true;
        for(Entry e:fs.list(dir)){
            if(internal(e.name))continue;
            parents.put(e.id,dir);
            if(!first)b.append(',');
            first=false;
            b.append("{\"id\":").append(quote(remember(e))).append(",\"name\":").append(quote(e.name))
                .append(",\"mutable\":").append(!readOnly&&fs.writable(dir)).append(",\"dir\":").append(e.dir).append(",\"size\":").append(e.size)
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
        header(out,status,type,length,extra,"no-store");
    }
    private static void header(OutputStream out,int status,String type,long length,String extra,String cache) throws IOException {
        out.write(bytes("HTTP/1.1 "+status+(status==200?" OK":status==206?" Partial Content":" Error")+"\r\nConnection: close\r\n"+
            "Cache-Control: "+cache+"\r\nContent-Type: "+type+"\r\n"+
            (length<0?"":"Content-Length: "+length+"\r\n")+extra+
            "X-Content-Type-Options: nosniff\r\nReferrer-Policy: same-origin\r\n"+
            "Content-Security-Policy: default-src 'self'; connect-src 'self' http: https:; img-src 'self' data: blob:; media-src 'self' blob:; frame-src 'self' blob:; object-src 'none'; base-uri 'none'; frame-ancestors 'self'; form-action 'self'\r\n\r\n"));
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
    static boolean valid(String name){
        return !internal(name) && !name.isEmpty() && !name.equals(".") && !name.equals("..") && bytes(name).length<=240 &&
            !name.matches(".*[\\\\/:*?\"<>|\\p{Cntrl}].*") && name.indexOf('\n')<0 && name.indexOf('\r')<0 &&
            !name.endsWith(".") && name.trim().equals(name);
    }
    static boolean internal(String s){return s.startsWith(BIN)||s.startsWith(PART);}
    private static String pack(String s){return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes(s));}
    private static String decoded(Map<String,String> h,String field)throws IOException{
        return URLDecoder.decode(h.getOrDefault(field,""),"UTF-8");
    }
    private static String hash(byte[] data)throws Exception{
        return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(data));
    }
    private String stableFolderId(Entry dir)throws IOException{
        try{return hash(bytes(scope+"\n"+dir.id));}catch(Exception e){throw new IOException(e);}
    }
    private String stableDigest(Entry file)throws IOException{
        try{
            Entry before=fs.stat(file);
            if(before.dir)throw new Changed();
            String sha=digest(before);
            Entry after=fs.stat(before);
            if(before.size!=after.size||before.time!=after.time||!before.name.equals(after.name))throw new Changed();
            return sha;
        }catch(IOException ex){throw ex;}catch(Exception ex){throw new IOException(ex);}
    }
    private String digest(Entry e)throws Exception{
        MessageDigest d=MessageDigest.getInstance("SHA-256");
        try(InputStream in=fs.read(e)){
            byte[] buf=new byte[131072];int n;
            while((n=in.read(buf))>=0){if(stopped)throw new IOException();d.update(buf,0,n);}
        }
        return Base64.getEncoder().encodeToString(d.digest());
    }
    private String peer(){return current.get().getInetAddress().getHostAddress();}
    private boolean authenticated(String key){
        if(key==null||!peer().equals(devices.get(key)))return false;
        running.put(current.get(),key);return devices.containsKey(key);
    }
    void revoke(String key){
        devices.remove(key);trusted.remove(key);
        for(Map.Entry<Socket,String> r:running.entrySet())if(key.equals(r.getValue()))try{r.getKey().close();}catch(Exception ignored){}
    }
    void forget(){
        state.put("trust:"+scope,"");
        for(String key:trusted.keySet())revoke(key);
    }
    private synchronized void pair(Map<String,String> h,OutputStream out)throws Exception{
        String keep=h.getOrDefault("x-remember",""),proof=h.getOrDefault("x-trusted","");
        String saved=state.get("trust:"+scope),id=hash(bytes(proof)),grant="";
        long now=System.currentTimeMillis();
        boolean tls=scheme.startsWith("https"),known=false;
        StringBuilder valid=new StringBuilder();
        for(String row:saved.split("\n")){
            String[] record=row.split(" ");
            if(record.length==2 && Long.parseLong(record[1])>now){
                valid.append(row).append('\n');
                if(tls && !proof.isEmpty() && id.equals(record[0]))known=true;
            }
        }
        if(!known){
            if(!proof.isEmpty()){error(out,403,"请重新输入配对码");return;}
            int status=login(h.get("x-code"));
            if(status!=200){lastIssue="配对码错误或尝试过多";error(out,status,status==429?"尝试过多，请等 30 秒再试":"配对码错误，请查看手机");return;}
            if(tls && ("7".equals(keep)||"always".equals(keep))){
                grant=token();id=hash(bytes(grant));known=true;
                valid.append(id).append(' ').append("7".equals(keep)?now+604800000L:Long.MAX_VALUE).append('\n');
                state.put("trust:"+scope,valid.toString());
            }
        }
        lastUse=System.nanoTime();
        String key=token();devices.put(key,peer());pulse=System.nanoTime();if(known)trusted.put(key,id);
        lastIssue="";state.connected(peer());
        json(out,200,"{\"key\":"+quote(key)+",\"grant\":"+quote(grant)+"}");
    }
    private void log(String verb,String name){log(verb,name,null);}
    private synchronized void log(String verb,String name,Entry file){
        String row=new java.text.SimpleDateFormat("MM-dd HH:mm",Locale.US).format(new Date())+"  "+verb+"  "+name.replace('\n',' ').replace('\r',' ');
        state.record(scope,row,fs,file);
    }
    private Entry lookup(String id)throws IOException{
        Entry e=seen.get(id);if(e==null)throw new IOException();return e;
    }
    private Entry child(Entry dir,String name)throws IOException{
        for(Entry e:fs.list(dir))if(e.name.equalsIgnoreCase(name))return e;return null;
    }
    private Entry parent(Entry e)throws IOException{
        Entry p=parents.get(e.id);
        if(p==null||!fs.writable(p)||internal(e.name))throw new IOException();
        return p;
    }
    private void guardFolder(Entry e)throws IOException{
        if(!e.dir)return;
        for(String row:state.get(binKey()).split("\n")){
            TrashIndex t=TrashIndex.parse(row);
            if(t!=null&&t.path.startsWith(e.id+"/"))throw new IOException();
        }
        for(Part p:parts.values())if(p.actual==null&&p.tmp!=null&&p.tmp.id.startsWith(e.id+"/"))throw new IOException();
    }
    private void invalidate(Entry e){
        synchronized(this){
            String id=keys.remove(e.id);
            if(id!=null)seen.remove(id);
            parents.remove(e.id);
        }
    }
    private String binKey(){return "bin:"+scope;}
    private void saveBin(String value)throws IOException{
        if(!state.commitBin(binKey(),value))throw new IOException();
    }
    private synchronized String trash(Entry e)throws IOException{
        return trash(e,null);
    }
    private synchronized String trash(Entry e,String expected)throws IOException{
        Entry p=parent(e);
        e=fs.stat(e);
        if(!valid(e.name))throw new IOException();
        String id=token();
        String before=state.get(binKey());
        long time=System.currentTimeMillis();
        Entry marker=new TrashIndex(id,e.name,p.id,"",e.dir,e.size,time,"").write(fs,p);
        Entry hidden;
        try{
            if(expected!=null&&!expected.equals(stableDigest(e)))throw new Changed();
            if(stopped||readOnly)throw new IOException();
            hidden=fs.relocate(e,p,p,BIN+id);
        }
        catch(IOException|RuntimeException failed){
            // A provider may fail to return the new URI even after moving the file.
            try{if(fs.stat(e).name.equals(e.name)&&child(p,BIN+id)==null)TrashIndex.discard(fs,marker);}
            catch(Exception ignored){}
            throw failed;
        }
        TrashIndex t=new TrashIndex(id,e.name,p.id,hidden.id,e.dir,e.size,time,"");
        try{
            if(!t.matches(hidden))throw new IOException();
            saveBin(t.row()+"\n"+before);
        }catch(IOException|RuntimeException failure){
            try{
                if(child(p,e.name)==null){
                    fs.relocate(hidden,p,p,e.name);
                    TrashIndex.discard(fs,marker);
                    state.commitBin(binKey(),before);
                }
            }catch(Exception ignored){} // Keep the recovery record if rollback is impossible.
            throw failure;
        }
        invalidate(e);log("移入回收站",e.name);return id;
    }
    // Older installations kept the original name only in SharedPreferences.
    void upgradeTrash(){
        if(readOnly)return;
        Map<String,Set<String>> existing=new HashMap<>();
        for(String row:state.get(binKey()).split("\n")){
            if(stopped||readOnly)return;
            TrashIndex t=TrashIndex.parse(row);
            if(t==null||!t.flag.isEmpty()||!valid(t.name))continue;
            synchronized(this){
                try{
                    Entry p=fs.stat(new Entry(t.parent,"",true,0,0));
                    if(!fs.writable(p))continue;
                    Set<String> names=existing.get(p.id);
                    if(names==null){
                        names=new HashSet<>();
                        for(Entry c:fs.list(p))if(c.name.startsWith(BIN+"meta-"))names.add(c.name);
                        existing.put(p.id,names);
                    }
                    if(!names.add(TrashIndex.marker(t.id)))continue;
                    Entry item=fs.stat(new Entry(t.path,"",t.dir,0,0));
                    if(t.matches(item))t.write(fs,p);
                }catch(Exception ignored){} // Offline volumes can be retried next time.
            }
        }
    }
    private String rebuildTrash(String key)throws IOException{
        if(!rebuilding.compareAndSet(false,true))throw new IOException();
        try{
            TrashIndex.Scan scan=new TrashIndex.Scan();
            scan.walk(fs,seen.get("root"),0,()->stopped||readOnly||!devices.containsKey(key)||Thread.currentThread().isInterrupted());
            int added=0,unknown=0;
            synchronized(this){
                if(stopped||readOnly||!devices.containsKey(key))throw new InterruptedIOException();
                String current=state.get(binKey());
                Map<String,TrashIndex> known=new LinkedHashMap<>();
                for(String row:current.split("\n")){
                    TrashIndex t=TrashIndex.parse(row);
                    if(t!=null)known.putIfAbsent(t.id,t);
                }
                for(TrashIndex t:scan.items.values()){
                    TrashIndex old=known.get(t.id);
                    if(old!=null&&old.path.equals(t.path)&&old.parent.equals(t.parent)&&old.dir==t.dir&&
                       valid(old.name)&&(!old.flag.equals("U")||t.flag.equals("U")))continue;
                    try{
                        Entry item=fs.stat(new Entry(t.path,"",t.dir,0,0));
                        if(!t.matches(item)){scan.missed++;continue;}
                    }catch(IOException|SecurityException e){scan.missed++;continue;}
                    known.put(t.id,t);
                    if(t.flag.equals("U"))unknown++;
                    added++;
                }
                if(added>0){
                    StringBuilder records=new StringBuilder();
                    for(TrashIndex t:known.values())records.append(t.row()).append('\n');
                    saveBin(records.toString());
                }
            }
            return "{\"added\":"+added+",\"unknown\":"+unknown+",\"missed\":"+scan.missed+"}";
        }finally{rebuilding.set(false);}
    }
    private String displayFolder(String id){
        Entry root=seen.get("root");
        if(root.id.equals(id))return root.name;
        String base=root.id+(root.id.endsWith(":")?"":File.separator);
        if(id.startsWith(base))return root.name+" / "+id.substring(base.length()).replace(File.separator," / ");
        return id;
    }
    private synchronized String trashList(){
        StringJoiner list=new StringJoiner(",","[","]");
        for(String row:state.get(binKey()).split("\n")){
            TrashIndex t=TrashIndex.parse(row);
            if(t!=null)list.add("{\"id\":"+quote(t.id)+",\"name\":"+quote(t.name)+",\"dir\":"+t.dir+
                ",\"size\":"+t.size+",\"time\":"+t.time+",\"parent\":"+quote(displayFolder(t.parent))+
                ",\"recovered\":"+!t.flag.isEmpty()+",\"unknown\":"+t.flag.equals("U")+"}");
        }
        return list.toString();
    }
    private synchronized void restore(String id,boolean purge)throws IOException{
        restore(id,purge,"");
    }
    private synchronized void restore(String id,boolean purge,String requested)throws IOException{
        for(String row:state.get(binKey()).split("\n")){
            TrashIndex t=TrashIndex.parse(row);
            if(t==null||!t.id.equals(id))continue;
            if(t.flag.equals("U")&&(purge||requested.isEmpty()))throw new IOException();
            Entry p=fs.stat(new Entry(t.parent,"",true,0,0));
            Entry hidden=fs.stat(new Entry(t.path,"",t.dir,0,0));
            String name=requested.isEmpty()?t.name:requested;
            if(!t.matches(hidden)||!fs.writable(p))throw new IOException();
            Entry actual=child(p,hidden.name);
            if(actual==null||!actual.id.equals(hidden.id))throw new IOException();
            Entry restored=null;
            if(purge){
                if(hidden.dir)guardNestedTrash(hidden,0);
                fs.purge(hidden);
            }else{
                if(!valid(name))throw new IOException();
                if(child(p,name)!=null)throw new RestoreCollision();
                restored=fs.relocate(hidden,p,p,name);
            }
            t.clean(fs,p,hidden);
            String remaining=(state.get(binKey())+"\n").replace(row+"\n","").trim();
            saveBin(remaining.isEmpty()?"":remaining+"\n");
            log(purge?"清除":"还原",name,restored);return;
        }
        throw new IOException();
    }
    // A parent folder can be trashed after its old index has been lost. Never
    // recursively erase an independent recycled child along with its parent.
    private void guardNestedTrash(Entry folder,int depth)throws IOException{
        if(depth>128||stopped)throw new IOException();
        for(Entry e:fs.list(folder)){
            if(TrashIndex.isPayload(e.name))throw new IOException();
            if(e.dir)guardNestedTrash(e,depth+1);
        }
    }
    private Entry duplicate(Entry e,Entry target,int depth)throws IOException{
        if(depth>80||stopped||!valid(e.name))throw new IOException();
        Entry copy=fs.create(target,e.name,e.dir);
        if(e.dir){
            for(Entry c:fs.list(e))if(!internal(c.name))duplicate(c,copy,depth+1);
        }else{
            try(InputStream in=fs.read(e);OutputStream out=fs.write(copy)){copy(in,out,e.size);}
            catch(IOException failure){fs.discard(copy);throw failure;}
            fs.complete(copy);
        }
        return copy;
    }
    synchronized void expireTrash(int days){
        if(readOnly||days<=0)return;
        for(String line:state.get(binKey()).split("\n")){
            if(stopped)return;
            TrashIndex t=TrashIndex.parse(line);
            try{if(t!=null&&t.flag.isEmpty()&&t.time>0&&t.time<System.currentTimeMillis()-days*86400000L)restore(t.id,true);}
            catch(Exception ignored){}
        }
    }
    private synchronized String record(Change c,String key){
        String id=token();undo.put(key+":"+id,c);return id;
    }
    private synchronized void revert(String id)throws IOException{
        Change c=undo.get(id);
        if(c==null)throw new IOException();
        if(c.trash!=null)restore(c.trash,false);
        else{
            Entry fresh=fs.stat(c.after);
            if(fresh.dir!=c.after.dir||!fresh.name.equals(c.after.name)||fresh.size!=c.after.size||fresh.time!=c.after.time)throw new IOException();
            guardFolder(fresh);
            if(c.op.equals("/copy")||c.op.equals("/mkdir")){
                if(fresh.dir&&!fs.list(fresh).isEmpty()&&c.op.equals("/mkdir"))throw new IOException();
                parents.put(fresh.id,c.dest);trash(fresh);
            }else{
                if(child(c.parent,c.original.name)!=null)throw new IOException();
                fs.relocate(fresh,c.dest,c.parent,c.original.name);invalidate(fresh);
            }
        }
        undo.remove(id);log("撤销",c.original.name);
    }
    private synchronized String edit(String op,Entry e,String target,String name,String key)throws IOException{
        Entry p=parent(e);
        Change c=new Change();c.parent=p;c.op=op;c.original=e;
        if(!op.equals("/copy"))guardFolder(e);
        if(op.equals("/trash")){c.trash=trash(e);return record(c,key);}
        Entry dest=op.equals("/rename")?p:lookup(target);
        if(!dest.dir||!fs.writable(dest)||dest.id.equals(e.id)||dest.id.startsWith(e.id+"/"))throw new IOException();
        c.dest=dest;
        if(op.equals("/copy")){c.after=fs.stat(duplicate(e,dest,0));log("复制",c.after.name,c.after);return record(c,key);}
        if(!op.equals("/rename"))name=e.name;
        if(!valid(name)||child(dest,name)!=null)throw new IOException();
        c.after=fs.relocate(e,p,dest,name);invalidate(e);
        log(op.equals("/rename")?"重命名":"移动",c.after.name,c.after);return record(c,key);
    }
    private void discardPart(Part p){
        if(p.tmp!=null && p.actual==null)try{fs.discard(p.tmp);}catch(Exception ignored){}
    }
    private String partReply(Part p){
        return "{\"offset\":"+p.offset+",\"skipped\":"+p.skipped+",\"done\":"+(p.actual!=null)+",\"name\":"+quote(p.actual==null?p.name:p.actual)+"}";
    }
    private synchronized Part begin(Entry dir,String id,String key,Map<String,String> h)throws IOException{
        if(!id.matches("[a-zA-Z0-9_-]{16,80}")||!fs.writable(dir))throw new IOException();
        Part p=parts.get(id);
        if(p!=null){if(!p.owner.equals(key)||!p.dir.id.equals(dir.id))throw new IOException();return p;}
        p=new Part();p.name=decoded(h,"x-name");p.dir=dir;p.owner=key;
        p.sha=h.getOrDefault("x-sha256","");
        if(!p.sha.matches("[A-Za-z0-9+/]{43}="))throw new BadHash();
        p.size=Long.parseLong(h.get("x-size"));p.mode=h.getOrDefault("x-policy","keep");
        p.base=h.get("x-sync-base");
        if(p.base!=null&&!("new".equals(p.base)?"skip".equals(p.mode):
            "replace".equals(p.mode)&&p.base.matches("[A-Za-z0-9+/]{43}=")))throw new Changed();
        if(!valid(p.name)||p.size<0)throw new IOException();
        if("skip".equals(p.mode)&&child(dir,p.name)!=null){p.actual=p.name;p.offset=p.size;p.skipped=true;}
        else p.tmp=fs.create(dir,PART+token()+".part",false);
        parts.put(id,p);return p;
    }
    private synchronized void finishPart(Part p)throws IOException{
        Entry tmp=fs.stat(p.tmp);
        if(tmp.size!=p.size)throw new IOException();
        Entry old=child(p.dir,p.name);String recycled=null;
        // Compare under the same lock as the rename. An earlier listing is not consent to replace a newer file.
        if(p.base!=null){
            if("new".equals(p.base)){
                if(old!=null)throw new Changed();
            }else if(old==null||old.dir||!old.name.equals(p.name))throw new Changed();
            if(stopped)throw new IOException();
        }
        if(old!=null && "skip".equals(p.mode)){discardPart(p);p.actual=old.name;p.skipped=true;return;}
        String dest=p.name;
        if(old!=null && "replace".equals(p.mode)){
            if(old.dir)throw new IOException();
            parents.put(old.id,p.dir);recycled=trash(old,p.base);
        }else if(old!=null){
            int dot=p.name.lastIndexOf('.');
            String base=dot>0?p.name.substring(0,dot):p.name,ext=dot>0?p.name.substring(dot):"";
            Set<String> names=new HashSet<>();
            for(Entry f:fs.list(p.dir))names.add(f.name.toLowerCase(Locale.ROOT));
            for(int i=1;names.contains(dest.toLowerCase(Locale.ROOT));i++)dest=base+" ("+i+")"+ext;
        }
        Entry result;
        try{result=fs.relocate(tmp,p.dir,p.dir,dest);}
        catch(IOException ex){if(recycled!=null)restore(recycled,false);throw ex;}
        p.actual=result.name;received.incrementAndGet();log("接收",p.actual,result);fs.complete(result);
    }
    private String chunk(String op,Entry dir,Map<String,String> h,String key,InputStream in,long len)throws IOException{
        String id=h.get("x-job");
        Part p=op.equals("/begin")?begin(dir,id,key,h):parts.get(id);
        if(p==null||!key.equals(p.owner)||!dir.id.equals(p.dir.id))throw new IOException();
        synchronized(p){
            if(op.equals("/abort")){parts.remove(id);discardPart(p);return "{}";}
            if(op.equals("/chunk")&&p.actual==null){
                long offset=Long.parseLong(h.get("x-offset"));
                if(offset!=p.offset||len>4194304||p.offset+len>p.size)throw new IOException();
                byte[] data=new byte[(int)len];
                for(int pos=0;pos<data.length;){
                    int n=in.read(data,pos,Math.min(65536,data.length-pos));
                    if(n<0)throw new EOFException();
                    pos+=n;incoming.addAndGet(n);
                }
                if(stopped)throw new IOException();
                try(OutputStream out=p.offset==0?fs.write(p.tmp):fs.append(p.tmp)){out.write(data);}
                catch(IOException ex){parts.remove(id);discardPart(p);throw ex;}
                p.offset+=len;
                if(p.offset==p.size){
                    try{
                        if(!p.sha.equals(digest(p.tmp)))throw new BadHash();
                    }catch(Exception failed){
                        discardPart(p);parts.remove(id);throw new BadHash();
                    }
                    if(stopped||!devices.containsKey(key))throw new IOException();
                    finishPart(p);
                }
            }
            return partReply(p);
        }
    }
    private void zip(Entry e,String prefix,ZipOutputStream z,int depth)throws IOException{
        if(stopped||depth>80||internal(e.name)||e.name.contains("/")||e.name.contains("\\")||e.name.equals("..")||e.name.equals("."))throw new IOException();
        String path=prefix+e.name+(e.dir?"/":"");
        ZipEntry j=new ZipEntry(path);if(e.time>0)j.setTime(e.time);
        z.putNextEntry(j);
        if(!e.dir)try(InputStream in=fs.read(e)){copy(in,z,e.size);}
        z.closeEntry();
        if(e.dir)for(Entry c:fs.list(e))if(!internal(c.name))zip(c,path,z,depth+1);
    }
    static String mime(String name){
        String ext=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
        if(ext.matches("jpg|jpeg"))return "image/jpeg";
        if(ext.matches("png|gif|webp|avif|bmp"))return "image/"+ext;
        if(ext.matches("mp4|webm|ogg"))return "video/"+ext;
        if(ext.equals("mov"))return "video/quicktime";
        if(ext.matches("mp3|wav|flac|m4a"))return ext.equals("mp3")?"audio/mpeg":ext.equals("m4a")?"audio/mp4":"audio/"+ext;
        if(ext.equals("pdf"))return "application/pdf";
        return "application/octet-stream";
    }
    private void stream(Entry e,String range,OutputStream out,boolean thumb)throws IOException{
        e=fs.stat(e);if(e.dir)throw new IOException();
        if(thumb){
            byte[] img=state.thumbnail(fs,e);
            if(img!=null){header(out,200,"image/jpeg",img.length,"");out.write(img);return;}
        }
        long start=0,end=e.size-1;
        boolean partial=range!=null&&range.matches("bytes=[0-9]+-[0-9]*")&&e.size>0;
        if(partial){
            String[] pair=range.substring(6).split("-");
            start=Long.parseLong(pair[0]);if(pair.length>1)end=Math.min(end,Long.parseLong(pair[1]));
            if(start>end){header(out,416,"text/plain",0,"Content-Range: bytes */"+e.size+"\r\n");return;}
        }
        try(InputStream in=fs.read(e)){
            for(long left=start;left>0;){long n=in.skip(left);if(n<=0)throw new EOFException();left-=n;}
            header(out,partial?206:200,mime(e.name),end-start+1,"Accept-Ranges: bytes\r\n"+
                (partial?"Content-Range: bytes "+start+"-"+end+"/"+e.size+"\r\n":""));
            copy(in,out,end-start+1);
        }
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
        if((path.equals("/presence")||path.equals("/presence/confirm"))&&(host.equals(authority)||!localName.isEmpty()&&localName.equalsIgnoreCase(authority))){
            presence(in,out,req[0],path,h,authority);return;
        }
        if((!host.equals(authority) && (localName.isEmpty() || !localName.equalsIgnoreCase(authority))) ||
           (h.containsKey("origin") && !(scheme+authority).equalsIgnoreCase(h.get("origin"))) ||
           h.containsKey("transfer-encoding")){
            if(!host.equals(authority)&&!localName.equalsIgnoreCase(authority))wrongHostAt=System.nanoTime();
            error(out,403,"仅允许通过手机显示的地址访问");return;
        }
        boolean versioned=staticPaths.containsKey(path);
        if(versioned)path=staticPaths.get(path);
        if("GET".equals(req[0]) && assets.containsKey(path)){
            byte[] data=assets.get(path);
            header(out,200,path.endsWith(".js")?"text/javascript; charset=utf-8":path.endsWith(".css")?"text/css; charset=utf-8":path.endsWith(".webmanifest")?"application/manifest+json":path.endsWith(".png")?"image/png":"text/html; charset=utf-8",data.length,"",versioned?"private, max-age=31536000, immutable":"no-store");
            out.write(data);return;
        }
        if("GET".equals(req[0]) && (path.startsWith("/view/")||path.startsWith("/thumb/"))){
            String[] info=path.split("/");
            if(info.length!=4||!authenticated(media.get(info[2]))){error(out,401,"请重新配对");return;}
            transfers.incrementAndGet();
            try{stream(lookup(info[3]),h.get("range"),counted(out),info[1].equals("thumb"));}
            finally{lastUse=System.nanoTime();transfers.decrementAndGet();}
            return;
        }
        if(!"POST".equals(req[0])){error(out,404,"页面不存在");return;}
        long len;
        try {len=Long.parseLong(h.get("content-length"));}catch(Exception e){len=-1;}
        if(len<0){error(out,411,"缺少文件大小");return;}
        if(path.equals("/pair")){
            try{pair(h,out);}catch(Exception e){error(out,500,"配对失败");}return;
        }
        String key=h.get("x-key"),id=h.get("x-id");
        boolean download=path.equals("/download");
        if((download||path.equals("/zip")) && len>0 && len<=1048576){
            ByteArrayOutputStream body=new ByteArrayOutputStream();
            copy(in,body,len);
            String[] parts=body.toString("UTF-8").split("&");
            if(parts.length==2 && parts[0].startsWith("key=") && parts[1].startsWith("id=")){
                key=parts[0].substring(4); id=URLDecoder.decode(parts[1].substring(3),"UTF-8");
            }
        }
        if(!authenticated(key)){error(out,401,"请重新配对");return;}
        pulse=System.nanoTime();
        if(path.equals("/pulse")){json(out,200,"{}");return;}
        if(readOnly&&(!path.matches("/(session|list|signature|hash|analysis|scanStatus|disconnect|zip|download|receipt|bin|history|notes|archives|archiveStatus|info)")||
             path.equals("/archives")&&!"list".equals(h.get("x-op"))||
             path.equals("/notes")&&len>0||"clear".equals(h.get("x-action")))){
            error(out,403,"当前设备为只读共享");return;
        }
        Entry entry=path.equals("/zip")?seen.get("root"):id==null?null:seen.get(id);
        if(entry==null){error(out,404,"请刷新目录后重试");return;}
        lastUse=System.nanoTime();
        transfers.incrementAndGet();
        boolean sending=false;
        try {
            String job=key+":"+h.getOrDefault("x-job","");
            if(path.equals("/info")){
                json(out,200,"{\"device\":"+quote(deviceName)+",\"alias\":"+quote(alias)+",\"host\":"+quote(host)+",\"readonly\":"+readOnly+",\"publicId\":"+quote(state.publicId())+"}");
            }else if(path.equals("/archives")){
                if(len>2097152)throw new IOException();
                byte[] body=new byte[(int)len];new DataInputStream(in).readFully(body);
                String[] fields=new String(body,StandardCharsets.UTF_8).split("\n",-1);
                if(fields.length!=2)throw new IOException();
                List<Entry> chosen=new ArrayList<>();
                for(String uid:fields[0].split(","))chosen.add(lookup(uid));
                Set<Integer> pick=new HashSet<>();
                if(!fields[1].isEmpty())for(String n:fields[1].split(","))pick.add(Integer.parseInt(n));
                String owner=key,op=h.get("x-op");
                Archives arc=new Archives(fs,state.scratch(),()->stopped||!devices.containsKey(owner));
                if(archives.putIfAbsent(key,arc)!=null){error(out,409,"已有压缩任务");return;}
                try{
                    String result=arc.run(entry,chosen,op,decoded(h,"x-name"),decoded(h,"x-password").toCharArray(),pick);
                    if(!"list".equals(op))log("extract".equals(op)?"解压":"压缩",arc.savedEntry.name,arc.savedEntry);
                    json(out,200,result);
                }finally{archives.remove(key);}
            }else if(path.equals("/archiveStatus")){
                Archives arc=archives.get(key);json(out,200,arc==null?"{}":arc.status("cancel".equals(h.get("x-action"))));
            }else if(path.equals("/undo")){
                revert(key+":"+h.get("x-undo"));json(out,200,"{}");
            }else if(path.equals("/receipt")){
                json(out,200,"{\"sha\":"+quote(receipts.getOrDefault(job,""))+"}");
            }else if(path.equals("/analysis") && entry.dir){
                FolderScan scan=new FolderScan(fs);
                scan.job=job;
                if(scans.putIfAbsent(key,scan)!=null){error(out,409,"已有扫描任务，请稍候");return;}
                try{json(out,200,scan.run(entry,()->stopped||!devices.containsKey(h.get("x-key"))));}
                finally{scans.remove(key);}
            }else if(path.equals("/scanStatus")){
                FolderScan task=scans.get(key);
                if(task!=null&&h.containsKey("x-job")&&!job.equals(task.job))task=null;
                if(task!=null&&"cancel".equals(h.get("x-action")))task.cancelled=true;
                json(out,200,"{\"count\":"+(task==null?0:task.count)+"}");
            }else if(path.equals("/session")){
                String ticket=token();media.put(ticket,key);
                json(out,200,"{\"ticket\":"+quote(ticket)+",\"quick\":"+quote(state.get("quick:"+scope))+"}");
            }else if(path.equals("/quick")){
                if(len<2||len>131072){error(out,400,"快捷访问列表过长");return;}
                byte[] data=new byte[(int)len];new DataInputStream(in).readFully(data);
                state.put("quick:"+scope,new String(data,StandardCharsets.UTF_8));
                json(out,200,"{}");
            }else if(path.equals("/disconnect")){
                running.remove(current.get());revoke(key);json(out,200,"{}");
            }else if(path.equals("/history")){
                String log=state.webHistory(scope,"clear".equals(h.get("x-action")));
                json(out,200,"{\"text\":"+quote(log)+"}");
            }else if(path.equals("/notes")){
                if("clear".equals(h.get("x-action")))notes.clear();
                if(len>65536)throw new IOException();
                if(len>0){
                    byte[] text=new byte[(int)len];new DataInputStream(in).readFully(text);
                    notes.add(0,new String(text,StandardCharsets.UTF_8));if(notes.size()>30)notes.remove(notes.size()-1);
                }
                StringJoiner list=new StringJoiner(",","[","]");for(String n:notes)list.add(quote(n));json(out,200,list.toString());
            }else if(path.equals("/signature")&&!entry.dir){
                MessageDigest full=MessageDigest.getInstance("SHA-256"),part=MessageDigest.getInstance("SHA-256");
                byte[] data=new byte[65536];int used=0;
                try(InputStream file=fs.read(entry)){
                    for(int n;(n=file.read(data,0,Math.min(data.length,4194304-used)))>=0;){
                        if(stopped)throw new IOException();
                        part.update(data,0,n);used+=n;
                        if(used==4194304){full.update(part.digest());used=0;}
                    }
                    if(used>0)full.update(part.digest());
                }
                json(out,200,"{\"hash\":"+quote(Base64.getEncoder().encodeToString(full.digest()))+"}");
            }else if(path.equals("/hash")&&!entry.dir){
                json(out,200,"{\"hash\":"+quote(stableDigest(entry))+"}");
            }else if(path.equals("/bin")){
                json(out,200,trashList());
            }else if(path.equals("/rebuildTrash")){
                json(out,200,rebuildTrash(key));
            }else if(path.equals("/restore")||path.equals("/purge")){
                if(path.equals("/purge")&&!"permanent".equals(h.get("x-confirm"))){error(out,400,"需要确认永久删除");return;}
                restore(h.get("x-item"),path.equals("/purge"),decoded(h,"x-name"));json(out,200,"{}");
            }else if(path.matches("/(rename|copy|move|trash)")){
                String action=edit(path,entry,h.get("x-target"),decoded(h,"x-name"),key);json(out,200,"{\"undo\":"+quote(action)+"}");
            }else if(path.matches("/(begin|chunk|abort)")&&entry.dir){
                json(out,200,chunk(path,entry,h,key,in,len));
            }else if(path.equals("/zip")){
                String[] ids=id.split(",");
                for(String uid:ids)lookup(uid);
                sending=true;
                header(out,200,"application/zip",-1,"Content-Disposition: attachment; filename=\"SimplySend.zip\"\r\n");
                MessageDigest sum=MessageDigest.getInstance("SHA-256");
                try(ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(new java.security.DigestOutputStream(counted(out),sum),131072))){
                    z.setLevel(0);Set<String> used=new HashSet<>();
                    for(String uid:ids){Entry item=lookup(uid);zip(item,used.add(item.name)?"":uid.substring(0,6)+"/",z,0);}
                    z.finish();z.flush();
                    receipts.put(job,Base64.getEncoder().encodeToString(sum.digest()));
                }
                log("打包下载",ids.length+" 项");
            }else if(download && !entry.dir){
                entry=fs.stat(entry);
                if(entry.dir)throw new IOException();
                try(InputStream file=fs.read(entry)){
                    String enc=URLEncoder.encode(entry.name,"UTF-8").replace("+","%20");
                    sending=true;
                    header(out,200,"application/octet-stream",entry.size,"Content-Disposition: attachment; filename=\"download\"; filename*=UTF-8''"+enc+"\r\n");
                    MessageDigest sum=MessageDigest.getInstance("SHA-256");
                    copy(file,new java.security.DigestOutputStream(counted(out),sum),entry.size);
                    receipts.put(job,Base64.getEncoder().encodeToString(sum.digest()));
                    log("发送",entry.name,entry);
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
                        try(OutputStream dest=fs.write(created)){copy(in,dest,len);incoming.addAndGet(len);}
                        ok=true;
                    } finally {if(!ok)fs.discard(created);}
                    received.incrementAndGet();
                    log("接收",created.name,created);fs.complete(created);
                }
                parents.put(created.id,entry);
                String undoId="";
                if(dir){Change c=new Change();c.op=path;c.dest=entry;c.original=c.after=created;undoId=record(c,key);}
                json(out,200,"{\"undo\":"+quote(undoId)+",\"name\":"+quote(created.name)+",\"id\":"+quote(remember(created))+"}");
            } else error(out,404,"请刷新目录");
        } catch(RestoreCollision e){error(out,409,"原位置已有同名项目，请换名还原");
        } catch(Changed e){error(out,409,"同步时文件发生变化，已跳过");
        } catch(Archives.Problem e){error(out,400,e.getMessage());
        } catch(BadHash e){
            error(out,422,"SHA-256 校验失败，未替换原文件");
        } catch(Exception e){
            if(!sending)error(out,500,"操作未完成，请检查重名、空间、权限或目录下是否有回收项");
        } finally {lastUse=System.nanoTime();transfers.decrementAndGet();}
    }
}

