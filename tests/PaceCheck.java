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
  System.out.println("PASS 120 evenly paced steps, order and stop");
 }
}
