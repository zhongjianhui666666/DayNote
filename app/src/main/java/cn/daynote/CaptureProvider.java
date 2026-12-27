package cn.daynote;
import android.content.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.database.*;
import android.provider.OpenableColumns;
import java.io.*;

/** The system camera receives a temporary grant for a single, pre-created file. */
public final class CaptureProvider extends ContentProvider {
 static Uri uri(Context c,File f){
  return new Uri.Builder().scheme("content").authority(c.getPackageName()+".camera").appendPath(Archive.id(f)).build();
 }
 public boolean onCreate(){return true;}
 private File file(Uri uri){
  if(uri.getPathSegments().size()!=1)throw new IllegalArgumentException();
  File f=Archive.staging(getContext().getCacheDir(),uri.getLastPathSegment());
  if(!f.isFile())throw new IllegalArgumentException("图片不存在");
  return f;
 }
 public String getType(Uri uri){return "image/jpeg";}
 public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  return ParcelFileDescriptor.open(file(uri),ParcelFileDescriptor.parseMode(mode));
 }
 public Cursor query(Uri uri,String[] projection,String sel,String[] args,String order){
  File f=file(uri);
  String[] columns=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
  MatrixCursor result=new MatrixCursor(columns);
  MatrixCursor.RowBuilder row=result.newRow();
  for(String column:columns)row.add(OpenableColumns.DISPLAY_NAME.equals(column)?f.getName():OpenableColumns.SIZE.equals(column)?Long.valueOf(f.length()):null);
  return result;
 }
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
