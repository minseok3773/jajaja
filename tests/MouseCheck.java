package kr.matchpilot.app;
import java.util.*;
// Reads each descriptor like a host would and decodes the reports through it.
public class MouseCheck {
 static int n;
 static void ok(boolean b,String s){n++;if(!b)throw new AssertionError(s);}
 static Map<Integer,Integer> decode(byte[] d,int wanted,byte[] data){
  Map<Integer,Integer> out=new HashMap<>();ArrayList<Integer> use=new ArrayList<>();
  int page=0,size=0,count=0,id=0,min=0,from=0,bit=0,depth=0;
  for(int i=0;i<d.length;){
   int t=d[i++]&255,len=(t&3)==3?4:t&3,v=0;for(int k=0;k<len;k++)v|=(d[i+k]&255)<<8*k;
   int sv=len==1?(byte)v:len==2?(short)v:v;i+=len;
   switch(t&0xfc){
    case 4:page=v;break;case 8:use.add(page<<16|v);break;case 0x18:from=v;break;
    case 0x28:for(int k=from;k<=v&&v-from<8;k++)use.add(page<<16|k);break;
    case 0x14:min=sv;break;case 0x74:size=v;break;case 0x94:count=v;break;case 0x84:id=v;break;
    case 0xa0:depth++;use.clear();break;case 0xc0:depth--;use.clear();break;
    case 0x80:
     if(id==wanted)for(int k=0;k<count;k++,bit+=size){
      int x=0;for(int q=0;q<size;q++)x|=(data[(bit+q)/8]>>((bit+q)%8)&1)<<q;
      if(min<0)x=x<<32-size>>32-size;
      if((v&1)==0)out.put(use.get(k),x);
     }
     use.clear();
   }
  }
  ok(depth==0,"collections");if(data.length*8!=bit)throw new AssertionError("length "+data.length+" bits "+bit);
  return out;
 }
 public static void main(String[] a){
  for(int kind=0;kind<MouseFormat.COUNT;kind++)for(int b=0;b<2;b++)for(int x=-127;x<128;x++)for(int y:new int[]{-127,-8,-1,0,1,8,127}){
   Map<Integer,Integer> m=decode(MouseFormat.descriptor(kind),2,MouseFormat.report(kind,false,b,x,y));
   ok(m.get(0x10030)==x&&m.get(0x10031)==y&&m.get(0x90001)==b&&m.get(0x90002)==0,"kind "+kind+" "+x+","+y+" "+m);
   ok(Arrays.equals(MouseFormat.report(kind,true,b,x,y),new byte[]{(byte)b,(byte)x,(byte)y}),"boot");
  }
  System.out.println("PASS "+n+" mouse report formats decoded as a host");
 }
}
