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
 // Corner first, then the target. A drag presses at the target and lets go at its end; a click presses in place.
 static ArrayList<int[]> plan(int x,int y,int dx,int dy,boolean click,int level){
  ArrayList<int[]> q=new ArrayList<>();
  home(q);q.add(new int[]{0,0,0,110});axis(q,x,true,0,level);axis(q,y,false,0,level);
  if(dx!=0||dy!=0||click){
   q.add(new int[]{0,0,0,145});q.add(new int[]{1,0,0,100});
   axis(q,dx,true,1,level);axis(q,dy,false,1,level);
   if(dx!=0||dy!=0)q.add(new int[]{1,0,0,65});
   q.add(new int[]{0,0,0,100});home(q);
  }
  return q;
 }
 private static void home(List<int[]> q){for(int i=0;i<18;i++)q.add(new int[]{0,-110,-110,17});}
 // A finger path becomes a click, or a straight drag along its longer side. All values are shares of the picture
 // except the pixel lengths that decide which one it is.
 static int kind(float px,float py,float slop){return Math.hypot(px,py)<slop?0:Math.abs(px)>=Math.abs(py)?1:2;}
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
