package kr.matchpilot.app;
import java.util.*;
public class Checks {
 static final Random r=new Random(87);
 static int count;
 static void ok(boolean b){if(!b)throw new AssertionError("check "+count);count++;}
 static int[] order=new int[Logic.names.length];
 static boolean[] allowed=new boolean[order.length];
 static Logic.Move choose(String s,int w){return Logic.choose(s.toCharArray(),w,order,allowed);}
 static void check(String s,int w,int id){
  Arrays.fill(allowed,false);allowed[id]=true;
  Logic.Move m=choose(s,w);
  ok(m!=null&&m.id==id);
 }
 static float[] rgb(int r,int g,int b){float[] data=new float[147];for(int n=0;n<147;n+=3){data[n]=r;data[n+1]=g;data[n+2]=b;}return data;}
 public static void main(String[] ignored){
  for(int i=0;i<order.length;i++)order[i]=i;
  for(int i=0;i<order.length;i++)if(Logic.tags[i].length()==2){
   check(Logic.tags[i]+"??",4,i);check(new StringBuilder(Logic.tags[i]).reverse().toString()+"??",4,i);
  }
  check("rrbrr??r??",5,3);
  check("rrbr??r?",4,14);
  check("rrbX?r???",3,5);
  check("rrb??r???",3,6);
  check("rr?rb??r?",3,15);
  check("?r??r?rbr?r?",3,13);
  Arrays.fill(allowed,false);ok(choose("LLLT",4)==null);
  Arrays.fill(allowed,true);ok(choose("TLLL",4).id==0);
  // Board from a received frame: the light ball under the TNT must beat ordinary matches.
  Logic.Move best=choose("RrrgrPrgrgrTgyyrL?ryyy?yryT?yr",5);ok(best.id==1&&best.a==11&&best.b==16);
  // Same frame without power pieces: a match touching a lotus pot comes before a plain match.
  best=choose("?rrgr"+"?rgrg"+"r?gyy"+"r?Xry"+"yyXyr"+"y?Xyr",5);
  ok(best!=null&&best.id==5&&best.a==18&&best.b==19);
  // Of two plain matches, the one lying on tinted floor comes first and counts as a target match.
  {
   char[] b="rrbry?????ggygb".toCharArray();boolean[] floor=new boolean[15];
   ok(Logic.choose(b,5,order,allowed,floor).id==6);floor[11]=true;Logic.Move m=Logic.choose(b,5,order,allowed,floor);ok(m.id==5&&m.a==12);
   floor=new boolean[15];floor[0]=true;m=Logic.choose(b,5,order,allowed,floor);ok(m.id==5&&m.a==2);
   floor=new boolean[15];floor[4]=true;ok(Logic.choose(b,5,order,allowed,floor).id==6);
  }
  order[0]=1;order[1]=0;ok(choose("TLLL",4).id==1);
  ok(choose("???L"+"L???",4)==null);
  ok(!Logic.stable("rrrrrrrrrrrrrrrr".toCharArray(),4));
  ok(Logic.stable("rbgybygrgyrbygrb".toCharArray(),4));
  ok(!Logic.stable("????????????????".toCharArray(),4));
  ok(Logic.nextCost(0)==900&&Logic.nextCost(900)==1900&&Logic.nextCost(2800)==0&&Logic.nextCost(100)==0);
  ok(Logic.color(rgb(232,35,48))==0);ok(Logic.color(rgb(25,93,231))==1);ok(Logic.color(rgb(36,189,57))==2);ok(Logic.color(rgb(240,184,18))==3);ok(Logic.color(rgb(165,43,222))==4);ok(Logic.color(rgb(80,90,80))==-1);
  Shapes shapes=new Shapes();shapes.add('L',rgb(100,110,100));ok(shapes.find(rgb(110,106,112))=='L');
  for(int t=0;t<1600;t++){
   int w=4+r.nextInt(11),h=4+r.nextInt(11);char[] b=new char[w*h];
   for(int i=0;i<b.length;i++)b[i]=Logic.codes.charAt(r.nextInt(Logic.codes.length()));
   char[] copy=b.clone();for(int k=0;k<order.length;k++)allowed[k]=r.nextBoolean();
   Logic.Move m=Logic.choose(b,w,order,allowed);ok(Arrays.equals(b,copy));
   if(m!=null){ok(allowed[m.id]&&Math.abs(m.a%w-m.b%w)+Math.abs(m.a/w-m.b/w)==1);
    char x=b[m.a];b[m.a]=b[m.b];b[m.b]=x;
    ok(Logic.power(b[m.a])&&Logic.power(b[m.b])||!Logic.pattern(b,w,m.a).isEmpty()||!Logic.pattern(b,w,m.b).isEmpty());
   }
  }
  // Defaults: every rule once, a rocket is made even without an obstacle, a combination comes first.
  int[] sorted=Logic.first.clone();Arrays.sort(sorted);for(int i=0;i<16;i++)ok(sorted[i]==i);
  Arrays.fill(allowed,true);order=Logic.first.clone();
  ok(choose("rrbr??r?",4).id==14);ok(choose("RT??rrbr??r?",4).id==4);
  PlayLog log=new PlayLog();log.move("rrbr??r?".toCharArray(),4,choose("rrbr??r?",4));log.after("bg??".toCharArray(),2);
  ok(log.text("x").endsWith("수 rrbr/??r? 1,3>2,3 R\n후 bg/??"));
  for(int i=0;i<999;i++)log.add("");ok(log.lines.size()==PlayLog.LIMIT);
  System.out.println(count+" assertions passed");
 }
}
