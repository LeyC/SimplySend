package lan.nearbox;
import java.io.*;
import java.util.zip.*;
import org.apache.commons.compress.archivers.sevenz.*;
public class ArchiveSamples {
 public static void main(String[] args)throws Exception{
  File dir=new File(args[0]);
  try(SevenZOutputFile z=new SevenZOutputFile(new File(dir,"示例.7z"))){
    for(String file:new String[]{"一.txt","二.txt"}){
      SevenZArchiveEntry e=new SevenZArchiveEntry();e.setName("嵌套/"+file);z.putArchiveEntry(e);
      z.write(file.getBytes("UTF-8"));z.closeArchiveEntry();
    }
  }
  try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(new File(dir,"invalid.zip")))){
   z.putNextEntry(new ZipEntry("../other.txt"));z.write(65);z.closeEntry();
  }
 }
}
