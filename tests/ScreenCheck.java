package kr.matchpilot.app;
import java.nio.file.*;
import java.util.*;
class ScreenCheck {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  for(String arg:args){
   byte[] data=Files.readAllBytes(Paths.get(arg));int start=-1;
   for(int i=0;i+5<data.length;i++)if(data[i]==0&&data[i+1]==0&&data[i+2]==0&&data[i+3]==1&&(data[i+4]&31)==7){start=i;break;}
   check(start>=0);
   ScreenSize s=ScreenSize.fromSps(Arrays.copyOfRange(data,start,Math.min(data.length,start+192)));
   check(s!=null&&arg.endsWith(s.w+"x"+s.h+".h264"));
   int w=(s.w+15)/16*16,h=(s.h+15)/16*16;
   ScreenSize d=ScreenSize.display(w,h,0,0,s.w-1,s.h-1,s);
   check(d.w==s.w&&d.h==s.h);
   d=ScreenSize.display(w,h,0,0,w-1,h-1,s);check(d.w==s.w&&d.h==s.h);
   for(int x:new int[]{180,255,547,579,641,980,1080})for(int y:new int[]{150,730,973,1210,1550,2300}){
    ScreenSize r=d.fit(x,y);
    check(r.w<=x&&r.h<=y&&(r.w==x||r.h==y)&&Math.abs((double)r.h*s.w-(double)r.w*s.h)<=Math.max(s.w,s.h)*.501);
   }
   ScreenSize a=s.fit(625,957);
   System.out.println("input "+s.w+"x"+s.h+" fits "+a.w+"x"+a.h+" (42 layouts)");
  }
  check(ScreenSize.fromSps(new byte[6])==null);
  check(ScreenSize.fromSps(new byte[120])==null);
  ScreenSize c=ScreenSize.display(736,1312,8,16,727,1295,null);
  check(c.w==720&&c.h==1280);
 }
}
