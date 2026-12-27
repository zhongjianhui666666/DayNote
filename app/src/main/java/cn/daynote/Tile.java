package cn.daynote;
import android.app.*;
import android.content.*;
import android.os.Build;
import android.service.quicksettings.TileService;

public class Tile extends TileService {
 public void onTileAdded(){super.onTileAdded();Welcome.tile(this,this instanceof PhotoTile,true);}
 public void onTileRemoved(){super.onTileRemoved();Welcome.tile(this,this instanceof PhotoTile,false);}
 public void onStartListening(){super.onStartListening();Welcome.tile(this,this instanceof PhotoTile,true);}
 public void onClick(){
   if(isLocked()) unlockAndRun(this::open); else open();
 }
 Intent target(){return new Intent(this,Vault.ready(this)?Snap.class:Main.class).putExtra("setup",true);}
 private void open(){
   Intent i=target().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   if(Build.VERSION.SDK_INT>=34) startActivityAndCollapse(PendingIntent.getActivity(this,this instanceof PhotoTile?46:45,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
   else startActivityAndCollapse(i);
 }
}
