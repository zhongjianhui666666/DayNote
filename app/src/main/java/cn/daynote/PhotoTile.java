package cn.daynote;
import android.content.Intent;
public final class PhotoTile extends Tile {
 @Override Intent target(){return new Intent(this,Photo.class);}
}
