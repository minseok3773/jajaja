package kr.matchpilot.app;
import java.util.*;
// Stream noise and a ticking counter are not new pictures. A settled move is exactly one.
public class MomentCheck {
 static final int W=396,H=792;static final int[] C={0xd72531,0x176be5,0x2bbe52,0xfbc629};
 static int[] draw(int[] cells,int shift,int noise,long seed){
  Random r=new Random(seed);int[] p=new int[W*H];
  for(int y=0;y<H;y++)for(int x=0;x<W;x++){
   int c=0x203060;
   if(y<100)c=(int)(seed*7919)&0xffffff;
   else if(y>=250&&y<682){int k=(y-250)/48*9+x/44,dy=(y-250)%48-24-(k<27?shift:0),dx=x%44-22;c=dx*dx+dy*dy<300?C[cells[k]]:0x93a7d9;}
   int n=noise==0?0:r.nextInt(noise*2+1)-noise,v=0;
   for(int s=16;s>=0;s-=8)v=v<<8|Math.max(0,Math.min(255,(c>>s&255)+n));
   p[y*W+x]=v|0xff000000;
  }
  return p;
 }
 static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[] a){
  Moments m=new Moments();int[] cells=new int[81];for(int i=0;i<81;i++)cells[i]=(i%9+i/9)%4;
  long t=0;int n=0;
  for(int i=0;i<40;i++,t+=150)if(m.see(draw(cells,0,12,i),W,H,t))n++;
  ok(n==1,"still picture "+n);
  for(int turn=0;turn<5;turn++){
   for(int k=9*turn;k<9*turn+3;k++)cells[k]=(cells[k]+1)%4;
   n=0;
   for(int i=0;i<8;i++,t+=150)if(m.see(draw(cells,i%2*20,12,i),W,H,t))n++;
   ok(n==0,"moving picture");
   for(int i=0;i<12;i++,t+=150)if(m.see(draw(cells,0,12,i),W,H,t))n++;
   ok(n==1,"turn "+turn+" gave "+n);
  }
  n=0;for(int i=0;i<60;i++,t+=150)if(m.see(draw(cells,i%2*20,12,i),W,H,t))n++;
  ok(n<=2,"endless movement "+n);
  m.reset();ok(m.see(draw(cells,0,0,1),W,H,t),"reset");
  System.out.println("PASS settled pictures, noise and movement");
 }
}
