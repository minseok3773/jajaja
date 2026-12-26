package kr.matchpilot.app;
import java.util.*;

// Pixel measurements are made on the downsampled stream, before drawing any UI overlays.
final class Locator {
 final int w,h;
 final byte[] mask;
 final int[] q;
 final ArrayList<Dot> dots=new ArrayList<>();
 Locator(int w,int h){this.w=w;this.h=h;mask=new byte[w*h];q=new int[w*h];}
 static final class Dot {
  final float x,y,dx,dy; final int hue;
  Dot(float x,float y,float dx,float dy,int hue){this.x=x;this.y=y;this.dx=dx;this.dy=dy;this.hue=hue;}
 }
 static int code(int p){
  int r=(p>>16)&255,g=(p>>8)&255,b=p&255;
  if(r>132&&g*100<r*53&&b*100<r*64)return 1;
  if(b>137&&b-r>86&&b-g>45&&g>=43&&r<112)return 2;
  if(g>123&&g-r>45&&g-b>38)return 3;
  if(r>175&&g>118&&g*10>r*6&&r-b>95&&g-b>55&&r>=g-12)return 4;
  if(b>140&&r>90&&r-g>44&&b-g>58)return 5;
  return 0;
 }
 int offer(int n,byte c,int i){if(mask[n]==c){mask[n]=0;q[i++]=n;}return i;}
 void blobs(int[] p){
  dots.clear();
  int limit=w*h;
  for(int i=0;i<limit;i++)mask[i]=(byte)code(p[i]);
  for(int i=0;i<limit;i++){
   byte c=mask[i];if(c==0)continue;
   q[0]=i;mask[i]=0;
   int lo=i%w,hi=lo,top=i/w,end=top,n=1;
   for(int j=0;j<n;j++){
    int id=q[j],x=id%w,y=id/w;
    lo=Math.min(x,lo);hi=Math.max(hi,x);end=Math.max(end,y);
    if(x>0)n=offer(id-1,c,n);if(x+1<w)n=offer(id+1,c,n);
    if(y>0)n=offer(id-w,c,n);if(y+1<h)n=offer(id+w,c,n);
   }
   int bw=hi-lo+1,bh=end-top+1;
   if(bw<12||bh<12||bw>w*.26f||bh>h*.20f||bw<bh*.50||bh<bw*.58||n<bw*bh*.40||n<95)continue;
   int core=0,valid=0;
   for(int y=top+bh/5;y<=end-bh/5;y+=2)for(int x=lo+bw/5;x<=hi-bw/5;x+=2){
    core++;if(code(p[y*w+x])==c)valid++;
   }
   if(c==1&&valid<core*.51||valid<core*.34)continue;
   if(dots.size()<250)dots.add(new Dot((lo+hi+1)*.5f,(top+end+1)*.5f,bw,bh,c));
  }
 }
 static final class Grid {
  final float left,top,dx,dy;
  final int cols,rows;
  final char[] base;
  Grid(float l,float t,float u,float v,int c,int r){
   left=l;top=t;dx=u;dy=v;cols=c;rows=r;
   base=new char[c*r];Arrays.fill(base,'?');
  }
  float right(){return left+dx*cols;}
  float bottom(){return top+dy*rows;}
  float x(int i){return left+(i%cols+.5f)*dx;}
  float y(int i){return top+(i/cols+.5f)*dy;}
  int[] anchors(){
   int a=0,b=base.length-1,score=-1;
   for(int i=0;i<base.length;i++)if(base[i]!='?')
    for(int j=i+1;j<base.length;j++)if(base[j]!='?'){
     int w=j%cols-i%cols,h=j/cols-i/cols;
     if(w>=cols/2&&h>=rows/2&&w*h>score){score=w*h;a=i;b=j;}
    }
   return new int[]{a,b};
  }
  static boolean whole(float n){return Math.abs(n-Math.round(n))<.14f;}
  // Same cells on the screen; only the number of visible lines may differ.
  boolean aligned(Grid g){
   return g!=null&&whole((left-g.left)/dx)&&whole((top-g.top)/dy)&&whole((right()-g.right())/dx)&&whole((bottom()-g.bottom())/dy)
    &&Math.abs(dx-g.dx)<dx*.03f&&Math.abs(dy-g.dy)<dy*.03f;
  }
  boolean contains(Grid g){
   return aligned(g)&&g.left>left-dx*.2f&&g.top>top-dy*.2f&&g.right()<right()+dx*.2f&&g.bottom()<bottom()+dy*.2f;
  }
  // This grid's letters written into the cells of another aligned grid.
  char[] placed(Grid g){
   char[] out=new char[g.base.length];Arrays.fill(out,'?');
   int x=Math.round((left-g.left)/dx),y=Math.round((top-g.top)/dy);
   for(int i=0;i<base.length;i++){
    int c=i%cols+x,r=i/cols+y;if(c>=0&&r>=0&&c<g.cols&&r<g.rows)out[r*g.cols+c]=base[i];
   }
   return out;
  }
  boolean same(Grid g){
   return g!=null&&g.cols==cols&&g.rows==rows&&Math.abs(left-g.left)<dx*.14&&Math.abs(top-g.top)<dy*.14
    &&Math.abs(right()-g.right())<dx*.14&&Math.abs(bottom()-g.bottom())<dy*.14;
  }
 }
 static final class Tracker {
  Grid lock,candidate;int ticks,miss,grow;boolean hold;
  void reset(){candidate=lock=null;ticks=miss=grow=0;hold=false;}
  // hold: one or two frames could not be read. Keep the grid but do not treat the frame as fresh.
  boolean see(Grid g){
   hold=false;
   if(g==null){
    if(lock!=null&&++miss<3){hold=true;return false;}
    reset();return false;
   }
   miss=0;
   if(g.same(lock)){grow=0;return true;}
   if(lock!=null&&lock.contains(g))return true;
   if(lock!=null&&g.contains(lock)&&++grow<3)return true;
   if(grow>=3){grow=0;lock=null;candidate=g;ticks=2;return false;}
   grow=0;
   lock=null;
   if(!g.same(candidate)){candidate=g;ticks=1;return false;}
   if(++ticks>=3){lock=g;candidate=null;ticks=0;return true;}
   return false;
  }
 }
 // Two independent pitch votes allow for letterboxing and nonuniform downsampling.
 float pitch(boolean horizontal){
  int[] count=new int[145];
  for(int i=0;i<dots.size();i++){
   Dot a=dots.get(i);
   for(int j=0;j<i;j++){
    Dot b=dots.get(j);float x=Math.abs(a.x-b.x),y=Math.abs(a.y-b.y);
    float gap=horizontal?x:y,drift=horizontal?y:x;
    if(gap<17||gap>135||drift>gap*.135f)continue;
    float u=horizontal?a.dx:a.dy,v=horizontal?b.dx:b.dy;
    if(Math.min(u,v)<gap*.57f||Math.max(u,v)>gap*1.03f)continue;
    count[Math.round(gap)]++;
   }
  }
  int best=0;float step=0;
  for(int i=17;i<=135;i++){
   int pad=Math.max(2,i/16);int n=0,sum=0;
   for(int k=i-pad;k<=i+pad;k++){n+=count[k];sum+=count[k]*k;}
   if(n>best){best=n;step=sum/(float)n;}
  }
  return best>=3?step:0;
 }
 static boolean size(Dot d,float u,float v){return d.dx>=u*.54&&d.dy>=v*.54&&d.dx<=u*1.04&&d.dy<=v*1.04;}
 static int index(float x,float origin,float pitch){return Math.round((x-origin)/pitch);}
 static boolean aligns(Dot d,float x,float y,float u,float v){
  float fx=(d.x-x)/u,fy=(d.y-y)/v;
  return Math.abs(fx-Math.round(fx))<.145&&Math.abs(fy-Math.round(fy))<.145;
 }
 static int gap(int a,int b){
  return Math.max(Math.abs((a>>16&255)-(b>>16&255)),Math.max(Math.abs((a>>8&255)-(b>>8&255)),Math.abs((a&255)-(b&255))));
 }
 int pixel(int[] p,float x,float y){
  int i=(int)x,j=(int)y;return x<0||y<0||i>=w||j>=h?-1:p[j*w+i]&0xffffff;
 }
 // A board cell shows the tile colour in its corners and something else inside.
 boolean tile(int[] p,float x,float y,float u,float v,int floor){
  int n=0;
  for(int k=0;k<4;k++){int c=pixel(p,x+u*(k%2==0?-.43f:.43f),y+v*(k<2?-.43f:.43f));if(c>=0&&gap(c,floor)<30)n++;}
  if(n<4)return false;
  n=0;
  for(int j=-1;j<=1;j++)for(int i=-1;i<=1;i++){int c=pixel(p,x+u*i*.15f,y+v*j*.15f);if(c>=0&&gap(c,floor)>60)n++;}
  return n>=5;
 }
 // Same 7x7 points as Eye.read.
 float[] cell(int[] p,float x,float y,float u,float v){
  float[] f=new float[Shapes.SIZE];int n=0;
  for(int j=-3;j<=3;j++)for(int i=-3;i<=3;i++){
   int c=pixel(p,x+i*.103f*u,y+j*.103f*v);
   f[n++]=c>>16&255;f[n++]=c>>8&255;f[n++]=c&255;
  }
  return f;
 }
 int floor(int[] p,ArrayList<Dot> good,float x,float y,float u,float v){
  int[][] c=new int[3][good.size()*4];int n=0;
  for(Dot d:good)if(aligns(d,x,y,u,v)){
   float cx=x+index(d.x,x,u)*u,cy=y+index(d.y,y,v)*v;
   for(int k=0;k<4;k++){
    int q=pixel(p,cx+u*(k%2==0?-.43f:.43f),cy+v*(k<2?-.43f:.43f));if(q<0)continue;
    for(int z=0;z<3;z++)c[z][n]=q>>(16-8*z)&255;n++;
   }
  }
  int out=0;for(int z=0;z<3;z++){Arrays.sort(c[z],0,n);out=out<<8|c[z][n/2];}
  return out;
 }
 // Lines made mostly of power pieces have too few plain blocks to be counted by colour alone.
 int[] extend(int[] p,float x,float y,float u,float v,int floor,int l,int r,int t,int b){
  for(boolean grown=true;grown;){
   grown=false;
   for(int side=0;side<4;side++){
    boolean row=side<2;if((row?b-t:r-l)+1>=14)continue;
    int line=side==0?t-1:side==1?b+1:side==2?l-1:r+1,n=0;boolean seen=false;
    for(int k=row?l:t;k<=(row?r:b);k++)
    {
     float cx=x+((row?k:line)-64)*u,cy=y+((row?line:k)-64)*v;
     if(tile(p,cx,cy,u,v,floor))n++;
     if(cx>u*.35f&&cy>v*.35f&&cx<w-u*.35f&&cy<h-v*.35f&&"?\0rbgyv".indexOf(Shapes.known(cell(p,cx,cy,u,v),45))<0)seen=true;
    }
    if(n<2&&!seen)continue;
    if(side==0)t--;else if(side==1)b++;else if(side==2)l--;else r++;
    grown=true;
   }
  }
  return new int[]{l,r,t,b};
 }
 // Some pieces sit high or low in their cell. Each picture group keeps its own offset and all share one pitch,
 // so such pieces cannot stretch the grid. Returns the origin and the pitch.
 static float[] fit(ArrayList<Dot> on,int[] group,float o,float p,boolean wide,boolean trim){
  double[] mid=new double[11];
  for(int c=1;c<=10;c++)mid[c]=offset(on,group,o,p,wide,c);
  double top=0,low=0;
  for(int c=1;c<=10;c++){
   double n=0,si=0,sz=0,ii=0,iz=0;
   for(int k=0;k<group.length;k++)if(group[k]==c){
    Dot d=on.get(k);
    float z=wide?d.x:d.y;int i=index(z,o,p);
    if(trim&&Math.abs(z-i*p-mid[c])>p*.06)continue;
    n++;si+=i;sz+=z;ii+=i*i;iz+=i*(double)z;
   }
   if(n>1){top+=iz-si*sz/n;low+=ii-si*si/n;}
  }
  if(low<1)return null;
  float pitch=(float)(top/low);
  return new float[]{(float)offset(on,group,o,p,pitch,wide),pitch};
 }
 private static double offset(ArrayList<Dot> on,int[] group,float o,float p,boolean wide,int c){
  double[] a=new double[on.size()];int n=0;
  for(int k=0;k<group.length;k++)if(group[k]==c){Dot d=on.get(k);float z=wide?d.x:d.y;a[n++]=z-index(z,o,p)*p;}
  if(n==0)return 0;Arrays.sort(a,0,n);return a[n/2];
 }
 private static double offset(ArrayList<Dot> on,int[] group,float o,float p,float pitch,boolean wide){
  double[] a=new double[on.size()];int n=0;
  int real=0;for(int g:group)if(g>5)real++;
  for(int k=0;k<group.length;k++){if(real>=5&&group[k]<=5)continue;Dot d=on.get(k);float z=wide?d.x:d.y;a[n++]=z-index(z,o,p)*pitch;}
  Arrays.sort(a,0,n);return a[n/2];
 }
 Grid locate(int[] pixels){
  blobs(pixels);
  if(dots.size()<9||dots.size()>235)return null;
  float u=pitch(true),v=pitch(false);
  if(u<=0||v<=0||u/v<.58||u/v>1.40)return null;
  ArrayList<Dot> good=new ArrayList<>();
  for(Dot d:dots)if(size(d,u,v))good.add(d);
  int hits=0;Dot anchor=null;
  for(Dot a:good){
   int n=0;for(Dot d:good)if(aligns(d,a.x,a.y,u,v))n++;
   if(n>hits){hits=n;anchor=a;}
  }
  if(hits<9)return null;
  float x=anchor.x,y=anchor.y;
  for(int step=0;step<3;step++){
   ArrayList<Dot> on=new ArrayList<>();for(Dot d:good)if(aligns(d,x,y,u,v))on.add(d);
   if(on.size()<9)return null;
   int[] group=new int[on.size()];
   for(int i=0;i<group.length;i++){
    Dot d=on.get(i);boolean real=Shapes.block(cell(pixels,x+index(d.x,x,u)*u,y+index(d.y,y,v)*v,u,v)," rbgyv".charAt(d.hue));
    group[i]=d.hue+(real?5:0);
   }
   float[] a=fit(on,group,x,u,true,step>0),b=fit(on,group,y,v,false,step>0);
   if(a==null||b==null)return null;
   x=a[0];u=a[1];y=b[0];v=b[1];
  }
  int[] nx=new int[129],ny=new int[129];
  for(Dot d:good)if(aligns(d,x,y,u,v)){
   nx[64+index(d.x,x,u)]++;ny[64+index(d.y,y,v)]++;
  }
  int l=129,r=-1,t=129,b=-1;
  for(int i=0;i<129;i++){
   if(nx[i]>=2){l=Math.min(l,i);r=Math.max(r,i);}
   if(ny[i]>=2){t=Math.min(t,i);b=Math.max(b,i);}
  }
  if(r-l<3||b-t<3)return null;
  int[] edge=extend(pixels,x,y,u,v,floor(pixels,good,x,y,u,v),l,r,t,b);
  l=edge[0];r=edge[1];t=edge[2];b=edge[3];
  int cols=r-l+1,rows=b-t+1;
  if(cols<4||rows<4||cols>14||rows>14)return null;
  float left=x+(l-64.5f)*u,top=y+(t-64.5f)*v;
  if(left<-u*.16||top<-v*.16||left+cols*u>w+u*.16||top+rows*v>h+v*.16)return null;
  Grid g=new Grid(left/w,top/h,u/w,v/h,cols,rows);
  int filled=0,colors=0;
  for(Dot d:good)if(aligns(d,x,y,u,v)){
   int i=64+index(d.x,x,u)-l,j=64+index(d.y,y,v)-t;
   if(i<0||j<0||i>=cols||j>=rows)continue;
   if(g.base[j*cols+i]=='?')filled++;
   g.base[j*cols+i]=" rbgyv".charAt(d.hue);colors|=1<<d.hue;
  }
  if(filled<9||Integer.bitCount(colors)<3)return null;
  boolean clean=filled>=14&&filled>=good.size()*.8f; // a large and clean lattice needs no further proof
  boolean[] open=new boolean[g.base.length];
  for(int i=0;i<open.length;i++)if(g.base[i]=='?'){
   float[] f=cell(pixels,x+(l-64+i%cols)*u,y+(t-64+i/cols)*v,u,v);char k=Shapes.known(f);
   if(k!=0&&k!='?'&&!Logic.basic(k))filled++;
   else open[i]=k!='X';
  }
  if(!clean&&filled<cols*rows*.30)return null;
  // Whatever is unknown inside the golden frame is taken as an obstacle. An empty floor cell is not.
  boolean[] out=outside(pixels,g,open);
  for(int i=0;i<open.length;i++)if(open[i]&&!out[i]&&grain(cell(pixels,x+(l-64+i%cols)*u,y+(t-64+i/cols)*v,u,v))>=8)g.base[i]='X';
  return g;
 }
 static double grain(float[] f){
  double sum=0,square=0;int n=f.length/3;
  for(int i=0;i<f.length;i+=3){double z=(f[i]+f[i+1]+f[i+2])/3;sum+=z;square+=z*z;}
  return Math.sqrt(Math.max(0,square/n-sum/n*(sum/n)));
 }
 // The frame follows the outline of the board, so walk in from the rectangle's edge until it is met.
 boolean[] outside(int[] p,Grid g,boolean[] open){
  boolean[] out=new boolean[open.length];int[] list=new int[open.length];int n=0;
  for(int i=0;i<open.length;i++){
   if(!open[i])continue;
   int c=i%g.cols,r=i/g.cols;
   if(c==0&&!frame(p,g,c,r,0)||c==g.cols-1&&!frame(p,g,c,r,1)||r==0&&!frame(p,g,c,r,2)||r==g.rows-1&&!frame(p,g,c,r,3)){out[i]=true;list[n++]=i;}
  }
  for(int k=0;k<n;k++)for(int d=0;d<4;d++){
   int c=list[k]%g.cols,r=list[k]/g.cols,a=c+(d==0?-1:d==1?1:0),b=r+(d==2?-1:d==3?1:0);
   if(a<0||b<0||a>=g.cols||b>=g.rows)continue;
   int i=b*g.cols+a;if(!open[i]||out[i]||frame(p,g,c,r,d))continue;
   out[i]=true;list[n++]=i;
  }
  return out;
 }
 // Sides: left, right, top, bottom.
 boolean frame(int[] p,Grid g,int c,int r,int side){
  float u=g.dx*w,v=g.dy*h,x=g.left*w+(c+(side==1?1:0))*u,y=g.top*h+(r+(side==3?1:0))*v;int hit=0;
  for(int k=0;k<9;k++){
   float s=.14f+k*.09f;
   for(int e=-6;e<=6;e++){
    int q=side<2?pixel(p,x+e,y+s*v):pixel(p,x+s*u,y+e);
    if(q>=0&&(q>>16)>185&&(q>>8&255)>120&&(q>>16)-(q&255)>95&&(q>>16)>=(q>>8&255)){hit++;break;}
   }
  }
  return hit>=7;
 }
 // Light blue or blue floor seen at the four corners of a cell. The ordinary floor is 147,167,217 on
 // every received board and the tinted one about 170,212,240, so green stands far above red there.
 static boolean tile(int[] red,int[] green,int[] blue){
  int r=middle(red),g=middle(green),b=middle(blue);
  return b>=130&&b>=g&&g-r>=33;
 }
 private static int middle(int[] v){int[] a=v.clone();Arrays.sort(a);return (a[1]+a[2])/2;}
 boolean[] tiles(int[] p,float left,float top,float width,float height,int cols,int rows){
  boolean[] out=new boolean[cols*rows];
  for(int i=0;i<out.length;i++){
   int[] r=new int[4],g=new int[4],b=new int[4];
   for(int k=0;k<4;k++){
    float x=(left+(i%cols+.5f+(k%2==0?-.42f:.42f))*width/cols)*w,y=(top+(i/cols+.5f+(k<2?-.42f:.42f))*height/rows)*h;
    int c=p[Math.max(0,Math.min(h-1,(int)y))*w+Math.max(0,Math.min(w-1,(int)x))];
    r[k]=c>>16&255;g[k]=c>>8&255;b[k]=c&255;
   }
   out[i]=tile(r,g,b);
  }
  return out;
 }
 static int map(float relative,float lo,float hi,int low,int high){
  return Math.round(low+(high-low)*(relative-lo)/(hi-lo));
 }
}
