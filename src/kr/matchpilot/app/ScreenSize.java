package kr.matchpilot.app;

// H.264 SPS dimensions include macroblock padding. Use the display rectangle for layout.
final class ScreenSize {
 final int w,h;
 ScreenSize(int w,int h){this.w=w;this.h=h;}
 // Phones without a home button are much taller than 9:16. A full 9:16 picture without side bars
 // therefore usually lost its top and bottom in the sending app. This is only a hint.
 boolean maybeCut(int[] p,int cols,int rows){
  if(w<=0||h<=0||(double)w/h<.52)return false;
  int[] at={2,cols-3};
  for(int x:at){
   int dark=0,n=0;
   for(int y=rows/20;y<rows*19/20;y+=4){int c=p[y*cols+x];n++;if((c>>16&255)<20&&(c>>8&255)<20&&(c&255)<20)dark++;}
   if(dark>n*.9)return false;
  }
  return true;
 }
 ScreenSize fit(int width,int height){
  if(width<=0||height<=0||w<=0||h<=0)return new ScreenSize(0,0);
  double ratio=Math.min((double)width/w,(double)height/h);
  return new ScreenSize(Math.max(1,(int)Math.round(w*ratio)),Math.max(1,(int)Math.round(h*ratio)));
 }
 static ScreenSize display(int w,int h,int left,int top,int right,int bottom,ScreenSize sps){
  if(left>=0&&top>=0&&right>=left&&bottom>=top&&right<w&&bottom<h){
   int dw=right-left+1,dh=bottom-top+1;
   if(dw!=w||dh!=h)return new ScreenSize(dw,dh);
  }
  if(sps!=null&&w>=sps.w&&w-sps.w<16&&h>=sps.h&&h-sps.h<32)return sps;
  return new ScreenSize(w,h);
 }
 static final class Bits {
  final byte[] data;int pos,len;
  Bits(byte[] s){
   if(s.length<9||s.length>65540||(s[4]&31)!=7)throw new IllegalArgumentException();
   data=new byte[s.length];
   int zeros=0;
   for(int i=5;i<s.length;i++){
    if(zeros>=2&&s[i]==3){zeros=0;continue;}
    data[len++]=s[i];zeros=s[i]==0?zeros+1:0;
   }
  }
  int read(int n){
   if(pos+n>len*8)throw new IllegalArgumentException();
   int v=0;while(n-->0){v=(v<<1)|((data[pos/8]>>(7-(pos&7)))&1);pos++;}return v;
  }
  int ue(){int n=0;while(read(1)==0)if(++n>22)throw new IllegalArgumentException();return (1<<n)-1+read(n);}
  int se(){int n=ue();return (n&1)==0?-(n/2):(n+1)/2;}
  void matrix(int n){int last=8,next=8;while(n-->0&&next!=0){next=(last+se()+256)&255;if(next!=0)last=next;}}
 }
 static ScreenSize fromSps(byte[] s){
  try{
   Bits b=new Bits(s);
   int profile=b.read(8);b.read(16);b.ue();int chroma=1;
   switch(profile){
    case 100:case 110:case 122:case 244:case 44:case 83:case 86:case 118:case 128:case 138:case 139:case 134:case 135:case 144:
     int c=b.ue();if(c>3)return null;
     chroma=(c==3&&b.read(1)==1)?0:c;
     b.ue();b.ue();b.read(1);
     if(b.read(1)!=0)for(int i=0;i<(c==3?12:8);i++)if(b.read(1)!=0)b.matrix(i<6?16:64);
   }
   b.ue();int order=b.ue();
   if(order==0)b.ue();
   else if(order==1){
    b.read(1);b.se();b.se();int n=b.ue();if(n>255)return null;while(n-->0)b.se();
   }else if(order!=2)return null;
   b.ue();b.read(1);
   int width=(1+b.ue())*16,units=1+b.ue(),factor=2-b.read(1),height=units*16*factor;
   if(factor==2)b.read(1);
   b.read(1);
   if(b.read(1)==1){
    width-=(b.ue()+b.ue())*(chroma==1||chroma==2?2:1);
    height-=(b.ue()+b.ue())*factor*(chroma==1?2:1);
   }
   if(width<64||height<64||width>4096||height>4096)return null;
   return new ScreenSize(width,height);
  }catch(IllegalArgumentException invalid){return null;}
 }
}
