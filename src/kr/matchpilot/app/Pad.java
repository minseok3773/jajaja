package kr.matchpilot.app;
import java.util.*;
// Turns finger movement into whole mouse steps. What is left over waits for the next movement, so slow rubbing still counts.
final class Pad {
 static final float[] GAIN={.4f,.6f,.8f,1f,1.2f,1.6f,2f,2.6f,3.3f,4.2f};static final int NORMAL=5;
 private float x,y;
 static int level(int n){return Math.max(1,Math.min(GAIN.length,n));}
 void clear(){x=y=0;}
 List<int[]> move(float dx,float dy,int level){
  float g=GAIN[level(level)-1];x+=dx*g;y+=dy*g;
  int u=(int)x,v=(int)y;x-=u;y-=v;
  List<int[]> out=new ArrayList<>();
  int n=Math.max(1,(Math.max(Math.abs(u),Math.abs(v))+126)/127);
  if(u!=0||v!=0)for(int i=1;i<=n;i++)out.add(new int[]{u*i/n-u*(i-1)/n,v*i/n-v*(i-1)/n});
  return out;
 }
}
