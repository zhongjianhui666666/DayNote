package cn.daynote;
import android.os.Bundle;
import android.content.Intent;

/** Keep a tile capture separate from an open calendar or unsaved edits. */
public final class Photo extends Base {
 public void onCreate(Bundle state){
  super.onCreate(state);
  restoreCamera(state);
  if(state==null)camera();else if(cameraTarget==null)finish();
 }
 protected void onNewIntent(Intent i){
  super.onNewIntent(i);
  if(cameraTarget==null&&draft==null&&generation==0)camera();
 }
}
