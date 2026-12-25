package kr.matchpilot.app;
import java.util.*;

// User-registered block examples. Each example is only a 7x7 colour grid, never a screenshot.
final class Shapes {
 static final int SIZE=147,LIMIT=4;
 static final double MATCH=30,SAME=12;
 private static final String HEADER="1";
 static final class Shape {
  final char kind;final float[] data;
  Shape(char kind,float[] data){this.kind=kind;this.data=data;}
 }
 final ArrayList<Shape> list=new ArrayList<>();
 int size(){return list.size();}
 void clear(){list.clear();}
 private Shape nearest(float[] f){
  Shape best=null;double low=MATCH;
  for(Shape s:list){double d=Logic.dist(f,s.data);if(d<low){low=d;best=s;}}
  return best;
 }
 // Zero means that no registered example is close enough.
 char find(float[] f){Shape s=nearest(f);return s==null?0:s.kind;}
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
    int a=Character.digit(p.charAt(1+n*2),16),b=Character.digit(p.charAt(2+n*2),16);
    ok=a>=0&&b>=0;f[n]=a*16+b;
   }
   if(ok)add(p.charAt(0),f);
  }
 }
 char[] read(float[][] samples,char[] base){
  char[] board=new char[samples.length];boolean[] fixed=new boolean[board.length];
  for(int i=0;i<board.length;i++){
   char k=find(samples[i]);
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
