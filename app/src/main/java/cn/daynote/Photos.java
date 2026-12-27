package cn.daynote;
import android.graphics.*;
import android.media.ExifInterface;
import android.content.*;
import android.provider.MediaStore;
import android.net.Uri;
import android.os.*;
import android.widget.ImageView;
import java.io.*;
import java.util.concurrent.*;

final class Photos {
 static final String CAMERA="拍照",SCREEN="截屏",ALBUM="相册";
 static final int GRANT=Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
 static final ExecutorService pool=Executors.newFixedThreadPool(2);
 static Intent camera(Context c,File target){
  Uri uri=CaptureProvider.uri(c,target);
  Intent i=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
  i.putExtra(MediaStore.EXTRA_OUTPUT,uri);
  i.setClipData(ClipData.newRawUri("拾日",uri));i.addFlags(GRANT);
  return i;
 }
 static void png(Bitmap bitmap,File f)throws IOException{
  try(FileOutputStream os=new FileOutputStream(f)){
   if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,os))throw new IOException("截屏未保存");
   os.getFD().sync();
  }
 }
 // Only preview and upload are downsampled. The original is never re-encoded.
 static Bitmap decode(File f,int longest)throws IOException{
  BitmapFactory.Options o=new BitmapFactory.Options();
  o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),o);
  if(o.outWidth<=0||o.outHeight<=0)throw new IOException("图片格式不支持");
  o.inJustDecodeBounds=false;o.inSampleSize=1;
  while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>longest||
         (long)o.outWidth*o.outHeight/o.inSampleSize/o.inSampleSize>8500000)o.inSampleSize*=2;
  Bitmap b=BitmapFactory.decodeFile(f.getPath(),o);
  if(b==null)throw new IOException("图片读取失败");
  int orientation=1;
  try{orientation=new ExifInterface(f.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);}catch(Exception ignored){}
  Matrix m=new Matrix();
  switch(orientation){
   case 2:m.setScale(-1,1);break;
   case 3:m.setRotate(180);break;
   case 4:m.setScale(1,-1);break;
   case 5:m.setRotate(90);m.postScale(-1,1);break;
   case 6:m.setRotate(90);break;
   case 7:m.setRotate(-90);m.postScale(-1,1);break;
   case 8:m.setRotate(-90);break;
   default:return b;
  }
  Bitmap rotated=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),m,true);
  if(rotated!=b)b.recycle();
  return rotated;
 }
 static void thumb(File f,ImageView view){
  thumb(f,view,480);
 }
 static void thumb(File f,ImageView view,int size){
  view.setTag(f);
  pool.execute(()->{
   try{
    Bitmap b=decode(f,size);
    view.post(()->{if(f.equals(view.getTag())){view.setImageBitmap(b);view.setAlpha(0f);view.animate().alpha(1f).setDuration(180).start();}});
   }catch(Exception ignored){}
  });
 }
}
