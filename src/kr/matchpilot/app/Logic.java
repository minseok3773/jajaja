package kr.matchpilot.app;
import java.util.*;
final class Logic {
 static final String[] names={"라이트볼 + 라이트볼","라이트볼 + TNT","라이트볼 + 프로펠러","라이트볼 만들기","TNT + 로켓","목표 옆 일반 매치","일반 3개 맞추기","라이트볼 + 로켓","TNT + TNT","프로펠러 + TNT","로켓 + 프로펠러","로켓 + 로켓","프로펠러 + 프로펠러","TNT 만들기","로켓 만들기","프로펠러 만들기"};
 static final String[] tags={"LL","LT","LP","5","RT","X","3","LR","TT","PT","PR","RR","PP","T","R","P"};
 // Default priority, compared with other orders in tests/PlaySim: strong combinations, pieces that
 // reach obstacles, then making power pieces, then a plain match.
 static final int[] first={0,1,7,2,3,4,8,9,10,11,12,5,13,14,15,6};
 static final String codes="rbgyvLTPRX?";
 static final String[] labels={"빨강","파랑","초록","노랑","보라","라이트볼","TNT","프로펠러","로켓","목표 장애물","제외"};
 static boolean basic(char c){return "rbgyv".indexOf(c)>=0;}
 static boolean power(char c){return "LTPR".indexOf(c)>=0;}
 static int color(float[] data){
   // Work in normalized chroma. Ignore bright reflections and dark borders.
   int[] counts=new int[5];int good=0;
   for(int n=0;n<data.length;n+=3){
    double r=data[n],g=data[n+1],b=data[n+2],hi=Math.max(r,Math.max(g,b)),lo=Math.min(r,Math.min(g,b)),q=hi-lo;
    if(hi<65||q<44||q<hi*.36)continue;
    double hue=(hi==r?(g-b)/q:hi==g?2+(b-r)/q:4+(r-g)/q)*60;
    if(hue<0)hue+=360;
    int id=hue<21||hue>337?0:hue<70?3:hue<166?2:hue<255?1:4;
    counts[id]++;good++;
   }
   for(int n=0;n<5;n++)if(counts[n]*6>=data.length&&counts[n]>=good*.77)return n;
   return -1;
 }
 static double dist(float[] a,float[] b){
  double d=0;int n=0;
  for(int i=0;i<a.length;i++){double v=a[i]-b[i];if(v!=v)continue;d+=v*v;n++;}
  return n==0?Double.MAX_VALUE:Math.sqrt(d/n);
 }
 static class Move {
  int a,b,id,rank,score;Move(int a,int b,int id,int rank,int score){this.a=a;this.b=b;this.id=id;this.rank=rank;this.score=score;}
 }
 static int at(int x,int y,int w,int h){return x>=0&&y>=0&&x<w&&y<h?y*w+x:-1;}
 static boolean is(char[] b,int w,int x,int y,char c){int p=at(x,y,w,b.length/w);return p>=0&&b[p]==c;}
 static int line(char[] b,int w,int i,int dx,int dy){int d=1;while(is(b,w,i%w+dx*d,i/w+dy*d,b[i]))d++;return d-1;}
 static String pattern(char[] b,int w,int i){
   int x=i%w,y=i/w,r=line(b,w,i,1,0)+line(b,w,i,-1,0)+1,c=line(b,w,i,0,1)+line(b,w,i,0,-1)+1;
   if(Math.max(r,c)>=5)return "5";
   if(r>=3&&c>=3)return "T";
   if(Math.max(r,c)==4)return "R";
   for(int u=-1;u<=1;u+=2)for(int v=-1;v<=1;v+=2)if(is(b,w,x+u,y,b[i])&&is(b,w,x,y+v,b[i])&&is(b,w,x+u,y+v,b[i]))return "P";
   return Math.max(r,c)==3?"3":"";
 }
 static boolean stable(char[] b,int w){
   int known=0,col=0;
   for(int i=0;i<b.length;i++){
    if(basic(b[i])){known++;col|=1<<codes.indexOf(b[i]);if(!pattern(b,w,i).isEmpty())return false;}
    if(power(b[i])||b[i]=='X')known++;
   }
   return known>=b.length*.38&&known>=8&&Integer.bitCount(col)>=3;
 }
 static int targets(char[] b,int w,int i){
   int n=0;
   for(int d=0;d<4;d++){
    int x=d==0?1:d==1?-1:0,y=d==2?1:d==3?-1:0;
    int l=line(b,w,i,x,y);
    if(l+line(b,w,i,-x,-y)<2)continue;
    for(int s=0;s<=l;s++){
     int a=i%w+x*s,t=i/w+y*s;
     if(is(b,w,a+y,t+x,'X')||is(b,w,a-y,t-x,'X'))n++;
     if(s==l&&is(b,w,a+x,t+y,'X'))n++;
    }
   }return n;
 }
 // Tinted floor cleared by the match itself: cells of the matched lines lying on it.
 static int cover(char[] b,int w,int i,boolean[] tiles){
  if(tiles==null||tiles.length!=b.length)return 0;
  int n=0;
  for(int step:new int[]{1,w}){
   int x=step==1?1:0,y=1-x,l=line(b,w,i,x,y),k=line(b,w,i,-x,-y);
   if(l+k<2)continue;
   for(int s=-k;s<=l;s++)if(s!=0&&tiles[i+s*step])n++;
  }
  return !pattern(b,w,i).isEmpty()&&tiles[i]?n+1:n;
 }
 static Move choose(char[] b,int w,int[] order,boolean[] on){return choose(b,w,order,on,null);}
 static Move choose(char[] b,int w,int[] order,boolean[] on,boolean[] tiles){
  Move best=null;
  for(int i=0;i<b.length;i++)for(int delta:new int[]{1,w}){
    int j=i+delta;if(j>=b.length||(delta==1&&j%w==0))continue;
    char x=b[i],y=b[j];String a="",z="";int near=0;
    if(power(x)&&power(y))a=x<y?""+x+y:""+y+x;
    else if(basic(x)&&basic(y)&&x!=y){
      b[i]=y;b[j]=x;a=pattern(b,w,i);z=pattern(b,w,j);
      if(!a.isEmpty())near+=targets(b,w,i)+cover(b,w,i,tiles);if(!z.isEmpty())near+=targets(b,w,j)+cover(b,w,j,tiles);
      b[i]=x;b[j]=y;
    }else continue;
    if(a.isEmpty()&&z.isEmpty())continue;
    for(int k=0;k<order.length;k++){
      int id=order[k];if(!on[id])continue;String key=tags[id];
      if(key.equals("3")&&(!a.isEmpty()&&!a.equals("3")||!z.isEmpty()&&!z.equals("3")))continue;
      if(key.equals(a)||key.equals(z)||id==5&&near>0){
        int score=near*3+(!a.isEmpty()&&!z.isEmpty()?1:0);
        if(best==null||k<best.rank||k==best.rank&&score>best.score)best=new Move(i,j,id,k,score);
        break;
      }
    }
  }
  return best;
 }
 static int nextCost(int value){return value==0?900:value==900?1900:0;}
}
