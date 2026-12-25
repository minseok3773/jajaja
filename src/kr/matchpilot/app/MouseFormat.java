package kr.matchpilot.app;
// The mouse descriptions this app can present, and the matching report bytes.
// Report ID 2 is the boot-protocol mouse, so the ID stays valid in either protocol.
final class MouseFormat {
 static final int ID=2,COUNT=3;
 static final String[] NAME={"가  휠 포함 표준형","나  정밀 이동형","다  이전 방식"};
 private static final int[] KEYBOARD={5,1,9,6,0xa1,1,0x85,1,5,7,0x19,0xe0,0x29,0xe7,0x15,0,0x25,1,0x75,1,0x95,8,0x81,2,
  0x75,8,0x95,1,0x81,1,0x75,8,0x95,6,0x15,0,0x25,0x65,5,7,0x19,0,0x29,0x65,0x81,0,0xc0};
 private static final int[] HEAD={5,1,9,2,0xa1,1,0x85,ID,9,1,0xa1,0,5,9,0x19,1,0x29,3,0x15,0,0x25,1,0x75,1,0x95,3,0x81,2,0x75,5,0x95,1,0x81,1,5,1};
 private static final int[] WHEEL={9,0x30,9,0x31,9,0x38,0x15,0x81,0x25,0x7f,0x75,8,0x95,3,0x81,6,0xc0,0xc0};
 private static final int[] WIDE={9,0x30,9,0x31,0x16,1,0xf8,0x26,0xff,7,0x75,16,0x95,2,0x81,6,9,0x38,0x15,0x81,0x25,0x7f,0x75,8,0x95,1,0x81,6,0xc0,0xc0};
 private static final int[] PLAIN={9,0x30,9,0x31,0x15,0x81,0x25,0x7f,0x75,8,0x95,2,0x81,6,0xc0,0xc0};
 static byte[] descriptor(int kind){
  int[][] parts=kind==0?new int[][]{KEYBOARD,HEAD,WHEEL}:kind==1?new int[][]{KEYBOARD,HEAD,WIDE}:new int[][]{HEAD,PLAIN};
  int size=0,n=0;for(int[] p:parts)size+=p.length;
  byte[] out=new byte[size];for(int[] p:parts)for(int v:p)out[n++]=(byte)v;
  return out;
 }
 static byte[] report(int kind,boolean boot,int buttons,int x,int y){
  if(boot||kind==2)return new byte[]{(byte)buttons,(byte)x,(byte)y};
  if(kind==0)return new byte[]{(byte)buttons,(byte)x,(byte)y,0};
  return new byte[]{(byte)buttons,(byte)x,(byte)(x>>8),(byte)y,(byte)(y>>8),0};
 }
}
