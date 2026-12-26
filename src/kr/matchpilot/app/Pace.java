package kr.matchpilot.app;
import java.util.*;
import java.util.concurrent.locks.LockSupport;
// Plays steps with an even gap. The phone turns speed into distance, so a late or bunched step moves the pointer a different way.
final class Pace {
 // Pointer speed 1 to 10. The gap between steps stays the same and only the step size changes,
 // because the phone may join steps that arrive closer together.
 static final int[] STEP={4,5,6,7,8,9,10,12,14,16};static final int NORMAL=5;
 static int level(int n){return Math.max(1,Math.min(STEP.length,n));}
 static void axis(List<int[]> q,int distance,boolean x,int button,int level){
  int most=STEP[level(level)-1];
  while(distance!=0){int d=Math.max(-most,Math.min(most,distance));distance-=d;q.add(new int[]{button,x?d:0,x?0:d,18});}
 }
 interface Out{boolean step(int[] r);}
 volatile int worst; // largest lateness in milliseconds
 // The last value of each step is the wait after it. A late step is never made up by hurrying the next one.
 boolean play(List<int[]> steps,Out out){
  worst=0;
  for(int[] r:steps){
   if(!out.step(r))return false;
   long at=System.nanoTime(),end=at+r[3]*1000000L,left;
   while((left=end-System.nanoTime())>0){if(Thread.interrupted())return false;LockSupport.parkNanos(left);}
   worst=Math.max(worst,(int)(-left/1000000));
  }
  return true;
 }
}
