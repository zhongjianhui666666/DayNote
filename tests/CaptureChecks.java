package cn.daynote;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;
import static cn.daynote.FrameCheck.Result.*;

public class CaptureChecks {
 static boolean sample(BufferedImage image){
  int w=image.getWidth(),h=image.getHeight(),stride=w*4+64;
  ByteBuffer bytes=ByteBuffer.allocateDirect(h*stride);
  for(int y=0;y<h;y++){
   bytes.position(y*stride);
   for(int x=0;x<w;x++){
    int p=image.getRGB(x,y);
    bytes.put((byte)(p>>16)).put((byte)(p>>8)).put((byte)p).put((byte)(p>>24));
   }
   for(int i=0;i<64;i++)bytes.put((byte)255);
  }
  bytes.rewind();
  boolean result=FrameCheck.black(bytes,w,h,stride,4);
  assert bytes.position()==0;
  return result;
 }
 public static void main(String[] args)throws Exception{
  for(int w:new int[]{360,720,1080,1440,2400}){
   int h=w==2400?1080:w*2;
   BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
   assert sample(im);
   java.awt.Graphics2D g=im.createGraphics();
   g.setColor(java.awt.Color.BLACK);g.fillRect(0,0,w,h);
   g.setColor(java.awt.Color.WHITE);
   g.fillRect(0,0,w,h/20);g.fillRect(0,h-h/35,w,h/35);
   g.fillRect(w-w/45,h/4,w/50,h/9);
   assert sample(im);
   g.setFont(g.getFont().deriveFont(w/28f));
   g.drawString("14:00",w/4,h/3);
   assert !sample(im);
   g.setColor(new java.awt.Color(22,22,22));g.fillRect(0,0,w,h);
   assert !sample(im);
   g.dispose();
  }
  FrameCheck f=new FrameCheck();
  assert f.inspect(0,false)==NORMAL;
  assert f.inspect(10,true)==WAIT;
  assert f.inspect(650,true)==WAIT;
  assert f.inspect(959,false)==CONFIRM;
  assert f.inspect(960,false)==BLOCK;
  assert f.inspect(961,true)==BLOCK;
  for(String brand:new String[]{"OnePlus","OPPO","realme","VIVO","iqoo","Xiaomi","redmi","POCO","HONOR","HUAWEI","Samsung"}){
   assert CaptureHelp.lookup(brand)!=null;
   assert CaptureHelp.forDevice("unknown",brand).brand.equals(CaptureHelp.lookup(brand).brand);
  }
  assert CaptureHelp.forDevice("OnePlus","OPPO").keyword.equals("屏幕共享保护");
  assert CaptureHelp.forDevice("Redmi","Xiaomi").keyword.equals("屏幕共享防护");
  assert CaptureHelp.forDevice("unknown",null).brand.equals("安卓");
  System.out.println("Capture checks passed");
  if(args.length>0){
   BufferedImage report=ImageIO.read(new File(args[0]));
   assert sample(report.getSubimage(331,390,610,1344));
   assert !sample(report);
   for(int i=1;i<args.length;i++)assert !sample(ImageIO.read(new File(args[i])));
   System.out.println("Black preview detected, surrounding UI and "+(args.length-1)+" reference screens accepted");
  }
 }
}
