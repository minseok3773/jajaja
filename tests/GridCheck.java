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
  pitch();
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
  Locator.Grid kept=t.lock;
  for(int i=0;i<2;i++)check(!t.see(null)&&t.hold&&t.lock==kept);
  check(!t.see(null)&&!t.hold&&t.lock==null);
  // Fewer visible lines on the same cells keep the grid. More lines need three frames.
  Locator.Grid wide=make(9,9,18,115,40,44),low=make(9,7,18,115,40,44),other=make(9,9,30,130,40,44);
  check(wide.contains(low)&&!low.contains(wide)&&!wide.aligned(other));
  t.reset();for(int i=0;i<3;i++)t.see(wide);check(t.lock==wide);
  for(int i=0;i<9;i++)check(t.see(low)&&t.lock==wide);
  char[] laid=low.placed(wide);check(laid.length==81&&laid[0]==low.base[0]&&laid[62]==low.base[62]&&laid[63]=='?');
  check(!t.see(other)&&t.lock==null);
  t.reset();for(int i=0;i<3;i++)t.see(low);
  check(t.see(wide)&&t.see(wide)&&t.lock==low&&!t.see(wide)&&t.see(wide)&&t.lock==wide);
  for(int w=4;w<=14;w++)for(int h=4;h<=14;h++)make(w,h,8,75,Math.min(380/w,625/h),Math.min(420/w,700/h));
  // A narrow line of striped power pieces belongs to the board when its cells show the tile colour.
  for(int side=0;side<2;side++){
   Arrays.fill(p,0x553020);
   for(int i=0;i<63;i++){
    int row=i/9,col=i%9,x=4+col*43,y=300+row*48;boolean power=row==(side==0?0:6);
    if(power&&(col<2||col>6))continue;
    for(int j=y;j<y+48;j++)Arrays.fill(p,j*396+x,j*396+x+43,0x94a7d9);
    for(int j=y+7;j<y+41;j++)for(int k=x+6;k<x+37;k++)p[j*396+k]=!power?colors[(row+col)%4]:(k/3)%2==0?0xf0c030:0x303878;
   }
   Locator.Grid g=loc.locate(p);
   check(g!=null&&g.cols==9&&g.rows==7&&Math.abs(g.top*792-300)<1&&Math.abs(g.left*396-4)<1);
   for(int i=0;i<9;i++)check(g.base[(side==0?0:54)+i]=='?');
  }
  // One known piece (a log here) is enough to keep the next line of the board.
  make(7,7,45,350,42,48);
  float[] log=null;for(Shapes.Shape s:Shapes.ready.list)if(s.kind=='X')log=s.data;
  for(int j=-24;j<24;j++)for(int k=-21;k<21;k++){
   int yy=Math.max(0,Math.min(6,Math.round(j/48f/.103f)+3)),xx=Math.max(0,Math.min(6,Math.round(k/42f/.103f)+3)),n=(yy*7+xx)*3;
   p[(350+7*48+24+j)*396+45+21+k]=log[n]!=log[n]?0x905030:(int)log[n]<<16|(int)log[n+1]<<8|(int)log[n+2];
  }
  Locator.Grid more=loc.locate(p);check(more!=null&&more.cols==7&&more.rows==8);
  Arrays.fill(p,0xd72531);check(loc.locate(p)==null);
  Random r=new Random(2);
  for(int i=0;i<p.length;i++)p[i]=r.nextInt();check(loc.locate(p)==null);
  System.out.println("PASS 121 grid shapes, shift, zoom, three-frame lock, mapping, blank and noisy frames");
 }
 // Pieces drawn high in their cell must not stretch the grid.
 static void pitch(){
  ArrayList<Locator.Dot> on=new ArrayList<>();
  for(int r=0;r<11;r++)for(int c=3;c<9;c++){
   boolean sack=r>2;if(sack&&(c>3&&c<8||r!=3&&r!=5&&r!=8&&r!=10))continue;
   on.add(new Locator.Dot(26+c*43f,202+r*48.4f-(sack?6:0),36,sack?34:39,sack?2:1+(r+c)%2*3));
  }
  float[] v=Locator.fit(on,202,48.4f,false,true),u=Locator.fit(on,26,43,true,true);
  if(Math.abs(v[1]-48.4)>.05||Math.abs(v[0]-202)>.5||Math.abs(u[1]-43)>.05)throw new AssertionError("pitch "+v[0]+" "+v[1]+" "+u[1]);
 }
}
