package kr.matchpilot.app;
import java.util.*;
public class PadCheck {
 public static void main(String[] a){
  Random r=new Random(7);
  for(int level=1;level<=Pad.GAIN.length;level++){
   Pad p=new Pad();double wantX=0,wantY=0;int x=0,y=0;
   for(int i=0;i<4000;i++){
    float big=i%50==0?400:3,dx=(r.nextFloat()-.5f)*big,dy=(r.nextFloat()-.5f)*big;
    wantX+=dx*Pad.GAIN[level-1];wantY+=dy*Pad.GAIN[level-1];
    for(int[] s:p.move(dx,dy,level)){
     if(Math.abs(s[0])>127||Math.abs(s[1])>127)throw new AssertionError("step "+s[0]+","+s[1]);
     x+=s[0];y+=s[1];
    }
    if(Math.abs(x-wantX)>1.5||Math.abs(y-wantY)>1.5)throw new AssertionError("lost movement at level "+level);
   }
   if(level>1&&Pad.GAIN[level-1]<=Pad.GAIN[level-2])throw new AssertionError("order");
  }
  if(!new Pad().move(0,0,5).isEmpty()||Pad.level(0)!=1||Pad.level(50)!=10)throw new AssertionError();
  System.out.println("PASS touchpad steps keep every movement");
 }
}
