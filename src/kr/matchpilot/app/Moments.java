package kr.matchpilot.app;
// Picks the still pictures worth keeping: one each time the screen comes to rest looking different.
final class Moments {
 static final int COLS=18,ROWS=36,TOP=8; // the rows above TOP hold the counters, not the board
 private float[] before,kept;private long moved,saved,since;
 void reset(){before=kept=null;moved=saved=since=0;}
 static float[] shrink(int[] p,int w,int h){
  float[] out=new float[COLS*ROWS*3];int[] n=new int[COLS*ROWS];
  for(int y=0;y<h;y+=3)for(int x=0;x<w;x+=3){
   int k=y*ROWS/h*COLS+x*COLS/w,c=p[y*w+x];n[k]++;
   out[k*3]+=c>>16&255;out[k*3+1]+=c>>8&255;out[k*3+2]+=c&255;
  }
  for(int i=0;i<out.length;i++)out[i]/=Math.max(1,n[i/3]);
  return out;
 }
 static int changed(float[] a,float[] b,float limit){
  int n=0;
  for(int i=TOP*COLS;i<COLS*ROWS;i++)
   if(Math.abs(a[i*3]-b[i*3])+Math.abs(a[i*3+1]-b[i*3+1])+Math.abs(a[i*3+2]-b[i*3+2])>limit)n++;
  return n;
 }
 boolean see(int[] pixels,int w,int h,long t){
  float[] now=shrink(pixels,w,h),was=before;before=now;
  if(was==null||changed(now,was,30)>4)moved=t;
  if(kept==null){kept=now;saved=t;return true;}
  if(changed(now,kept,42)<6){since=0;return false;}
  if(since==0)since=t;
  if(t-saved<700||t-moved<420&&t-since<5000)return false; // a picture that never rests is kept after a while
  kept=now;saved=t;since=0;return true;
 }
}
