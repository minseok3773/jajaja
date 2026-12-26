package kr.matchpilot.app;
import android.content.*;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
// Saves the received picture on this phone only while the user has switched it on. The video keeps the
// received H.264 as it is. Sheets hold the still pictures at the size the recognition works with.
final class Recorder {
 static final int ACROSS=3,DOWN=3,STRIP=54,MOST=72;static final long LONGEST=600000;
 final Main a;final Moments moments=new Moments();
 final ExecutorService io=Executors.newSingleThreadExecutor();final Object lock=new Object();
 volatile boolean on;boolean closing;long begun;
 private MediaMuxer mux;private ParcelFileDescriptor file;private int track,frames;private long base,latest;private boolean bad;private Uri opened;
 volatile Uri video;final List<Uri> photos=Collections.synchronizedList(new ArrayList<>());
 private Bitmap sheet;int shots;private String name;
 Recorder(Main a){this.a=a;}
 static boolean supported(){return Build.VERSION.SDK_INT>=29;}
 boolean any(){return video!=null||!photos.isEmpty();}
 void start(){
  if(on||closing)return;
  photos.clear();video=null;moments.reset();shots=0;sheet=null;
  name="matchpilot-"+new SimpleDateFormat("MMdd-HHmmss",Locale.US).format(new Date());
  synchronized(lock){mux=null;file=null;opened=null;frames=0;bad=false;}
  begun=SystemClock.elapsedRealtime();on=true;
 }
 private Uri create(boolean movie,String file)throws Exception{
  ContentValues v=new ContentValues();
  v.put("_display_name",file);v.put("mime_type",movie?"video/mp4":"image/jpeg");
  v.put("relative_path",(movie?"Movies":"Pictures")+"/MatchPilot");v.put("is_pending",1);
  Uri u=a.getContentResolver().insert(movie?MediaStore.Video.Media.EXTERNAL_CONTENT_URI:MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
  if(u==null)throw new java.io.IOException("store");
  return u;
 }
 private void publish(Uri u){ContentValues v=new ContentValues();v.put("is_pending",0);a.getContentResolver().update(u,v,null,null);}
 private void discard(Uri u){try{if(u!=null)a.getContentResolver().delete(u,null,null);}catch(RuntimeException ignored){}}
 // Called by the receiving thread for every frame. A storage problem must never end the connection.
 void frame(byte[] sps,byte[] pps,ScreenSize size,byte[] data,long pts,boolean key){
  if(!on)return;
  synchronized(lock){
   if(!on||bad||mux==null&&!key)return;
   try{
    if(mux==null){
     opened=create(true,name+".mp4");
     file=a.getContentResolver().openFileDescriptor(opened,"rw");
     MediaMuxer m=new MediaMuxer(file.getFileDescriptor(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);mux=m;
     MediaFormat f=MediaFormat.createVideoFormat("video/avc",size.w,size.h);
     f.setByteBuffer("csd-0",ByteBuffer.wrap(sps));f.setByteBuffer("csd-1",ByteBuffer.wrap(pps));
     track=m.addTrack(f);m.start();base=pts;latest=-1;
    }
    long time=pts-base;if(time<0)return;
    if(time<=latest)time=latest+1;latest=time;
    MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
    info.set(0,data.length,time,key?MediaCodec.BUFFER_FLAG_KEY_FRAME:0);
    mux.writeSampleData(track,ByteBuffer.wrap(data),info);frames++;
   }catch(Exception e){bad=true;}
  }
 }
 // Called on the main thread with the picture used for recognition.
 void see(int[] pixels,int w,int h,long t,char[] board,int cols,boolean auto){
  if(!on||shots>=MOST||!moments.see(pixels,w,h,t))return;
  int at=shots%(ACROSS*DOWN),x=at%ACROSS*w,y=at/ACROSS*(h+STRIP);
  if(sheet==null){sheet=Bitmap.createBitmap(ACROSS*w,DOWN*(h+STRIP),Bitmap.Config.ARGB_8888);sheet.eraseColor(0xff000000);}
  sheet.setPixels(pixels,0,w,x,y,w,h);
  Canvas c=new Canvas(sheet);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(0xffffffff);p.setTypeface(Typeface.MONOSPACE);p.setTextSize(13);
  long s=(t-begun)/1000;
  c.drawText("#"+(shots+1)+"  "+s/60+":"+String.format(Locale.US,"%02d",s%60)+"  "+(auto?"auto":"hand")+"  "+(board==null?"no board":cols+"x"+board.length/cols),x+4,y+h+14,p);
  if(board!=null){
   String text=PlayLog.board(board,cols);int cut=48;
   for(int i=0;i*cut<text.length()&&i<3;i++)c.drawText(text.substring(i*cut,Math.min(text.length(),(i+1)*cut)),x+4,y+h+27+i*12,p);
  }
  shots++;
  if(shots%(ACROSS*DOWN)==0)store();
 }
 private void store(){
  Bitmap b=sheet;sheet=null;if(b==null)return;
  String title=name+"-"+((shots+ACROSS*DOWN-1)/(ACROSS*DOWN))+".jpg";
  io.execute(()->{
   Uri u=null;
   try{
    u=create(false,title);
    try(OutputStream o=a.getContentResolver().openOutputStream(u)){if(o==null||!b.compress(Bitmap.CompressFormat.JPEG,93,o))throw new java.io.IOException("jpeg");}
    publish(u);photos.add(u);
   }catch(Exception e){discard(u);}
   b.recycle();
  });
 }
 void stop(Runnable done){
  if(!on)return;
  on=false;closing=true;store();
  io.execute(()->{
   synchronized(lock){
    boolean ok=mux!=null&&frames>0;
    try{if(mux!=null)mux.stop();}catch(RuntimeException e){ok=false;}
    try{if(mux!=null)mux.release();}catch(RuntimeException ignored){}
    try{if(file!=null)file.close();}catch(Exception ignored){}
    try{if(ok){publish(opened);video=opened;}else discard(opened);}catch(RuntimeException ignored){}
    mux=null;file=null;opened=null;
   }
   new Handler(Looper.getMainLooper()).post(()->{closing=false;done.run();});
  });
 }
}
