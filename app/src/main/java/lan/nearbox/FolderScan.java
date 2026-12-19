package lan.nearbox;

import java.io.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import lan.nearbox.ShareServer.Entry;
import static lan.nearbox.ShareServer.quote;

/** One local scan. Descendant names, not filesystem IDs, are returned for navigation. */
final class FolderScan {
    private final ShareServer.Storage fs;
    String job;
    volatile boolean cancelled;
    volatile int count;
    private int dirs,skipped,emptyCount,oldCount;
    private final long cutoff=System.currentTimeMillis()-365L*86400000L;
    private final long[] sizes=new long[6],totals=new long[6];
    private final List<String> empty=new ArrayList<>(),kids=new ArrayList<>();
    private final PriorityQueue<Rank> top=new PriorityQueue<>(),folders=new PriorityQueue<>(),old=new PriorityQueue<>();
    private BooleanSupplier stopped;
    private static final String[] formats={
        " jpg jpeg gif png heic heif avif webp bmp dng raw cr2 nef tiff tif svg ",
        " mp4 avi m4v mov mkv webm flv wmv ts 3gp mpg mpeg ",
        " pdf doc docx xls xlsx ppt pptx txt csv md html json xml log rtf epub odt ",
        " zip rar 7z gz tar tgz bz2 xz apk aab iso ",
        " mp3 aac m4a flac ogg opus wav wma amr "
    };
    FolderScan(ShareServer.Storage storage){fs=storage;}
    private static int group(String name){
        int dot=name.lastIndexOf('.');
        if(dot>0&&dot<name.length()-1){
            String ext=" "+name.substring(dot+1).toLowerCase(Locale.ROOT)+" ";
            for(int i=0;i<formats.length;i++)if(formats[i].contains(ext))return i;
        }
        return 5;
    }
    private static class Rank implements Comparable<Rank>{
        long amount;String value;
        Rank(long n,String data){amount=n;value=data;}
        public int compareTo(Rank other){return Long.compare(amount,other.amount);}
    }
    private static String record(String path,Entry e,long n){
        return "["+quote(path)+","+n+","+e.time+","+e.dir+"]";
    }
    private static void offer(PriorityQueue<Rank> list,long n,String path,Entry e){
        if(list.size()==100){
            if(list.peek().amount>=n)return;
            list.poll();
        }
        list.add(new Rank(n,record(path,e,n)));
    }
    private static String sorted(PriorityQueue<Rank> q){
        List<String> lines=new ArrayList<>();while(!q.isEmpty())lines.add(q.poll().value);
        Collections.reverse(lines);return lines.toString();
    }
    private void check()throws IOException{
        if(cancelled||stopped.getAsBoolean()||Thread.currentThread().isInterrupted())throw new InterruptedIOException();
    }
    private long visit(Entry parent,String prefix,int depth)throws IOException{
        check();if(depth>96){skipped++;return 0;}
        List<Entry> rows;
        try{rows=fs.list(parent);}catch(Exception e){if(depth==0)throw new IOException(e);skipped++;return 0;}
        if(depth>0&&rows.isEmpty()){
            emptyCount++;if(empty.size()<100)empty.add(record(prefix,parent,0));
        }
        long sum=0;
        for(Entry e:rows){
            check();
            if(ShareServer.internal(e.name))continue;
            String name=depth==0?e.name:prefix+"/"+e.name;
            if(e.dir){
                dirs++;
                int before=skipped;
                long n=visit(e,name,depth+1);sum+=n;
                offer(folders,n,name,e);
                if(depth==0&&before==skipped)kids.add(record(name,e,n));
            }else{
                int g=group(e.name);count++;totals[g]++;
                if(e.size<0){skipped++;continue;}
                sizes[g]+=e.size;sum+=e.size;offer(top,e.size,name,e);
                if(e.time>0&&e.time<cutoff){oldCount++;offer(old,e.size,name,e);}
            }
        }
        return sum;
    }
    String run(Entry root,BooleanSupplier stop)throws IOException{
        stopped=stop;
        long bytes=visit(root,"",0);
        if(cancelled)throw new InterruptedIOException();
        return "{\"bytes\":"+bytes+",\"count\":"+count+",\"dirs\":"+dirs+",\"skipped\":"+skipped+
            ",\"sizes\":"+Arrays.toString(sizes)+",\"totals\":"+Arrays.toString(totals)+",\"top\":"+sorted(top)+
            ",\"folders\":"+sorted(folders)+",\"children\":"+kids+",\"old\":"+sorted(old)+
            ",\"empty\":"+empty+",\"oldCount\":"+oldCount+",\"emptyCount\":"+emptyCount+"}";
    }
}
