package kr.matchpilot.app;
import java.util.*;

// User-registered block examples. Each example is only a 7x7 colour grid, never a screenshot.
final class Shapes {
 static final int SIZE=147,LIMIT=4;
 static final double MATCH=30,SAME=12;
 private static final String HEADER="1";
 // Ready-made examples measured on received frames: rocket across, rocket down, propeller, TNT, light ball, lotus pot.
 // The middle of the last three was hidden by the app's own marker, so "--" leaves those points out.
 private static final String READY=
  "1;R7585b7d3b254dca1158f8fb6ae7f51e6b41e6e7ab74b56a3e4c846c7920cd42e30c34e1ee8cd13545ca37883cce5c92ebf7b09d42b34c8452de8d305717ac58b91cfe6ca28bf6c07e6555ac0462be8d9058088d3525ca1de981ec1670a9f0a0db4321bde9b03444c9428356cd48228c95f0a950708b13613e8810828307053628aa9612bb759067e89ae7d4f38cb620846517b"+
  ";R7b88bd5a659c7e87bf646caa5e68aa495596445583a57951ac8856ac9159a99a4fab9058b09558b08b56af6b2fdc8012e3910fe3af12e5b01fddab19c988228698c3cb262bc32626e35e66ad0e10ac090a9495bacc7b3ada6225c54a1fcf592bbf4214ce5722ce8227a66430de8a14e69d0ee7c00ce5ba0ce5bc1bbf85215e6a962830602f376a5e669d4a5588424d847884af"+
  ";P9398a8bc7c13e8ac1c8b422f42529829357e8798c8981717a71222e2be1b35408743529e263672ca903aeacd3bebda33eadb2a4c569a213070222f6bb66c328a3d07e8d7349b1e26e9dd42d8c75ae1d572d7b12c80787feae13ac52f48d88060e6b21d942c1eae3221737fa2c3870de9e14bd1902cad6503e6b71acb68408495c2553f2e935207a86902c4860f975303a65f02"+
  ";Tb30e09fff8a7f4df7b9f5224f1b170c55a33a30a03c2170df7d292a6642ee95b4eea3f39cf312cbb1710bc14099e261e------------------a4221bb3130ff39218a78221------------------83651cf39115ff8c1cd38d1d------------------50302efd8d1cb02b07ed8b2a9974454644239d8046f59b2da42705d62214ba312dde2013ee2c17d71e1abf2e2ec51e1b"+
  ";L4797cbb7322ab70a0cfadc3ef9ec17ea9923d16428a41d1ae05c21cb453cc19837deb518f5be2fc96950a41817b33018------------------b4191ef6a66972b52040942e------------------46171e980507837a2f2c960c------------------70905b891606d7495cac1423a60c19710d1d766d6c1e8ced922c345b364d95190f9b1407920a128d100884212e961616"+
  ";X412597432a945639ad6646b4593ba84229933e27935a3fb57088625f79465e554fa1757b4f5e595541a05a3eb75e8239------------------61991b53408e7a759b2e5912------------------2d56114e41716f52c53e5432------------------54791e6b58b2432c96573cb3694dc2403680674cbe5b3eb647309bd59f5865466f49295f46276246255d674979cc9e5e";
 static final double READY_MATCH=55;
 static final Shapes ready=new Shapes();
 static{ready.load(READY);}
 static final class Shape {
  final char kind;final float[] data;
  Shape(char kind,float[] data){this.kind=kind;this.data=data;}
 }
 final ArrayList<Shape> list=new ArrayList<>();
 int size(){return list.size();}
 void clear(){list.clear();}
 private Shape nearest(float[] f,double low){
  Shape best=null;
  for(Shape s:list){double d=Logic.dist(f,s.data);if(d<low){low=d;best=s;}}
  return best;
 }
 // Zero means that no registered example is close enough.
 char find(float[] f){return find(f,MATCH);}
 private char find(float[] f,double limit){Shape s=nearest(f,limit);return s==null?0:s.kind;}
 // The latest label wins for the same picture. Other examples of a kind stay, up to LIMIT.
 void add(char kind,float[] f){
  list.removeIf(s->Logic.dist(f,s.data)<SAME);
  int n=0;for(Shape s:list)if(s.kind==kind)n++;
  if(n>=LIMIT)for(Iterator<Shape> it=list.iterator();it.hasNext();)if(it.next().kind==kind){it.remove();break;}
  list.add(new Shape(kind,f.clone()));
 }
 // Remove every example that currently claims this cell.
 boolean forget(float[] f){return list.removeIf(s->Logic.dist(f,s.data)<MATCH);}
 String save(){
  StringBuilder out=new StringBuilder(HEADER);
  for(Shape s:list){
   out.append(';').append(s.kind);
   for(float v:s.data){int n=Math.max(0,Math.min(255,Math.round(v)));out.append(Character.forDigit(n>>4,16)).append(Character.forDigit(n&15,16));}
  }
  return out.toString();
 }
 // Damaged entries are skipped so that a bad preference can never stop the app from opening.
 void load(String text){
  list.clear();if(text==null)return;
  String[] parts=text.split(";",-1);if(!parts[0].equals(HEADER))return;
  for(int i=1;i<parts.length;i++){
   String p=parts[i];if(p.length()!=1+SIZE*2||Logic.codes.indexOf(p.charAt(0))<0)continue;
   float[] f=new float[SIZE];boolean ok=true;
   for(int n=0;n<SIZE&&ok;n++){
    if(p.startsWith("--",1+n*2)){f[n]=Float.NaN;continue;}
    int a=Character.digit(p.charAt(1+n*2),16),b=Character.digit(p.charAt(2+n*2),16);
    ok=a>=0&&b>=0;f[n]=a*16+b;
   }
   if(ok)add(p.charAt(0),f);
  }
 }
 char[] read(float[][] samples,char[] base){
  char[] board=new char[samples.length];boolean[] fixed=new boolean[board.length];
  for(int i=0;i<board.length;i++){
   char k=find(samples[i]);if(k==0)k=ready.find(samples[i],READY_MATCH);
   if(k!=0){board[i]=k;fixed[i]=true;continue;}
   if(base!=null)board[i]=base[i];
   else{int c=Logic.color(samples[i]);board[i]=c<0?'?':Logic.codes.charAt(c);}
  }
  exclude(samples,board,fixed);
  return board;
 }
 // Ordinary blocks of one colour share one picture. A cell far from that picture is probably
 // a power piece or a covered block, so leave it out until the user registers it.
 static void exclude(float[][] samples,char[] board,boolean[] fixed){
  for(int c=0;c<5;c++){
   char color=Logic.codes.charAt(c);int n=0;
   int[] cells=new int[board.length];
   for(int i=0;i<board.length;i++)if(board[i]==color&&!fixed[i])cells[n++]=i;
   if(n<5)continue;
   float[] middle=new float[SIZE],column=new float[n];
   for(int k=0;k<SIZE;k++){
    for(int i=0;i<n;i++)column[i]=samples[cells[i]][k];
    Arrays.sort(column);middle[k]=column[n/2];
   }
   double[] far=new double[n];for(int i=0;i<n;i++)far[i]=Logic.dist(samples[cells[i]],middle);
   double[] sorted=far.clone();Arrays.sort(sorted);
   double limit=Math.max(40,sorted[n/2]*2.5);
   for(int i=0;i<n;i++)if(far[i]>limit)board[cells[i]]='?';
  }
 }
}
