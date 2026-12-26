package kr.matchpilot.app;
import java.util.*;
public class PaceCheck {
 public static void main(String[] a){
  List<int[]> q=new ArrayList<>();for(int i=0;i<120;i++)q.add(new int[]{0,i,0,i%2==0?18:5});
  long[] at=new long[121];int[] n={0};Pace p=new Pace();
  boolean ok=p.play(q,r->{if(r[1]!=n[0])throw new AssertionError("order");at[n[0]++]=System.nanoTime();return true;});
  if(!ok||n[0]!=120)throw new AssertionError("count");
  for(int i=1;i<120;i++)if(at[i]-at[i-1]<q.get(i-1)[3]*1000000L-300000)throw new AssertionError("hurried "+i);
  n[0]=0;if(p.play(q,r->++n[0]<7)||n[0]!=7)throw new AssertionError("stop");
  int last=0;
  for(int level=1;level<=Pace.STEP.length;level++){
   int most=Pace.STEP[level-1];if(most<=last)throw new AssertionError("speed order");last=most;
   for(int far:new int[]{0,1,-7,333,-1600})for(boolean x:new boolean[]{true,false}){
    q.clear();Pace.axis(q,far,x,1,level);int sum=0;
    for(int[] r:q){sum+=r[x?1:2];if(r[0]!=1||r[x?2:1]!=0||r[3]!=18||Math.abs(r[x?1:2])>most)throw new AssertionError("speed "+level);}
    if(sum!=far)throw new AssertionError("distance "+level);
   }
  }
  if(Pace.STEP[Pace.NORMAL-1]!=8||Pace.level(0)!=1||Pace.level(99)!=10)throw new AssertionError("usual speed");
  System.out.println("PASS 120 evenly paced steps, order and stop");
 }
}
