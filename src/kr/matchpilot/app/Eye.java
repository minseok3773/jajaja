package kr.matchpilot.app;
import android.graphics.*;
import android.view.*;
import android.widget.FrameLayout;
import java.net.*;
import java.util.*;
final class Eye extends View implements TextureView.SurfaceTextureListener {
 final Main a;final TextureView view;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 Receiver rx;long prev;
 final int W=396,H=792;final Bitmap sample=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
 final int[] pixels=new int[W*H];
 boolean auto=true,cut;
 final Locator locator=new Locator(W,H);
 final Locator.Tracker tracker=new Locator.Tracker();
 Locator.Grid previous;
 void clearGrid(){
  tracker.reset();previous=null;drag=-1;board=null;samples=null;tip=null;a.last=null;invalidate();
 }
 int cols=9,rows=9,drag=-1;
 RectF box=new RectF(.05f,.29f,.95f,.705f);
 final Shapes shapes=new Shapes();
 char[] board;float[][] samples;boolean[] tiles;Logic.Move tip,failed;
 Eye(Main a,TextureView view){super(a);this.a=a;this.view=view;view.setSurfaceTextureListener(this);}
 void fit(ScreenSize size){
  ScreenSize old=a.pane.size;
  if(old!=null&&(old.w!=size.w||old.h!=size.h)){
   clearGrid();a.halt("수신 크기가 바뀌어 중지했습니다.");
  }
  int w=a.prefs.getInt("calW",0),h=a.prefs.getInt("calH",0);
  if(w>0&&(w!=size.w||h!=size.h)&&(a.firstOK||a.lastOK))a.off("수신 크기가 전과 다릅니다. 포인터를 다시 확인하세요.");
  a.pane.setSize(size);a.updateSize();
 }
 void listen(){
  if(rx!=null)return;
  if(!view.isAvailable()){a.toast("화면 준비 중 · 다시 눌러 주세요.");return;}
  Inet4Address ip=Receiver.address(a);
  if(ip==null){a.say("사설 IPv4 주소가 있는 Wi-Fi에 연결하세요.");return;}
  rx=new Receiver(this,ip,a.streamKey());rx.start();invalidate();
 }
 void notice(String text,boolean end){if(end)close();a.say(text);}
 void close(){
  if(rx==null)return;
  a.stopRecord();
  rx.shutdown();rx=null;
  if(a.play!=null)a.halt("화면 공유가 중지되었습니다.");
  cut=false;clearGrid();a.info();a.lastFrame=prev=0;sample.eraseColor(Main.BG);Arrays.fill(pixels,0);
  a.pane.setSize(null);a.showOriginal(false);
  invalidate();
 }
 public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){}
 public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}
 public void onSurfaceTextureUpdated(SurfaceTexture s){
  if(!a.live||rx==null||rx.stopped)return;
  long t=android.os.SystemClock.elapsedRealtime();if(t-prev<140)return;
  try{
   if(view.getBitmap(sample)==null)return;
   sample.getPixels(pixels,0,W,0,0,W,H);prev=t;
   a.recorder.see(pixels,W,H,t,board,cols,a.run);
   boolean now=a.pane.size!=null&&a.pane.size.maybeCut(pixels,W,H);if(now!=cut){cut=now;a.updateSize();}
   if(a.original){a.lastFrame=t;invalidate();return;}
   Locator.Grid detected=null;
   if(auto){
    detected=locator.locate(pixels);
    if(!tracker.see(detected)){
     if(tracker.hold)return;
     boolean lost=board!=null;
     board=null;samples=null;tip=null;a.last=null;
     if(lost||previous==null&&a.lastFrame==0){
      a.info();a.say("전체 화면에서 퍼즐판을 찾고 있습니다.");
     }
     if(a.run&&t-a.started>13000)a.halt("판을 찾지 못해 중지했습니다. 격자를 확인하세요.");
     a.lastFrame=t;invalidate();return;
    }
    Locator.Grid g=tracker.lock;
    if(board==null){
     boolean changed=previous!=null&&!previous.same(g);
     boolean fresh=previous==null;Locator.Grid was=previous;
     previous=g;cols=g.cols;rows=g.rows;box.set(g.left,g.top,g.right(),g.bottom());drag=-1;
     if(changed&&a.run&&!g.contains(was))a.halt("판이 바뀌어 멈췄습니다. 새 격자를 확인한 뒤 시작하세요.");
     else if(changed||fresh)a.say(a.firstOK&&a.lastOK?"새 격자를 확인하고 한 수를 시험하세요.":"격자가 블록에 맞으면 포인터에서 두 위치를 확인하세요.");
     else if(a.run)a.say("퍼즐판이 멈출 때까지 기다립니다.");
     else a.say("격자를 확인하세요. 특수 블록은 눌러서 등록합니다.");
     a.info();
    }
   }else if(board==null)a.say("격자에서 칸 수를 정하고 민트색 모서리를 퍼즐판에 맞추세요.");
   samples=new float[cols*rows][];
   for(int i=0;i<samples.length;i++)samples[i]=read(i);
   char[] was=board;
   board=shapes.read(samples,detected==null?null:detected.placed(tracker.lock));
   Shapes.keepPower(board,was,samples);
   tiles=locator.tiles(pixels,box.left,box.top,box.width(),box.height(),cols,rows);
   a.scan(board,t);invalidate();
  }catch(RuntimeException ex){notice("화면 분석 중단 · 수신을 다시 시작하세요.",true);}
 }
 public boolean onSurfaceTextureDestroyed(SurfaceTexture s){if(rx!=null)close();return true;}
 static float clamp(float x,float l,float h){return Math.max(l,Math.min(h,x));}
 float[] read(int k){
  float[] f=new float[147];int n=0;
  for(int j=-3;j<=3;j++)for(int i=-3;i<=3;i++){
   int x=(int)clamp((box.left+(k%cols+.5f+i*.103f)*box.width()/cols)*W,0,W-1);
   int y=(int)clamp((box.top+(k/cols+.5f+j*.103f)*box.height()/rows)*H,0,H-1);
   int c=pixels[y*W+x];f[n++]=Color.red(c);f[n++]=Color.green(c);f[n++]=Color.blue(c);
  }return f;
 }
 float px(int i){return (box.left+(i%cols+.5f)*box.width()/cols)*getWidth();}
 float py(int i){return (box.top+(i/cols+.5f)*box.height()/rows)*getHeight();}
 float[] mark; // where the finger went down and came up, as shares of the picture
 protected void onDraw(Canvas c){
  scene(c);
  float[] m=mark;if(m==null)return;
  float w=getWidth(),h=getHeight();
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(a.dp(3));paint.setColor(0xFFFF7BD5);
  c.drawCircle(m[0]*w,m[1]*h,a.dp(14),paint);
  if(m[0]!=m[2]||m[1]!=m[3])c.drawLine(m[0]*w,m[1]*h,m[2]*w,m[3]*h,paint);
  paint.setStyle(Paint.Style.FILL);
 }
 private float downX,downY;private boolean held;
 private boolean finger(MotionEvent e){
  int what=e.getActionMasked();
  if(what==0){downX=e.getX();downY=e.getY();held=true;}
  else if(what==MotionEvent.ACTION_CANCEL||what==MotionEvent.ACTION_POINTER_DOWN)held=false;
  else if(what==1&&held){
   held=false;float w=getWidth(),h=getHeight(),dx=e.getX()-downX,dy=e.getY()-downY;int k=Pace.kind(dx,dy,a.dp(14));
   float x=clamp(downX/w,0,1),y=clamp(downY/h,0,1);
   a.touch(x,y,k==1?clamp(e.getX()/w,0,1):x,k==2?clamp(e.getY()/h,0,1):y);
  }
  return true;
 }
 private void scene(Canvas c){
  if(a.original&&rx!=null&&prev>0)return;
  if(board==null){
   if(auto&&rx!=null&&prev>0)return;
   c.drawColor(Main.BG);paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);
   int cy=getHeight()/2;paint.setColor(Main.MINT);paint.setTextSize(a.dp(20));
   if(rx==null&&!a.discovery.isEmpty()&&!a.mouse.ready()){
    paint.setTextSize(a.dp(18));c.drawText(a.discovery,getWidth()/2,cy-a.dp(38),paint);
    paint.setColor(Main.WHITE);paint.setTextSize(a.dp(15));
    String name=a.deviceName.isEmpty()?"이 갤럭시":a.deviceName;
    String shown=android.text.TextUtils.ellipsize(name,new android.text.TextPaint(paint),Math.max(1,getWidth()-a.dp(32)),android.text.TextUtils.TruncateAt.END).toString();
    c.drawText(shown,getWidth()/2,cy-a.dp(3),paint);
    c.drawText(a.mouse.registered?"마우스 기능 준비됨":"마우스 등록 확인 필요",getWidth()/2,cy+a.dp(29),paint);
    paint.setTextSize(a.dp(13));paint.setColor(Main.MUTED);
    c.drawText("아이폰에서 검색하는 동안 이 화면을 유지하세요.",getWidth()/2,cy+a.dp(60),paint);
    return;
   }
   c.drawText(rx==null?(a.mouse.ready()?"마우스 연결됨":"아이폰 화면 연결"):"방송 대기 중",getWidth()/2,cy-a.dp(24),paint);
   paint.setTextSize(a.dp(15));paint.setColor(Main.WHITE);
   c.drawText(rx==null?"두 기기를 같은 Wi-Fi에 연결하세요.":"Wi-Fi를 다시 눌러 주세요.",getWidth()/2,cy+a.dp(12),paint);
   c.drawText(rx==null?(a.mouse.ready()?"Wi-Fi에서 수신 시작을 누르세요.":"블루투스 연결 후 Wi-Fi를 누르세요."):"주소와 키 보기를 선택하세요.",getWidth()/2,cy+a.dp(40),paint);
   return;
  }
  int w=getWidth(),h=getHeight();RectF r=new RectF(box.left*w,box.top*h,box.right*w,box.bottom*h);
  paint.setStyle(Paint.Style.FILL);paint.setColor(auto?0x18071625:0x76071625);
  c.drawRect(0,0,w,r.top,paint);c.drawRect(0,r.bottom,w,h,paint);c.drawRect(0,r.top,r.left,r.bottom,paint);c.drawRect(r.right,r.top,w,r.bottom,paint);
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(a.dp(2));paint.setColor(Main.MINT);c.drawRect(r,paint);
  paint.setStrokeWidth(1);paint.setColor(0x80FFFFFF);
  for(int i=1;i<cols;i++){float x=r.left+i*r.width()/cols;c.drawLine(x,r.top,x,r.bottom,paint);}
  for(int i=1;i<rows;i++){float y=r.top+i*r.height()/rows;c.drawLine(r.left,y,r.right,y,paint);}
  paint.setStyle(Paint.Style.FILL);
  if(board!=null&&board.length==rows*cols){
   float radius=Math.min(r.width()/cols,r.height()/rows)*.18f;
   int[] colors={0xFFFF574F,0xFF55ACFF,0xFF32F194,0xFFFFD33C,0xFFD979FF};
   for(int i=0;i<board.length;i++){
    float x=px(i),y=py(i);int k=Logic.codes.indexOf(board[i]);
    paint.setColor(0xCB091629);c.drawCircle(x,y,radius+2,paint);
    if(k>=0&&k<5){paint.setColor(colors[k]);c.drawCircle(x,y,radius*.83f,paint);}
    else{paint.setTextSize(radius*1.65f);paint.setTextAlign(Paint.Align.CENTER);paint.setColor(0xFFFFFFFF);c.drawText(""+board[i],x,y+radius*.56f,paint);}
   }
   if(tiles!=null&&tiles.length==board.length){
    paint.setColor(0xFF2FD8FF);paint.setStrokeWidth(a.dp(2));paint.setStyle(Paint.Style.STROKE);
    for(int i=0;i<board.length;i++)if(tiles[i]&&(Logic.basic(board[i])||Logic.power(board[i])))c.drawCircle(px(i),py(i),radius*1.35f,paint);
   }
   if(tip!=null&&tip.b<board.length){
    paint.setColor(0xFFFFE279);paint.setStrokeWidth(a.dp(3));paint.setStyle(Paint.Style.STROKE);
    c.drawLine(px(tip.a),py(tip.a),px(tip.b),py(tip.b),paint);
    for(int i:new int[]{tip.a,tip.b})c.drawCircle(px(i),py(i),radius*2.26f,paint);
   }
  }
  paint.setStyle(Paint.Style.FILL);paint.setColor(Main.MINT);
  if(!auto&&!a.run){c.drawCircle(r.left,r.top,a.dp(8),paint);c.drawCircle(r.right,r.bottom,a.dp(8),paint);}
 }
 public boolean onTouchEvent(MotionEvent e){
  if(a.byTouch)return finger(e);
  if(a.original||board==null||a.run||a.mouse.active)return true;
  float x=e.getX()/getWidth(),y=e.getY()/getHeight();
  switch(e.getActionMasked()){
   case 0:
    drag=-1;
    if(!auto&&Math.hypot((x-box.left)*getWidth(),(y-box.top)*getHeight())<a.dp(17))drag=0;
    else if(!auto&&Math.hypot((x-box.right)*getWidth(),(y-box.bottom)*getHeight())<a.dp(17))drag=1;
    break;
   case 2:
    if(drag==0){box.left=clamp(x,.01f,box.right-.23f);box.top=clamp(y,.01f,box.bottom-.23f);}
    if(drag==1){box.right=clamp(x,box.left+.23f,.99f);box.bottom=clamp(y,box.top+.23f,.99f);}
    if(drag>=0){a.resetCheck();invalidate();}break;
   case 1:
    if(drag<0&&box.contains(x,y)&&samples!=null){
     int col=(int)((x-box.left)*cols/box.width()),row=(int)((y-box.top)*rows/box.height());
     int k=row*cols+col;if(k>=0&&k<samples.length)a.teach(samples[k],k);
    }
    if(drag>=0)a.saveBox();drag=-1;break;
  }return true;
 }
}
