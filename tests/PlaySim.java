package kr.matchpilot.app;
import java.util.*;
// Simplified game used only to compare rule orders. It is not the real game: levels are random,
// blocks fall past obstacles, and blast sizes follow the user's description or an estimate.
class PlaySim{
 static final int LIMIT=60;
 final Random r;final int w,h,colors;final char[] b;final int[] hp;final boolean[] across;int left;
 PlaySim(long seed,boolean hard){
  r=new Random(seed);w=7+r.nextInt(3);h=7+r.nextInt(3);colors=4+r.nextInt(2);
  b=new char[w*h];hp=new int[b.length];across=new boolean[b.length];
  int clusters=(hard?4:2)+r.nextInt(3);
  for(int c=0;c<clusters;c++){int x=r.nextInt(w-2),y=r.nextInt(h-2),life=1+r.nextInt(hard?3:2);
   for(int i=0;i<3;i++)for(int j=0;j<2;j++){int p=(y+j)*w+x+i;if(hp[p]==0){hp[p]=life;left++;}}}
  for(int i=0;i<b.length;i++)if(hp[i]>0)b[i]='X';
   else do b[i]=color();while(!Logic.pattern(b,w,i).isEmpty());
 }
 char color(){return "rbgyv".charAt(r.nextInt(colors));}
 void harm(int i){if(hp[i]>0&&--hp[i]==0){b[i]='?';left--;}}
 final ArrayDeque<int[]> fire=new ArrayDeque<>();
 void hit(int i){
  if(b[i]=='X'){harm(i);return;}
  char k=b[i];b[i]='?';
  if(Logic.power(k))fire.add(new int[]{i,k,across[i]?1:0});
 }
 void area(int i,int d){int x=i%w,y=i/w;for(int v=y-d;v<=y+d;v++)for(int u=x-d;u<=x+d;u++){int p=Logic.at(u,v,w,h);if(p>=0)hit(p);}}
 void row(int y){if(y>=0&&y<h)for(int x=0;x<w;x++)hit(y*w+x);}
 void col(int x){if(x>=0&&x<w)for(int y=0;y<h;y++)hit(y*w+x);}
 int target(){ArrayList<Integer> l=new ArrayList<>();for(int i=0;i<b.length;i++)if(hp[i]>0)l.add(i);return l.isEmpty()?r.nextInt(b.length):l.get(r.nextInt(l.size()));}
 void cross(int i){for(int[] d:new int[][]{{0,0},{1,0},{-1,0},{0,1},{0,-1}}){int p=Logic.at(i%w+d[0],i/w+d[1],w,h);if(p>=0)hit(p);}}
 char common(){int[] n=new int[128];char best='r';for(char c:b)if(Logic.basic(c)&&++n[c]>n[best])best=c;return best;}
 void blast(int i,char k,boolean a){
  if(k=='R'){if(a)row(i/w);else col(i%w);}
  if(k=='T')area(i,2);
  if(k=='P'){cross(i);hit(target());}
  if(k=='L'){char c=common();for(int p=0;p<b.length;p++)if(b[p]==c)hit(p);}
 }
 void burn(){while(!fire.isEmpty()){int[] f=fire.poll();blast(f[0],(char)f[1],f[2]==1);}}
 void combo(int i,int j){
  char x=b[i],y=b[j];b[i]=b[j]='?';String s=x<y?""+x+y:""+y+x;int c=j;
  if(s.equals("LL"))for(int p=0;p<b.length;p++)hit(p);
  else if(s.indexOf('L')>=0){char k=s.replace("L","").charAt(0),t=common();for(int p=0;p<b.length;p++)if(b[p]==t){b[p]=k;across[p]=r.nextBoolean();}
   for(int p=0;p<b.length;p++)if(b[p]==k)hit(p);}
  else if(s.equals("RT"))for(int d=-1;d<=1;d++){row(c/w+d);col(c%w+d);}
  else if(s.equals("TT"))area(c,4);
  else if(s.equals("RR")){row(c/w);col(c%w);}
  else if(s.equals("PP")){cross(c);for(int n=0;n<3;n++)hit(target());}
  else{cross(c);int t=target();if(s.equals("PT"))area(t,2);else if(r.nextBoolean())row(t/w);else col(t%w);}
  burn();
 }
 void fall(){
  for(int x=0;x<w;x++){int to=h-1;
   for(int y=h-1;y>=0;y--){int p=y*w+x;if(hp[p]>0||b[p]=='?')continue;
    while(hp[to*w+x]>0)to--;
    int q=to*w+x;if(q!=p){b[q]=b[p];across[q]=across[p];b[p]='?';}to--;}
   for(int y=0;y<h;y++){int p=y*w+x;if(b[p]=='?')b[p]=color();}}
 }
 boolean match(int i,int j){
  String[] kind=new String[b.length];boolean any=false;
  for(int p=0;p<b.length;p++)if(Logic.basic(b[p])){kind[p]=Logic.pattern(b,w,p);if(!kind[p].isEmpty())any=true;}
  if(!any)return false;
  boolean[] seen=new boolean[b.length];char[] make=new char[b.length];ArrayList<Integer> clear=new ArrayList<>();Set<Integer> hurt=new TreeSet<>();
  for(int s=0;s<b.length;s++){if(kind[s]==null||kind[s].isEmpty()||seen[s])continue;
   ArrayList<Integer> g=new ArrayList<>();g.add(s);seen[s]=true;
   for(int n=0;n<g.size();n++){int p=g.get(n);
    for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){int q=Logic.at(p%w+d[0],p/w+d[1],w,h);if(q<0)continue;
     if(hp[q]>0)hurt.add(q);
     if(!seen[q]&&b[q]==b[s]&&kind[q]!=null&&!kind[q].isEmpty()){seen[q]=true;g.add(q);}}}
   int at=-1,rank=0;String order="3PRT5";
   for(int p:g){int z=order.indexOf(kind[p])*2+(p==i||p==j?1:0);if(z>=2&&z>rank){rank=z;at=p;}}
   if(at>=0){make[at]=" PRTL".charAt(rank/2);across[at]=Logic.line(b,w,at,1,0)+Logic.line(b,w,at,-1,0)<3;}
   clear.addAll(g);}
  for(int p:clear)b[p]='?';for(int p:hurt)harm(p);for(int p:clear)if(make[p]!=0)b[p]=make[p];
  return true;
 }
 void settle(int i,int j){while(match(i,j)){fall();i=j=-1;}}
 int damage(int i){ // obstacles hit by using one power piece alone
  int n=0;char k=b[i];
  if(k=='P'){n=1;for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){int p=Logic.at(i%w+d[0],i/w+d[1],w,h);if(p>=0&&hp[p]>0)n++;}}
  else for(int p=0;p<b.length;p++)if(hp[p]>0&&(k=='T'?Math.abs(p%w-i%w)<=2&&Math.abs(p/w-i/w)<=2:k=='R'&&(across[i]?p/w==i/w:p%w==i%w)))n++;
  return n;
 }
 int reach(Logic.Move m){ // obstacles near a combination
  char x=b[m.a],y=b[m.b];String s=x<y?""+x+y:""+y+x;if(s.indexOf('L')>=0||s.indexOf('P')>=0)return 9;
  int n=0,cx=m.b%w,cy=m.b/w;for(int p=0;p<b.length;p++)if(hp[p]>0){int u=Math.abs(p%w-cx),v=Math.abs(p/w-cy);
   if(s.equals("RT")?u<=1||v<=1:s.equals("RR")?u==0||v==0:u<=4&&v<=4)n++;}return n;
 }
 static int id(String t){return Arrays.asList(Logic.tags).indexOf(t);}
 static final class Plan{final String name;final int[] order=new int[16];final boolean[] on=new boolean[16];int alone,hold;
  Plan(String name,String tags,int alone,int hold){this.name=name;this.alone=alone;this.hold=hold;int n=0;for(String t:tags.split(" ")){order[n]=id(t);on[order[n++]]=true;}
   for(int i=0;i<16;i++)if(!on[i])order[n++]=i;}}
 // Moves used, or a negative value: -1 out of moves, -2 no rule applied.
 int play(Plan p){
  for(int t=1;t<=LIMIT;t++){
   int solo=-1,most=0;if(p.alone>0)for(int i=0;i<b.length;i++)if(Logic.power(b[i])&&b[i]!='L'){int d=damage(i);if(d>most){most=d;solo=i;}}
   boolean[] on=p.on.clone();Logic.Move m;
   while(true){m=Logic.choose(b,w,p.order,on);if(m==null||p.hold==0||!Logic.power(b[m.a])||reach(m)>=p.hold)break;on[m.id]=false;}
   if(m==null&&p.hold>0)m=Logic.choose(b,w,p.order,p.on);
   boolean combo=m!=null&&Logic.power(b[m.a]);
   if(solo>=0&&!combo&&(most>=p.alone||m==null)){hit(solo);burn();fall();settle(-1,-1);}
   else if(m==null)return -2;
   else if(combo){combo(m.a,m.b);fall();settle(-1,-1);}
   else{char x=b[m.a];b[m.a]=b[m.b];b[m.b]=x;if(!match(m.a,m.b))throw new AssertionError("no match");fall();settle(-1,-1);}
   if(left==0)return t;
  }return -1;
 }
 public static void main(String[] a){
  int games=a.length>0?Integer.parseInt(a[0]):4000;long base=a.length>1?Long.parseLong(a[1]):1;boolean hard=a.length>2&&a[2].equals("hard");
  String mine="LL LT LR LP 5 X RT TT T R P PT PR RR PP 3";
  String all="LL LT LR LP 5 RT TT PT PR RR PP X T R P 3";
  String make="LL LT LR LP 5 T RT TT PT PR RR PP R P X 3";
  Plan[] plans={new Plan("현재 기본","LL LT LP 5 RT X 3",0,0),new Plan("제안",mine,0,0),new Plan("제안+아끼기",mine,0,1),
   new Plan("조합 먼저",all,0,0),new Plan("조합 먼저+아끼기1",all,0,1),new Plan("조합 먼저+아끼기3",all,0,3),new Plan("만들기 먼저",make,0,0),new Plan("만들기 먼저+아끼기1",make,0,1),
   new Plan("조합+단독1",all,1,1),new Plan("조합+단독2",all,2,1),new Plan("조합+단독3",all,3,1),new Plan("조합+단독4",all,4,1),new Plan("만들기+단독2",make,2,1),new Plan("만들기+단독3",make,3,1),new Plan("만들기+단독4",make,4,1),new Plan("제안+단독3",mine,3,1)};
  System.out.printf("%d games, limit %d%n",games,LIMIT);
  for(Plan p:plans){int stuck=0,w20=0,w25=0,w30=0;double sum=0;
   for(int g=0;g<games;g++){int t=new PlaySim(base*1000003+g,hard).play(p);if(t==-2)stuck++;if(t>0&&t<=20)w20++;if(t>0&&t<=25)w25++;if(t>0&&t<=30)w30++;sum+=t>0?t:LIMIT;}
   System.out.printf("20수 %5.1f%%  25수 %5.1f%%  30수 %5.1f%%  멈춤 %4.1f%%  평균 %5.2f수  %s%n",w20*100./games,w25*100./games,w30*100./games,stuck*100./games,sum/games,p.name);}
 }
}
