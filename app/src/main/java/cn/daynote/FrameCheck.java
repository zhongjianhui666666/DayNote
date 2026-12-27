package cn.daynote;

import java.nio.ByteBuffer;

/** Sample the content in the RGBA plane before allocating or saving a bitmap. */
final class FrameCheck {
 static final int WAIT_MS=950;
 enum Result { WAIT, NORMAL, CONFIRM, BLOCK }
 private long deadline=-1;
 boolean waiting(){return deadline>=0;}
 Result inspect(long now,boolean black){
  if(waiting()&&now>=deadline)return Result.BLOCK;
  if(!black)return waiting()?Result.CONFIRM:Result.NORMAL;
  if(!waiting())deadline=now+WAIT_MS;
  return Result.WAIT;
 }
 static boolean black(ByteBuffer pixels,int width,int height,int stride,int pixel){
  if(width<1||height<1||pixel<4||stride<width*pixel)throw new IllegalArgumentException();
  // Ignore navigation/status bars and floating edge handles, including landscape.
  int x0=width/20,y0=height/14,lit=0;
  int dx=Math.max(1,width/180),dy=Math.max(1,height/300);
  int start=pixels.position();
  for(int y=y0;y<height-y0;y+=dy){
   int row=start+y*stride;
   for(int x=x0;x<width-x0;x+=dx){
    int i=row+x*pixel;
    if((pixels.get(i+3)&255)>8&&((pixels.get(i)&255)>12||
       (pixels.get(i+1)&255)>12||(pixels.get(i+2)&255)>12)){
     if(++lit>=8)return false;
    }
   }
  }
  return true;
 }
}
