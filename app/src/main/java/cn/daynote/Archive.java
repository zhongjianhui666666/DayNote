package cn.daynote;
import java.io.*;
import java.util.*;

/** One immutable original per confirmed import. Multiple events can share it. */
final class Archive {
 static File dir(File parent,String name){
  File f=new File(parent,name);
  if(!f.isDirectory()&&!f.mkdirs()&&!f.isDirectory())throw new IllegalStateException("无法创建图片目录");
  return f;
 }
 static String valid(String id){
  if(id==null||!id.matches("[a-f0-9]{32}"))throw new IllegalArgumentException("无效的原图编号");
  return id;
 }
 static File staging(File cache,String id){return new File(dir(cache,"incoming"),valid(id)+".jpg");}
 static File path(File files,String id){return new File(dir(files,"originals"),valid(id)+".original");}
 static String id(File file){return valid(file.getName().split("\\.")[0]);}
 static File create(File cache)throws IOException{
  File f=staging(cache,UUID.randomUUID().toString().replace("-",""));
  if(!f.createNewFile())throw new IOException("无法创建临时文件");
  return f;
 }
 static void copy(InputStream from,File to)throws IOException{
  if(from==null)throw new IOException("没有读到图片");
  try(FileOutputStream output=new FileOutputStream(to)){
   byte[] buffer=new byte[65536];
   long bytes=0;
   int len;
   while((len=from.read(buffer))!=-1){
    bytes+=len;
    if(bytes>128L*1024*1024)throw new IOException("原图超过 128 MB");
    output.write(buffer,0,len);
   }
   if(bytes==0)throw new IOException("图片为空");
   output.getFD().sync();
  }catch(IOException e){to.delete();throw e;}
 }
 static void commit(File staged,File target)throws IOException{
  if(!staged.isFile()||staged.length()==0||target.exists())throw new IOException("无法归档原图");
  if(staged.renameTo(target))return;
  try(InputStream in=new FileInputStream(staged)){copy(in,target);}
  staged.delete();
 }
 static void release(File files,String id,List<Event> remaining){
  for(Event e:remaining)if(id.equals(e.original))return;
  if(id.matches("[a-f0-9]{32}"))path(files,id).delete();
 }
 static void sweep(File cache){
  File[] files=new File(cache,"incoming").listFiles();
  if(files!=null)for(File f:files)if(f.isFile()&&f.lastModified()<System.currentTimeMillis()-86400000L)f.delete();
 }
}
