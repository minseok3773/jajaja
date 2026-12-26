package kr.matchpilot.app;
import java.util.*;
class ShapeCheck{
 static int count;
 static final Random r=new Random(11);
 static void ok(boolean b){if(!b)throw new AssertionError("shape check "+count);count++;}
 static float[] cell(int rgb,int noise){
  float[] f=new float[147];
  for(int i=0;i<147;i++)f[i]=Math.max(0,Math.min(255,((rgb>>(16-i%3*8))&255)+(noise==0?0:r.nextInt(noise*2+1)-noise)));
  return f;
 }
 // Red rim, bright patterned centre: close to the light ball that was read as a red block.
 static float[] ball(){
  float[] f=cell(0xd72531,4);
  for(int y=1;y<6;y++)for(int x=1;x<6;x++){int n=(y*7+x)*3;f[n]=245;f[n+1]=(x+y)%2==0?235:120;f[n+2]=(x+y)%2==0?240:60;}
  return f;
 }
 // The real block picture with stream noise. Points hidden by the app's marker take the plain colour.
 static float[] picture(char kind,int color){
  for(Shapes.Shape s:Shapes.ready.list)if(s.kind==kind){
   float[] f=s.data.clone();
   for(int i=0;i<f.length;i++){if(f[i]!=f[i])f[i]=color>>(16-i%3*8)&255;f[i]=Math.max(0,Math.min(255,f[i]+(i*37%25)-12));}
   return f;
  }
  throw new AssertionError();
 }
 public static void main(String[] args){
  Shapes s=new Shapes();float[] ball=ball(),tnt=cell(0x883020,0);
  ok(s.find(ball)==0);
  s.add('L',ball);ok(s.find(ball)=='L');
  s.add('T',ball);ok(s.find(ball)=='T'&&s.size()==1);
  float[] across=cell(0x40a0ff,0),down=cell(0xffa040,0);
  s.add('R',across);s.add('R',down);ok(s.find(across)=='R'&&s.find(down)=='R'&&s.size()==3);
  for(int i=0;i<9;i++)s.add('P',cell(0x101010*(i+3),0));
  int n=0;for(Shapes.Shape x:s.list)if(x.kind=='P')n++;ok(n==Shapes.LIMIT&&s.find(ball)=='T');
  Shapes copy=new Shapes();copy.load(s.save());
  ok(copy.size()==s.size()&&copy.save().equals(s.save())&&copy.find(across)=='R');
  ok(copy.forget(across)&&copy.find(across)==0&&!copy.forget(across));
  for(String bad:new String[]{null,"","2;Lff","1;L","1;Q"+new String(new char[294]).replace('\0','0'),"1;L"+new String(new char[294]).replace('\0','z'),";;;","한글"}){
   copy.load(bad);ok(copy.size()==0);
  }
  copy.load(s.save()+";broken");ok(copy.size()==s.size());

  int[] colors={0xd72531,0x176be5,0x2bbe52,0xfbc629};
  for(int t=0;t<200;t++){
   float[][] samples=new float[49][];char[] base=new char[49];
   for(int i=0;i<49;i++){int c=(i%7+i/7)%4;samples[i]=picture("rbgy".charAt(c),colors[c]);base[i]="rbgy".charAt(c);}
   Shapes none=new Shapes();ok(Arrays.equals(none.read(samples,base),base));
   ok(Arrays.equals(none.read(samples,null),base));
   int at=r.nextInt(49);base[at]='r';samples[at]=ball();
   char[] got=none.read(samples,base);
   for(int i=0;i<49;i++)ok(i==at?got[i]=='?'||got[i]=='X':got[i]==base[i]);
   none.add('L',samples[at]);got=none.read(samples,base);
   for(int i=0;i<49;i++)ok(got[i]==(i==at?'L':base[i]));
   // A user-registered ordinary colour must not be overruled.
   none.add('r',samples[at]);ok(none.read(samples,base)[at]=='r');
  }
 // Built-in examples: right count, clearly apart, tolerant to stream noise, and safe from a wrong label.
  ok(Shapes.ready.size()==34);
  for(Shapes.Shape a:Shapes.ready.list){
   for(Shapes.Shape b:Shapes.ready.list)ok(a.kind==b.kind||Logic.dist(a.data,b.data)>(a.kind=='?'||b.kind=='?'?24:45));
   float[] seen=a.data.clone();for(int i=0;i<147;i++)seen[i]=seen[i]!=seen[i]?90:Math.max(0,Math.min(255,seen[i]+r.nextInt(41)-20));
   for(int i=0;i<147;i++)if(a.data[i]!=a.data[i])seen[i]=a.data[0];
   Shapes user=new Shapes();ok(user.read(new float[][]{seen},new char[]{'v'})[0]==a.kind);
   user.add('L',seen);ok(user.read(new float[][]{seen},new char[]{'v'})[0]==a.kind);
  }
  for(Shapes.Shape a:Shapes.ready.list)if(a.kind=='b'){
   float[] f=a.data.clone();for(int i=0;i<147;i++)if(f[i]!=f[i])f[i]=a.data[i%3];
   ok(new Shapes().read(new float[][]{f},new char[]{'?'})[0]=='?'&&new Shapes().read(new float[][]{f},new char[]{'b'})[0]=='b');
  }
  for(int c:colors){char k=new Shapes().read(new float[][]{cell(c,12)},new char[]{'?'})[0];ok(k=='?'||Logic.basic(k));}
  ok(Shapes.known(cell(0x4a2018,8))==0);
  for(int t=0;t<100;t++){
   float[] pile=new float[147];int[] tones={0x7a48e0,0x6a3cc8,0xc050d8,0x5a2a90};
   for(int i=0;i<49;i++){int c=tones[(i+t+i/7)%4];for(int k=0;k<3;k++)pile[i*3+k]=(c>>(16-8*k)&255)+r.nextInt(11)-5;}
   ok(Shapes.known(pile)=='X');
   ok(Shapes.known(cell(0xa838e0,12))==0&&Shapes.known(cell(0x7040e0,12))==0);
  }
  // An emptied green chest and its pink floor have block colours but are obstacles, so they never form a match.
  {
   float[][] f=new float[20][];char[] b=new char[20];
   for(int i=0;i<20;i++){int c=(i%5+i/5)%4;b[i]="rbgy".charAt(c);f[i]=picture(b[i],colors[c]);}
   for(int i=5;i<8;i++){f[i]=cell(0x00805a,6);b[i]='g';}
   for(int i=8;i<10;i++){f[i]=cell(0xb03058,6);b[i]='r';}
   char[] g=new Shapes().read(f,b);
   for(int i=0;i<20;i++)ok(i>=5&&i<10?g[i]=='X':g[i]==b[i]);
  }
  {
   char[] now={'X','?','r','X'},was={'T','P','R','r'};float[] odd=cell(0x4a2018,8);
   Shapes.keepPower(now,was,new float[][]{odd,odd,odd,odd});ok(new String(now).equals("TPrX"));
   now[0]='X';Shapes.keepPower(now,null,null);ok(now[0]=='X');
  }
  // Too few blocks to form a reliable group: keep the colour.
  float[][] few={cell(0xd72531,2),cell(0xd72531,2),ball()};
  ok(new String(new Shapes().read(few,"rrr".toCharArray())).equals("rrr"));
  System.out.println("PASS "+count+" shape registration, storage and outlier checks");
 }
}
