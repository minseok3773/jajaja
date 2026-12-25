package kr.matchpilot.app;
import java.util.*;
import java.util.concurrent.locks.LockSupport;
// Plays steps with an even gap. The phone turns speed into distance, so a late or bunched step moves the pointer a different way.
final class Pace {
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
