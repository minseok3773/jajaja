package kr.matchpilot.app;
import java.util.*;
class GridCheck{
 static int[] p=new int[396*792];
 static Locator loc=new Locator(396,792);
 static int[] colors={0xd72531,0x176be5,0x2bbe52,0xfbc629};
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static Locator.Grid make(int cols,int rows,int x,int y,int u,int v){
  Arrays.fill(p,0x333333);
  for(int i=0;i<cols*rows;i++){
   int cx=x+i%cols*u+u/2,cy=y+i/cols*v+v/2;
   for(int r=cy-v*38/100;r<cy+v*38/100;r++)
    Arrays.fill(p,r*396+cx-u*38/100,r*396+cx+u*38/100,colors[(i%cols+i/cols)%4]);
  }
  Locator.Grid g=loc.locate(p);
  if(g==null||g.cols!=cols||g.rows!=rows)throw new AssertionError(cols+"x"+rows);
  check(Math.abs(g.left*396-x)<1&&Math.abs(g.top*792-y)<1);
  check(Math.abs(g.dx*396-u)<.1&&Math.abs(g.dy*792-v)<.1);
  for(int i=0;i<g.base.length;i++)check(g.base[i]=="rbgy".charAt((i%cols+i/cols)%4));
  return g;
 }
 public static void main(String[] args){
  check(loc.locate(p)==null);
  Locator.Grid a=make(7,7,45,350,42,48), b=make(7,7,16,120,42,48),c=make(7,7,29,48,32,36);
  Locator.Tracker t=new Locator.Tracker();
  for(Locator.Grid g:new Locator.Grid[]{a,b,c,make(9,9,18,115,40,44),make(6,10,54,80,46,54)}){
   check(!t.see(g)&&t.lock==null&&!t.see(g)&&t.see(g)&&t.lock==g);
   check(t.see(g));
   for(int i=0;i<g.base.length;i++){
    int px=Locator.map(g.x(i),a.x(0),a.x(48),66,318);
    int py=Locator.map(g.y(i),a.y(0),a.y(48),374,662);
    check(px==Math.round(g.x(i)*396)&&py==Math.round(g.y(i)*792));
   }
  }
  check(!t.see(null)&&t.lock==null);
  for(int w=4;w<=14;w++)for(int h=4;h<=14;h++)make(w,h,8,75,Math.min(380/w,625/h),Math.min(420/w,700/h));
  Arrays.fill(p,0xd72531);check(loc.locate(p)==null);
  Random r=new Random(2);
  for(int i=0;i<p.length;i++)p[i]=r.nextInt();check(loc.locate(p)==null);
  System.out.println("PASS 121 grid shapes, shift, zoom, three-frame lock, mapping, blank and noisy frames");
 }
}
