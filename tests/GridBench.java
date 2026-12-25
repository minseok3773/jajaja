package kr.matchpilot.app;
import java.nio.file.*;
import java.util.*;
class GridBench{
 public static void main(String[] args)throws Exception{
  int[] p=new int[396*792];byte[] raw=Files.readAllBytes(Paths.get(args[0]));
  for(int i=0;i<p.length;i++)p[i]=((raw[i*3]&255)<<16)|((raw[i*3+1]&255)<<8)|(raw[i*3+2]&255);
  Locator l=new Locator(396,792);l.blobs(p);
  Locator.Grid g=l.locate(p);if(g==null)throw new AssertionError("no grid");
  System.out.println(g.cols+" x "+g.rows+" rect "+(71+547*g.left)+","+(148+973*g.top)+" "+(71+547*g.right())+","+(148+973*g.bottom()));
  for(int y=0;y<g.rows;y++)System.out.println(new String(g.base,y*g.cols,g.cols));
  System.out.println("stable "+Logic.stable(g.base,g.cols));
  if(g.cols!=7||g.rows!=7||!Logic.stable(g.base,g.cols)||Math.abs(g.left*547+71-137)>4||Math.abs(g.top*973+148-656)>4||Math.abs(g.right()*547+71-553)>4||Math.abs(g.bottom()*973+148-1071)>4)throw new AssertionError();
  System.out.println("anchor indices "+Arrays.toString(g.anchors()));
  for(int i:new int[]{0,6,12,13,35,38,42,44,45,48})if(g.base[i]!='?')throw new AssertionError(i);
  long start=System.nanoTime();
  for(int z=0;z<70;z++)l.locate(p);
  System.out.println("ms "+(System.nanoTime()-start)/70e6);
 }
}
