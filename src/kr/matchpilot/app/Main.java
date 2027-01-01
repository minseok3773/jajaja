package kr.matchpilot.app;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.bluetooth.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import java.util.*;
public class Main extends Activity {
 static final int BG=0xff091627,PANEL=0xff193049,MINT=0xff58ebca,WHITE=0xfff6faff,MUTED=0xffc1d5ed,RED=0xffff937f;
 final PairStatus pairing=new PairStatus();
 String discovery="",deviceName="";
 long nextCheck,nextRegister;
 int retries;
 PhoneFinder finder;Mouse mouse;Eye eye;final Recorder recorder=new Recorder(this);Button record,speed,grab;boolean byTouch,grabbed;
 LinearLayout padView;TextView padState;final Pad padTravel=new Pad();int padLevel,padFinger;float padX,padY;long pressed;SharedPreferences prefs;
 final PlayLog log=new PlayLog();long afterAt;
 volatile boolean live;boolean run,once,firstOK,lastOK,guard;int misses;
 // Cells whose move failed twice, with the letter they showed. Probably not ordinary blocks.
 final Map<Integer,Character> banned=new HashMap<>();
 int x1,y1,x2,y2,spent,turns;float baseLight;int baseKnown;
 int[] order=new int[Logic.names.length];boolean[] on=new boolean[order.length];
 TextView msg,bt,status,dimensions;Button play,originalButton;
 VideoPane pane;
 LinearLayout controls,root;Updater updater;
 boolean original;
 void updateSize(){
  ScreenSize s=pane.size;
  if(s==null){dimensions.setText("영상 대기 중");originalButton.setText(original?"돌아가기":"원본 보기");return;}
  dimensions.setText("수신 원본  "+s.w+" × "+s.h+(eye.cut?"\n위아래가 잘려서 들어오는 영상일 수 있습니다. 아이폰 송출 앱에서 전체 화면 맞춤을 확인하세요.":"   ·   화면에 맞춤"));
  originalButton.setText(original?"돌아가기":eye.cut?"잘림 확인":"원본 보기");
 }
 void toggleOriginal(){
  if(byTouch)setTouch(false);
  if(!original&&(eye.rx==null||eye.prev==0||pane.size==null)){toast("아이폰 화면이 연결되면 원본을 볼 수 있습니다.");return;}
  if(!original)halt("원본을 보는 동안 자동 조작을 중지합니다.");
  showOriginal(!original);
 }
 void showOriginal(boolean show){
  if(show==original)return;
  original=show;eye.clearGrid();info();
  originalButton.setTextColor(show?BG:WHITE);originalButton.setBackground(bg(show?MINT:PANEL));
  controls.setVisibility(show?View.GONE:View.VISIBLE);
  dimensions.setVisibility(show?View.VISIBLE:View.GONE);updateSize();
  if(!show)say("격자와 포인터 위치를 확인하세요.");
 }
 public void onBackPressed(){if(original)showOriginal(false);else if(byTouch)touchMode();else super.onBackPressed();}
 Locator.Grid sentGrid;
 float ax,ay,bx,by;
 char[] last,sent;long stableAt,waitUntil,started,lastFrame,acted;
 int dp(int x){return Math.round(getResources().getDisplayMetrics().density*x);}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void share(LinearLayout l,View v,int weight){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,weight);p.setMargins(dp(3),dp(3),dp(3),dp(3));l.addView(v,p);}
 TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);t.setPadding(dp(4),dp(3),dp(4),dp(3));return t;}
 GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(13));return d;}
 Button btn(String s,int color,Runnable f){Button b=new Button(this);b.setText(s);b.setTextSize(15);b.setAllCaps(false);b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextColor(color==PANEL?WHITE:BG);b.setBackground(bg(color));b.setMinHeight(dp(45));b.setMinimumHeight(dp(45));b.setPadding(dp(3),dp(3),dp(3),dp(3));b.setOnClickListener(v->f.run());return b;}
 String version(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(PackageManager.NameNotFoundException e){return "";}}
 void saveShapes(){prefs.edit().putString("shapes",eye.shapes.save()).apply();last=null;}
 void clearShapes(){
  if(eye.shapes.size()==0){say("등록한 모양이 없습니다.");return;}
  new AlertDialog.Builder(this).setTitle("등록한 모양을 모두 지울까요?").setMessage("저장된 예시 "+eye.shapes.size()+"개를 지우고 기본 색상 인식으로 돌아갑니다.")
   .setPositiveButton("지우기",(d,i)->{eye.shapes.clear();saveShapes();say("등록한 모양을 지웠습니다.");}).setNegativeButton("취소",null).show();
 }
 void say(String s){msg.setText(s);}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 AlertDialog dialog(String title,LinearLayout l){ScrollView sc=new ScrollView(this);sc.addView(l);l.setPadding(dp(16),dp(8),dp(16),dp(12));return new AlertDialog.Builder(this).setTitle(title).setView(sc).setPositiveButton("닫기",null).show();}
 void menu(String title,String[] list,java.util.function.IntConsumer f){new AlertDialog.Builder(this).setTitle(title).setItems(list,(d,i)->f.accept(i)).show();}
 void read(){
  prefs=getSharedPreferences("pilot",0);
  x1=prefs.getInt("x1",32);y1=prefs.getInt("y1",195);x2=prefs.getInt("x2",346);y2=prefs.getInt("y2",510);spent=prefs.getInt("spent",0);
  ax=prefs.getFloat("ax",0);ay=prefs.getFloat("ay",0);bx=prefs.getFloat("bx",0);by=prefs.getFloat("by",0);
  firstOK=prefs.getBoolean("firstOK",false);lastOK=prefs.getBoolean("lastOK",false);
  if(prefs.getInt("ruleSet",1)<2){
   SharedPreferences.Editor e=prefs.edit();
   for(int i=0;i<order.length;i++)e.remove("ord"+i).remove("on"+i);
   e.putInt("ruleSet",2).apply();
  }
  for(int i=0;i<order.length;i++){order[i]=prefs.getInt("ord"+i,Logic.first[i]);on[i]=prefs.getBoolean("on"+i,true);}
 }
  public void onWindowFocusChanged(boolean focus){
  super.onWindowFocusChanged(focus);
  if(!focus&&run)halt("다른 창이 열려 중지했습니다.");
  else if(!focus&&mouse.down)halt("다른 창이 열려 누르기를 놓았습니다.");
 }
 public void onCreate(Bundle b){
  super.onCreate(b);read();mouse=new Mouse(this);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  root=col();root.setBackgroundColor(BG);root.setPadding(dp(12),dp(8),dp(12),dp(10));
  root.setOnApplyWindowInsetsListener((v,in)->{v.setPadding(dp(12)+in.getSystemWindowInsetLeft(),dp(6)+in.getSystemWindowInsetTop(),dp(12)+in.getSystemWindowInsetRight(),dp(8)+in.getSystemWindowInsetBottom());return in;});
  LinearLayout top=row();TextView name=label("매치파일럿",18,WHITE);name.setTypeface(Typeface.DEFAULT_BOLD);share(top,name,10);
  bt=label("연결 대기",13,MINT);bt.setGravity(Gravity.CENTER);share(top,bt,7);
  originalButton=btn("원본 보기",PANEL,this::toggleOriginal);originalButton.setTextSize(14);share(top,originalButton,8);
  share(top,btn("도움말",PANEL,this::help),7);root.addView(top);
  VideoPane frame=pane=new VideoPane(this);TextureView view=new TextureView(this);eye=new Eye(this,view);
  eye.auto=prefs.getBoolean("autoGrid",true);eye.shapes.load(prefs.getString("shapes",null));
  eye.cols=prefs.getInt("cols",9);eye.rows=prefs.getInt("rows",9);
  eye.box.set(prefs.getFloat("wifileft",.045f),prefs.getFloat("wifitop",.29f),prefs.getFloat("wifiright",.955f),prefs.getFloat("wifibottom",.71f));
  frame.addView(view);frame.addView(eye);root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
  dimensions=label("",14,MINT);dimensions.setGravity(Gravity.CENTER);dimensions.setVisibility(View.GONE);root.addView(dimensions);
  controls=col();root.addView(controls);
  status=label("",14,MINT);controls.addView(status);info();
  msg=label("먼저 블루투스를 연결하고 Wi-Fi 화면 수신을 켜세요.",15,WHITE);msg.setLines(2);controls.addView(msg);
  LinearLayout r=row();share(r,btn("연결",PANEL,this::connect),1);share(r,btn("Wi-Fi",PANEL,this::wifi),1);share(r,btn("격자",PANEL,this::grid),1);share(r,btn("포인터",PANEL,this::calibrate),1);share(r,btn("규칙",PANEL,this::rules),1);controls.addView(r);
  r=row();share(r,btn("골드 기록",PANEL,this::budget),3);share(r,btn("한 수",PANEL,()->start(true)),2);
  play=btn("자동 플레이",MINT,()->{if(run||mouse.active)halt("직접 중지했습니다.");else start(false);});share(r,play,5);controls.addView(r);
  r=row();speed=btn("포인터 속도 "+mouse.level,PANEL,this::speed);share(r,speed,1);share(r,btn("터치패드",PANEL,this::touchMode),1);record=btn("녹화",PANEL,this::record);share(r,record,1);controls.addView(r);
  padLevel=Pad.level(prefs.getInt("padLevel",Pad.NORMAL));padView=padPanel();padView.setVisibility(View.GONE);root.addView(padView);padLook();
  setContentView(root);
  if(!allowed()||!modePermission())ask();
  updater=new Updater(this);updater.open();
  root.postDelayed(new Runnable(){public void run(){
    if(isDestroyed())return;
    if(run&&SystemClock.elapsedRealtime()-lastFrame>1500)halt("수신 영상이 멈춰 중지했습니다.");
    if(live&&SystemClock.elapsedRealtime()>=nextCheck){
     nextCheck=SystemClock.elapsedRealtime()+900;refreshDiscovery();
    }
    if(byTouch)padLook();
    if(recorder.on){
     long s=(SystemClock.elapsedRealtime()-recorder.begun)/1000;
     record.setText(String.format(Locale.US,"녹화 중 %d:%02d",s/60,s%60));
     if(s*1000>=Recorder.LONGEST)stopRecord();
    }
    root.postDelayed(this,350);
  }},350);
 }
 String[] permissions(){return Build.VERSION.SDK_INT>=31?new String[]{"android.permission.BLUETOOTH_CONNECT","android.permission.BLUETOOTH_ADVERTISE"}:new String[]{};}
 boolean allowed(){for(String p:permissions())if(checkSelfPermission(p)!=PackageManager.PERMISSION_GRANTED)return false;return true;}
 boolean modePermission(){
  return Build.VERSION.SDK_INT<31||checkSelfPermission("android.permission.BLUETOOTH_SCAN")==PackageManager.PERMISSION_GRANTED;
 }
 void ask(){if(Build.VERSION.SDK_INT>=31)requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT","android.permission.BLUETOOTH_ADVERTISE","android.permission.BLUETOOTH_SCAN"},1);}
 void refreshDiscovery(){
  if(!live||isDestroyed()||bt==null)return;
  long now=SystemClock.elapsedRealtime();
  String old=discovery;
  boolean enabled=allowed()&&mouse.adapter!=null&&mouse.adapter.isEnabled();
  int mode=PairStatus.UNKNOWN;
  if(enabled){
   try{
    if(modePermission())mode=mouse.adapter.getScanMode()==BluetoothAdapter.SCAN_MODE_CONNECTABLE_DISCOVERABLE?PairStatus.VISIBLE:PairStatus.HIDDEN;
    if(deviceName.isEmpty()){
     String n=mouse.adapter.getName();if(n!=null)deviceName=n;
    }
   }catch(SecurityException ignored){mode=PairStatus.UNKNOWN;}
  }
  if(enabled&&mode==PairStatus.VISIBLE&&!mouse.registered&&!mouse.pending&&hasWindowFocus()&&retries<3&&now>=nextRegister){
   retries++;nextRegister=now+2100;mouse.init();
  }
  discovery=(!enabled||mouse.ready()||pairing.result<0&&mode!=PairStatus.VISIBLE)?"":pairing.title(mode,mouse.registered,false,now);
  if(!discovery.equals(old)){eye.invalidate();btUpdate();}
 }
 
 public void onRequestPermissionsResult(int request,String[] p,int[] r){super.onRequestPermissionsResult(request,p,r);if(!allowed())say("근처 기기 권한이 필요합니다. 연결을 눌러 재시도하세요.");else{if(live){mouse.init();}btUpdate();}}
 protected void onResume(){
  super.onResume();live=true;nextCheck=0;
  if(allowed())mouse.init();
  btUpdate();refreshDiscovery();if(updater!=null)updater.resume();
 }
 protected void onPause(){
  live=false;
  if(run||mouse.active||mouse.down)halt("앱을 벗어나 조작을 멈췄습니다.");
  super.onPause();
 }
 protected void onStop(){
  if(finder!=null&&finder.target==null)finder.close();
  if(PairStatus.closeReceiver(true,eye.rx!=null))eye.close();
  super.onStop();
 }
 protected void onDestroy(){stopRecord();recorder.io.shutdown();if(finder!=null)finder.close();mouse.close();super.onDestroy();}
 public boolean onKeyDown(int k,KeyEvent e){if((run||mouse.active)&&(k==24||k==25||k==4)){halt("긴급 정지");return true;}return super.onKeyDown(k,e);}
 void saveCheck(){prefs.edit().putBoolean("firstOK",firstOK).putBoolean("lastOK",lastOK).apply();if(firstOK&&lastOK)keepPlace();}
 // The phone turns pointer speed into distance, so every speed has its own confirmed position.
 void keepPlace(){prefs.edit().putString("place"+mouse.level,x1+","+y1+","+x2+","+y2+","+ax+","+ay+","+bx+","+by+","+prefs.getInt("calW",0)+","+prefs.getInt("calH",0)).apply();}
 boolean findPlace(){
  String[] v=prefs.getString("place"+mouse.level,"").split(",");if(v.length!=10)return false;
  try{
   int a=Integer.parseInt(v[0]),b=Integer.parseInt(v[1]),c=Integer.parseInt(v[2]),d=Integer.parseInt(v[3]);
   float e=Float.parseFloat(v[4]),f=Float.parseFloat(v[5]),g=Float.parseFloat(v[6]),h=Float.parseFloat(v[7]);
   int w=Integer.parseInt(v[8]),high=Integer.parseInt(v[9]);
   if(pane.size!=null&&w>0&&(w!=pane.size.w||high!=pane.size.h))return false;
   prefs.edit().putInt("calW",w).putInt("calH",high).apply();
   x1=a;y1=b;x2=c;y2=d;ax=e;ay=f;bx=g;by=h;
  }catch(NumberFormatException e){return false;}
  prefs.edit().putInt("x1",x1).putInt("x2",x2).putInt("y1",y1).putInt("y2",y2).putFloat("ax",ax).putFloat("ay",ay).putFloat("bx",bx).putFloat("by",by).apply();
  return true;
 }
 void speed(){
  halt("포인터 속도를 고르세요.");
  int old=mouse.level;int[] pick={old};
  LinearLayout l=col();
  TextView now=label("",22,MINT);now.setGravity(Gravity.CENTER);l.addView(now);
  SeekBar bar=new SeekBar(this);bar.setMax(Pace.STEP.length-1);l.addView(bar,new LinearLayout.LayoutParams(-1,dp(48)));
  Runnable show=()->{now.setText(pick[0]+" / "+Pace.STEP.length+(pick[0]==Pace.NORMAL?"  ·  기본":""));if(bar.getProgress()!=pick[0]-1)bar.setProgress(pick[0]-1);};
  bar.setProgress(old-1);
  bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean user){pick[0]=n+1;show.run();}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });
  LinearLayout r=row();
  share(r,btn("− 느리게",PANEL,()->{pick[0]=Pace.level(pick[0]-1);show.run();}),1);
  share(r,btn("＋ 빠르게",PANEL,()->{pick[0]=Pace.level(pick[0]+1);show.run();}),1);l.addView(r);show.run();
  l.addView(label("아이폰은 포인터가 빠를수록 더 멀리 보냅니다. 그래서 처음 쓰는 속도에서는 두 칸의 위치를 다시 맞춰야 합니다. 한 번 맞춘 속도는 기억하므로 다시 골라도 맞출 필요가 없습니다. 아이폰의 추적 속도를 바꿨다면 새로 맞추세요. 너무 빠르면 위치가 어긋날 수 있습니다.",15,WHITE));
  ScrollView sc=new ScrollView(this);sc.addView(l);l.setPadding(dp(16),dp(8),dp(16),dp(12));
  new AlertDialog.Builder(this).setTitle("포인터 속도").setView(sc).setNegativeButton("취소",null).setPositiveButton("이 속도로 바꾸기",(d,i)->{
   if(pick[0]==old)return;
   if(firstOK&&lastOK)keepPlace();
   mouse.level=pick[0];prefs.edit().putInt("speed",mouse.level).apply();speed.setText("포인터 속도 "+mouse.level);
   firstOK=lastOK=findPlace();saveCheck();last=null;info();
   if(firstOK)say("속도 "+mouse.level+"에서 맞춘 위치를 불러왔습니다. 한 수를 시험하세요.");
   else need("속도 "+mouse.level+"의 위치를 맞춰야 합니다","판이 보이는 상태에서 포인터를 열고, 두 칸 모두 위치 시험과 중심 일치 확인을 하세요.","포인터 열기",()->play.postDelayed(this::calibrate,300));
  }).show();
 }
 void record(){
  if(recorder.on){stopRecord();return;}
  if(recorder.closing){toast("녹화를 저장하는 중입니다.");return;}
  if(!Recorder.supported()){toast("안드로이드 10 이상에서 녹화할 수 있습니다.");return;}
  if(!recorder.any()||run){startRecord();return;}
  menu("녹화",new String[]{"새로 녹화","마지막 녹화 보기와 공유"},i->{if(i==0)startRecord();else recordDone();});
 }
 void startRecord(){
  if(eye.rx==null||eye.prev==0||SystemClock.elapsedRealtime()-eye.prev>1500){need("아이폰 화면이 들어오지 않습니다","화면이 보이는 상태에서 녹화를 시작하세요.","Wi-Fi 열기",this::wifi);return;}
  if(!prefs.getBoolean("recordOK",false)){
   new AlertDialog.Builder(this).setTitle("아이폰 화면 녹화").setMessage("아이폰에 보이는 화면이 모두 녹화됩니다. 알림과 대화 내용도 찍히니 게임을 연 뒤에 시작하고, 스트림 키나 비밀번호가 보이는 화면은 피하세요. 소리는 녹음하지 않습니다.\n\n파일은 이 갤럭시의 갤러리에만 저장됩니다. 직접 보내기 전에는 밖으로 나가지 않습니다. 한 번에 10분까지 녹화합니다.")
    .setPositiveButton("녹화 시작",(d,i)->{prefs.edit().putBoolean("recordOK",true).apply();startRecord();}).setNegativeButton("취소",null).show();return;
  }
  recorder.start();record.setTextColor(BG);record.setBackground(bg(RED));record.setText("녹화 중 0:00");
  toast("녹화를 시작했습니다. 아이폰에서 직접 플레이해도 됩니다.");
 }
 void stopRecord(){
  if(!recorder.on)return;
  recorder.stop(()->{
   if(isDestroyed())return;
   if(!recorder.any()){toast("녹화를 저장하지 못했습니다. 저장 공간을 확인하세요.");return;}
   if(run||!live||!hasWindowFocus())toast("녹화를 갤러리에 저장했습니다.");else recordDone();
  });
  record.setText("녹화");record.setTextColor(WHITE);record.setBackground(bg(PANEL));
 }
 void recordDone(){
  halt("녹화를 저장했습니다.");
  LinearLayout l=col();
  l.addView(label("장면 사진 "+recorder.photos.size()+"장 · 영상 "+(recorder.video==null?"없음":"1개"),18,MINT));
  l.addView(label("갤러리의 MatchPilot 앨범에 저장했습니다. 장면 사진에는 판이 바뀔 때마다의 모습과 앱이 읽은 글자가 함께 들어 있습니다. 보내기 전에 개인 정보가 찍히지 않았는지 확인하세요.",15,WHITE));
  l.addView(label("쓰던 대화에 올리려면 대화창의 첨부 버튼에서 MatchPilot 앨범을 고르세요. 장면 사진을 먼저 보내면 됩니다.",15,WHITE));
  if(!recorder.photos.isEmpty())l.addView(btn("장면 사진 공유",MINT,()->send(new ArrayList<>(recorder.photos),"image/jpeg")));
  if(recorder.video!=null)l.addView(btn("영상 공유",PANEL,()->send(new ArrayList<>(Collections.singletonList(recorder.video)),"video/mp4")));
  l.addView(label("다른 앱으로 넘어가면 화면 수신이 끊깁니다. 돌아와서 Wi-Fi를 다시 켜세요.",14,MUTED));
  dialog("녹화 저장 완료",l);
 }
 void send(ArrayList<android.net.Uri> files,String type){
  Intent i=new Intent(files.size()>1?Intent.ACTION_SEND_MULTIPLE:Intent.ACTION_SEND).setType(type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  if(files.size()>1)i.putParcelableArrayListExtra(Intent.EXTRA_STREAM,files);else i.putExtra(Intent.EXTRA_STREAM,files.get(0));
  startActivity(Intent.createChooser(i,"녹화 공유"));
 }
 void resetCheck(){firstOK=lastOK=false;saveCheck();SharedPreferences.Editor e=prefs.edit();for(int i=1;i<=Pace.STEP.length;i++)e.remove("place"+i);e.apply();last=null;eye.tip=null;info();}
 void saveBox(){RectF b=eye.box;prefs.edit().putFloat("wifileft",b.left).putFloat("wifiright",b.right).putFloat("wifitop",b.top).putFloat("wifibottom",b.bottom).putInt("cols",eye.cols).putInt("rows",eye.rows).apply();}
 void info(){status.setText((eye.auto&&eye.tracker.lock==null?"판 탐색 중":(eye.auto?"자동 ":"수동 ")+eye.cols+"×"+eye.rows)+" · "+(run?"실행 중  "+turns+"수":firstOK&&lastOK?"위치 확인됨":"위치 확인 필요")+" · "+String.format(Locale.US,"%,d / 2,800 G",spent));}
 void btUpdate(){bt.setText(!allowed()?"권한 필요":mouse.ready()?"연결됨":mouse.registered?"연결 준비됨":"연결 대기");}
 void off(String s){resetCheck();halt(s);}
 void halt(String s){mouse.cancel();grabbed=false;padLook();if(run)log.add("끝 "+s);run=false;sent=null;eye.tip=null;eye.invalidate();play.setText("자동 플레이");play.setBackground(bg(MINT));info();say(s);}
 void help(){
  if(run||mouse.active)halt("도움말을 열어 멈췄습니다.");

  LinearLayout l=col();
  for(String s:new String[]{"아이폰은 화면을 보내고 갤럭시는 블루투스 마우스 역할을 합니다. 이 앱은 시험판입니다. 자동 플레이는 운영사 제재 대상이 될 수 있습니다.",
  "게임 위아래가 잘릴 때","원본 보기는 수신한 영상 전체를 회색 테두리 안에 표시합니다. 원본에서도 상단이나 하단이 빠지면 아이폰 송출 화면을 확인하세요. 이미 잘려서 전송된 부분은 복원할 수 없습니다. 버튼이 잘림 확인으로 바뀌면 홈 버튼 없는 아이폰의 화면보다 짧은 영상이 들어온다는 뜻입니다.",
  "아이폰 송출 설정","화면 맞춤 옵션이 있으면 전체가 보이게 조정하세요. PRISM Live Studio에서는 스크린캐스트 › 화면 설정 › 장면 편집에서 세로 방향을 선택하고 화면 전체를 방송 영역 안에 넣으세요. 양쪽에 여백이 있어도 됩니다. 내 갤럭시의 Custom RTMP만 선택하세요.",
  "1   연결","아이폰에서 AssistiveTouch를 켠 다음 설정 첫 화면의 Bluetooth 메뉴로 돌아오세요. 갤럭시에서 연결 › 갤럭시에서 아이폰 찾기를 눌러 내 아이폰을 선택합니다. 번호가 일치하면 양쪽에서 승인하세요.",
  "2   Wi-Fi 화면 공유","개인 Wi-Fi에 두 기기를 연결하고 이 앱의 Wi-Fi › 수신 시작을 누르세요. 아이폰의 ScreenStream 앱에서 Custom RTMP를 선택하고 Wi-Fi를 다시 눌러 주소와 키 보기를 선택한 뒤 입력하세요. 다른 방송 대상은 끄세요. 마이크는 끄고 세로 H.264로 화면 방송을 시작하세요. 방송 중 기기 전체 화면이 전달됩니다.",
  "3   전체 화면 자동 인식","아이폰에서 게임을 열면 전체 화면에서 블록 간격과 위치를 찾습니다. 민트색 격자와 블록 중심을 확인하세요. ?는 제외합니다. 판이 가려지거나 일부만 잡히면 격자 › 수동 설정을 이용하세요.",
  "4   블록과 포인터","특수 블록 또는 잘못 인식한 칸을 눌러 모양을 등록하세요. L 라이트볼 · T TNT · P 프로펠러 · R 로켓 · X 목표. 종류마다 최근 예시 4개까지 저장하며 앱을 다시 열어도 유지합니다. 로켓처럼 방향이나 색이 다른 모양은 각각 등록하세요. 로켓·TNT·프로펠러·라이트볼은 기본 모양이 들어 있어 자동으로 구분합니다. 연꽃 통, 통나무와 말 조각, 잠수 헬멧, 보라색 구슬 더미, 줄무늬 지붕 가게는 목표 장애물 X로 표시합니다. 기본 모양으로 확인된 칸은 잘못 등록되지 않도록 바꿀 수 없습니다. 다르게 표시되면 칸을 눌러 직접 등록하세요. 같은 색 블록과 모양이 크게 다른 칸은 ?로 제외합니다.",
  "포인터에서 표시한 두 칸의 중심을 직접 확인합니다. 한 수를 먼저 시험한 뒤 자동 플레이를 누르세요. 같은 연결에서 판이 바뀌면 격자와 포인터 위치를 확인하고 다시 시작하세요.",
  "5   플레이 기록","한 수나 자동 플레이로 움직인 판의 글자와 선택한 수를 기억합니다. 화면 사진, 주소와 키, 기기 이름은 넣지 않습니다. 아래 버튼을 눌러 직접 공유할 때만 밖으로 나가며 앱을 종료하면 지워집니다.",
  "6   포인터 속도와 녹화","포인터 속도는 1부터 10까지 고릅니다. 처음 쓰는 속도에서는 두 칸의 위치를 다시 맞추고, 맞춘 위치는 속도마다 기억합니다. 녹화를 누르면 받은 화면을 영상과 장면 사진으로 갤러리의 MatchPilot 앨범에 저장합니다. 앱이 잘못 읽는 판은 녹화를 켠 채 아이폰에서 직접 플레이한 뒤 장면 사진을 보내세요. 파일은 직접 공유할 때만 밖으로 나갑니다.",
  "7   터치패드","터치패드를 열고 아이폰을 보면서 넓은 칸을 문지르면 포인터가 따라 움직입니다. 원하는 곳에서 클릭을 누르면 아이폰을 터치한 것과 같습니다. 블록을 옮길 때는 블록 위에서 잡고 끌기를 누르고 문지른 다음 놓기를 누르세요. 클릭을 누른 채 다른 손가락으로 문질러도 됩니다. 위치를 맞추지 않아도 쓸 수 있으며, 열려 있는 동안 퍼즐판 인식은 쉽니다.",
  "8   자동 업데이트","앱을 열 때 새 버전이 있으면 받아서 설치합니다. 설치가 끝나면 앱이 닫히니 다시 여세요. 연결과 위치 설정은 그대로 남습니다. 플레이나 화면 수신 중에는 설치하지 않습니다. 공개 저장소에서 설치 파일만 받으며 기기나 사용자 정보는 보내지 않습니다.",
  "9   멈추기","중지 또는 공기계 음량 버튼으로 멈춥니다. 화면 방송은 아이폰에서 따로 종료하세요. 광고나 골드 사용은 아이폰에서 직접 진행하세요. 공기계는 광고를 재생하거나 골드를 결제하지 않습니다. 화면 오인식에 대비해 지켜보며 사용하세요."})
   l.addView(label(s,s.length()<20?18:15,s.length()<20?MINT:WHITE));
  l.addView(btn("플레이 기록 공유 · "+log.lines.size()+"줄",PANEL,this::shareLog));
  AlertDialog[] self=new AlertDialog[1];
  l.addView(btn("새 버전 확인 · 지금 "+version(),PANEL,()->{self[0].dismiss();play.postDelayed(()->updater.check(true),400);}));
  self[0]=dialog("처음 사용하는 방법",l);
 }
 void shareLog(){
  if(log.lines.isEmpty()){toast("아직 기록이 없습니다. 한 수 또는 자동 플레이 뒤에 공유하세요.");return;}
  startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,log.text(version())),"플레이 기록 공유"));
 }
 // Made once on this phone and kept, so the sending app can store it.
 String streamKey(){
  String key=prefs.getString("streamKey","");
  if(!key.matches("[0-9]{8}")){key=Receiver.newKey();prefs.edit().putString("streamKey",key).apply();}
  return key;
 }
 void pointerTest(){
  if(!mouse.ready()){need("블루투스 마우스가 연결되지 않았습니다","먼저 아이폰과 연결해야 합니다.","연결하기",this::connect);return;}
  if(mouse.active)return;
  halt("아이폰 화면을 보세요.");
  LinearLayout l=col();
  l.addView(label("1   손으로 움직여 보기",17,MINT));
  l.addView(label("아래 칸을 손가락으로 문지르면서 아이폰의 작은 동그라미를 보세요.",15,WHITE));
  TextView pad=label("여기를 문지르세요",17,MUTED);pad.setGravity(Gravity.CENTER);pad.setBackground(bg(PANEL));
  l.addView(pad,new LinearLayout.LayoutParams(-1,dp(170)));
  float[] at=new float[4]; // last x, last y, waiting x, waiting y
  pad.setOnTouchListener((v,e)->{
   v.getParent().requestDisallowInterceptTouchEvent(true);
   if(e.getActionMasked()==MotionEvent.ACTION_MOVE){
    at[2]+=(e.getX()-at[0])*1.2f;at[3]+=(e.getY()-at[1])*1.2f;
    int x=(int)at[2],y=(int)at[3];
    if(x!=0||y!=0){mouse.nudge(0,x,y);at[2]-=x;at[3]-=y;}
   }
   at[0]=e.getX();at[1]=e.getY();return true;
  });
  l.addView(label("2   자동으로 좌우 움직이기",17,MINT));
  LinearLayout r=row();
  share(r,btn("천천히",PANEL,()->mouse.sway(8,18,()->{})),1);
  share(r,btn("보통",PANEL,()->mouse.sway(20,18,()->{})),1);
  share(r,btn("크게",PANEL,()->mouse.sway(60,30,()->{})),1);l.addView(r);
  TextView state=label("",14,MINT);l.addView(state);
  AlertDialog[] self=new AlertDialog[1];
  l.addView(btn("안 움직임 · 다른 신호 방식으로 바꾸기",PANEL,()->{self[0].dismiss();mouseKind();}));
  l.addView(btn("안 움직일 때 확인할 것",PANEL,this::pointerHelp));
  AlertDialog dlg=self[0]=dialog("포인터 움직임 시험",l);
  dlg.setOnDismissListener(d->mouse.cancel());
  state.post(new Runnable(){public void run(){
   if(!dlg.isShowing()||isDestroyed())return;
   state.setText((mouse.ready()?"연결됨":"연결 끊김")+(mouse.active?" · 움직이는 중":"")+"\n"+mouse.detail());
   state.postDelayed(this,300);
  }});
 }
 void mouseKind(){
  LinearLayout l=col();
  l.addView(label("하나씩 바꿔 시험합니다. 바꾼 뒤에는 양쪽 블루투스에서 서로를 지우고 다시 연결해야 합니다.",16,WHITE));
  AlertDialog[] self=new AlertDialog[1];
  for(int i=0;i<MouseFormat.COUNT;i++){
   int k=i;boolean now=k==mouse.kind;
   l.addView(btn(MouseFormat.NAME[k]+(now?"  ·  사용 중":""),now?MINT:PANEL,()->{
    self[0].dismiss();if(now)return;
    off("신호 방식을 바꿨습니다. 다시 페어링하세요.");mouse.use(k);
    need("이제 양쪽에서 연결을 지우세요","1. 아이폰 설정 › Bluetooth › 갤럭시 옆 ⓘ › 이 기기 지우기\n2. 갤럭시 블루투스 설정에서 아이폰 등록 해제\n3. 매치파일럿으로 돌아와 연결 › 갤럭시에서 아이폰 찾기","갤럭시 블루투스 설정 열기",()->startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)));
   }));
  }
  self[0]=dialog("마우스 신호 방식",l);
 }
 void pointerHelp(){
  LinearLayout l=col();
  for(String s:new String[]{"1   AssistiveTouch 켜기","아이폰 설정 › 손쉬운 사용 › 터치 › AssistiveTouch를 켭니다. 꺼져 있으면 포인터가 나오지 않습니다.",
   "2   마우스로 인식됐는지 보기","AssistiveTouch 화면을 아래로 내려 기기 메뉴를 엽니다. 연결된 기기에 갤럭시가 없으면 아이폰이 마우스로 받아들이지 않은 상태입니다.",
   "3   양쪽에서 연결 지우기","앱에서 마우스 신호 방식이 바뀌면 반드시 필요합니다. 아이폰 설정 › Bluetooth에서 갤럭시 이름 옆 ⓘ를 누르고 이 기기 지우기를 선택합니다. 갤럭시의 블루투스 설정에서도 아이폰을 등록 해제합니다. 마우스가 아닌 일반 기기로 저장되어 있으면 연결됨으로 나와도 움직이지 않을 수 있습니다.",
   "4   매치파일럿에서 다시 연결하기","아이폰의 Bluetooth 화면을 열어 둔 채 매치파일럿에서 연결 › 갤럭시에서 아이폰 찾기를 누릅니다. 번호가 같으면 양쪽에서 승인한 뒤 움직임 시험을 다시 하세요."})
   l.addView(label(s,s.length()<20?17:15,s.length()<20?MINT:WHITE));
  l.addView(btn("갤럭시 블루투스 설정 열기",PANEL,()->startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))));
  dialog("포인터가 움직이지 않을 때",l);
 }
 void wifi(){
  halt("Wi-Fi 화면 수신 · 같은 개인 네트워크에서만 사용하세요.");
  LinearLayout l=col();
  if(eye.rx==null){
   l.addView(label("아이폰에서 전체 화면이 전송됩니다. 이 연결은 암호화되지 않습니다. 신뢰하는 개인 Wi-Fi만 사용하고 알림 미리보기를 끄세요.",16,WHITE));
   l.addView(label("먼저 블루투스를 연결한 뒤 수신을 시작하세요. 아이폰의 ScreenStream 앱에서 Custom RTMP를 선택하세요. 외부 방송 대상은 선택하지 마세요.",15,MUTED));
   Button go=btn("수신 시작",MINT,()->{});l.addView(go);
   l.addView(label("스트림 키는 이 갤럭시에서 고정됩니다. 다른 사람에게 보였을 때만 새로 만드세요.",15,MUTED));
   l.addView(btn("스트림 키 새로 만들기",PANEL,()->{prefs.edit().putString("streamKey",Receiver.newKey()).apply();toast("새 키를 만들었습니다. 송출 앱에도 다시 입력하세요.");}));
   AlertDialog dlg=dialog("아이폰 화면 받기",l);
   go.setOnClickListener(v->{dlg.dismiss();eye.listen();});
  }else{
   Receiver current=eye.rx;
   TextView url=label("서버 주소와 키를 숨겼습니다.",16,WHITE);
   TextView key=label("캡처 전에는 숨김 상태를 확인하세요.",15,MUTED);
   l.addView(url);l.addView(key);
   Button toggle=btn("주소와 키 보기",MINT,()->{});l.addView(toggle);
   Runnable hide=()->{
    url.setText("서버 주소와 키를 숨겼습니다.");key.setText("캡처 전에는 숨김 상태를 확인하세요.");
    toggle.setText("주소와 키 보기");toggle.setSelected(false);
   };
   toggle.setOnClickListener(v->{
    toggle.removeCallbacks(hide);
    if(toggle.isSelected()||current!=eye.rx||current.stopped){hide.run();return;}
    url.setText(current.url());key.setText("스트림 키   "+current.pin);
    toggle.setText("주소와 키 숨기기");toggle.setSelected(true);toggle.postDelayed(hide,60000);
   });
   l.addView(label("주소 입력란이 하나면 주소 끝에 / 와 키를 붙이세요. 아이폰에서 H.264 세로 화면 방송을 시작합니다. 키는 고정되어 있어 송출 앱에 한 번만 저장하면 됩니다. 주소는 Wi-Fi가 바뀌면 달라질 수 있습니다.",15,MUTED));
   Button end=btn("수신 종료",RED,()->{});l.addView(end);
   AlertDialog dlg=dialog("Wi-Fi 수신 중",l);
   dlg.setOnDismissListener(d->{toggle.removeCallbacks(hide);hide.run();});
   end.setOnClickListener(v->{dlg.dismiss();eye.close();say("수신 종료 · 아이폰에서도 방송을 종료하세요.");});
  }
 }
 void connect(){
  halt("블루투스 연결 상태를 확인하세요.");
  boolean permission=allowed();
  boolean enabled=permission&&mouse.adapter!=null&&mouse.adapter.isEnabled();
  if(enabled)mouse.init();
  LinearLayout panel=col();
  panel.addView(label("매치파일럿  "+version(),14,MUTED));
  if(enabled&&!modePermission())panel.addView(btn("검색 상태 확인 권한 요청",PANEL,()->ask()));
  panel.addView(label(Build.VERSION.SDK_INT<31?"근처 기기  ·  별도 요청 없음":permission?"근처 기기  ·  허용됨":"근처 기기  ·  허용 필요",17,permission?MINT:RED));
  TextView statusLine=label("",15,WHITE);panel.addView(statusLine);
  TextView note=label("",15,MUTED);panel.addView(note);
  Button find=btn("갤럭시에서 아이폰 찾기",MINT,()->{});find.setVisibility(View.GONE);panel.addView(find);
  Button action=btn("아이폰에서 갤럭시 찾기",PANEL,()->{});panel.addView(action);
  LinearLayout extra=row();panel.addView(extra);
  Button test=btn("포인터 움직임 시험",MINT,()->{});test.setVisibility(View.GONE);panel.addView(test);
  AlertDialog dlg=dialog("아이폰 연결",panel);
  test.setOnClickListener(v->{dlg.dismiss();pointerTest();});
  if(!permission){
   statusLine.setText("마우스 연결과 검색 허용에 필요합니다.");
   note.setText("허용 창이 뜨지 않으면 앱 설정에서 권한 › 근처 기기를 확인하세요.");
   action.setText("근처 기기 권한 요청");action.setOnClickListener(v->{dlg.dismiss();ask();});
   share(extra,btn("앱 설정 열기",PANEL,()->{dlg.dismiss();startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));}),1);
   return;
  }
  if(mouse.adapter==null){statusLine.setText("블루투스 장치를 찾을 수 없습니다.");action.setVisibility(View.GONE);return;}
  if(!enabled){
   statusLine.setText("블루투스가 꺼져 있습니다.");note.setText("켜고 나서 연결을 다시 눌러 주세요.");
   action.setText("블루투스 켜기");action.setOnClickListener(v->{dlg.dismiss();startActivity(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE));});return;
  }
  find.setOnClickListener(v->{
   dlg.dismiss();
   if(finder!=null)finder.close();
   finder=new PhoneFinder(this);finder.open();
  });
  Runnable update=new Runnable(){
   long start=SystemClock.elapsedRealtime();
   public void run(){
    if(!dlg.isShowing()||isDestroyed())return;
    if(!allowed()||!mouse.adapter.isEnabled()){dlg.dismiss();btUpdate();return;}
    test.setVisibility(mouse.ready()?View.VISIBLE:View.GONE);
    find.setVisibility(Build.VERSION.SDK_INT>=31&&mouse.registered&&!mouse.ready()?View.VISIBLE:View.GONE);
    if(mouse.ready()){
     statusLine.setText("아이폰이 맞는지 기기 이름을 확인하세요.");
     String n=mouse.phone.getName();note.setText("연결된 기기   "+(n==null?"이름 없음":n)+"\n아이폰에 포인터가 보이면 닫고 Wi-Fi를 누르세요.");
     action.setText("현재 연결 끊기");action.setOnClickListener(v->{dlg.dismiss();if(mouse.ready())mouse.hid.disconnect(mouse.phone);});
     extra.setVisibility(View.GONE);
    }else if(mouse.registered){
     statusLine.setText("마우스 기능 준비됨"+(discovery.isEmpty()?"":"\n"+discovery));
     note.setText("아이폰에서 설정 › Bluetooth 화면을 열어 두고 아래 첫 번째 버튼을 누르세요. 아이폰에서 검색하려면 두 번째 버튼을 선택하세요.");
     action.setText("아이폰에서 갤럭시 찾기 · 120초");action.setOnClickListener(v->{
      dlg.dismiss();
      try{startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION,120),42);}
      catch(RuntimeException e){say("검색 허용 요청 실패 · 근처 기기 권한을 확인하세요.");}
     });
     extra.setVisibility(View.VISIBLE);
    }else{
     boolean slow=SystemClock.elapsedRealtime()-start>5500;
     statusLine.setText(slow?"마우스 기능 등록을 확인하지 못했습니다.":"블루투스 마우스 기능을 확인 중입니다.");
     note.setText(slow?"다른 마우스 앱을 종료하고 다시 시도하세요. 기기에 따라 지원하지 않을 수 있습니다.":"이 화면에서 잠시 기다리세요.");
     action.setText(slow?"다시 확인":"확인 중");action.setOnClickListener(v->{dlg.dismiss();connect();});
     extra.setVisibility(View.GONE);action.setEnabled(slow);
    }
    if(mouse.registered)action.setEnabled(true);
    action.postDelayed(this,650);
   }
  };
  share(extra,btn("이미 페어링한 기기에서 선택",PANEL,()->{dlg.dismiss();pairedDevices();}),1);
  dlg.setOnDismissListener(d->action.removeCallbacks(update));update.run();
 }
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==42){
   pairing.finish(result,SystemClock.elapsedRealtime());deviceName="";retries=0;nextRegister=0;
   say(result>0?"아이폰의 AssistiveTouch › 기기 › Bluetooth 기기에서 갤럭시를 찾으세요.":"검색 허용 취소 또는 실패 · 연결을 다시 눌러 주세요.");
   nextCheck=0;refreshDiscovery();
  }
 }
 void pairedDevices(){
  if(!allowed()||!mouse.registered||mouse.hid==null)return;
  ArrayList<BluetoothDevice> devices=new ArrayList<>(mouse.adapter.getBondedDevices());
  if(devices.isEmpty()){say("저장된 기기가 없습니다. 새 아이폰과 연결을 선택하세요.");return;}
  ArrayList<String> items=new ArrayList<>();
  for(BluetoothDevice d:devices){String name=d.getName();items.add(name==null?"이름 없는 기기":name);}
  menu("내 아이폰만 선택하세요",items.toArray(new String[0]),i->{
   if(!allowed()||!mouse.registered||mouse.hid==null||mouse.ready())return;
   say(mouse.hid.connect(devices.get(i))?"아이폰 연결 요청 중":"아이폰에서 직접 연결하세요.");
  });
 }
 void grid(){
  halt("격자 설정에서 인식 방식을 선택하세요.");
  menu("퍼즐판 인식",new String[]{"전체 화면 자동 인식 · 다시 찾기","수동 설정 · 칸 수와 범위 조정","등록한 블록 모양 지우기 · "+eye.shapes.size()+"개"},i->{
   if(i==2){clearShapes();return;}
   boolean automatic=i==0;
   boolean changed=eye.auto!=automatic;
   eye.auto=automatic;eye.clearGrid();
   prefs.edit().putBoolean("autoGrid",automatic).apply();
   if(changed||!automatic)resetCheck();else info();
   if(automatic)say("화면 전체에서 블록의 간격과 위치를 찾습니다.");
   else{saveBox();manualGrid();}
  });
 }
 void manualGrid(){
  halt("퍼즐판의 가로와 세로 칸 수를 맞추세요.");
  LinearLayout l=col();
  for(int i=0;i<2;i++){
   final boolean horiz=i==0;LinearLayout row=row();TextView count=label((horiz?"가로  ":"세로  ")+(horiz?eye.cols:eye.rows)+"칸",18,WHITE);share(row,count,3);
   for(int d:new int[]{-1,1})share(row,btn(d<0?"−":"＋",PANEL,()->{
    int n=Math.max(4,Math.min(14,(horiz?eye.cols:eye.rows)+d));if(horiz)eye.cols=n;else eye.rows=n;
    eye.board=null;eye.samples=null;resetCheck();saveBox();count.setText((horiz?"가로  ":"세로  ")+n+"칸");
   }),1);
   l.addView(row);
  }
  l.addView(label("빈칸까지 포함해 판 전체를 세세요. 화면의 민트색 두 모서리를 움직여 맞춥니다.",15,MUTED));
  l.addView(btn("학습한 블록 모두 지우기",PANEL,this::clearShapes));dialog("격자 설정",l);
 }
 void teach(float[] f,int k){
  char ready=Shapes.known(f);
  if(ready!=0){
   int id=Logic.codes.indexOf(ready);
   say((k/eye.cols+1)+"행 "+(k%eye.cols+1)+"열은 앱이 이미 아는 모양입니다. "+Logic.labels[id]+"으로 사용합니다.");return;
  }
  String[] items=Arrays.copyOf(Logic.labels,Logic.labels.length+1);
  items[items.length-1]="이 칸의 등록 해제";
  menu((k/eye.cols+1)+"행 "+(k%eye.cols+1)+"열 · 같은 모양에 적용",items,i->{
   if(i==Logic.labels.length){
    boolean found=eye.shapes.forget(f);if(found)saveShapes();
    say(found?"이 모양의 등록을 해제했습니다.":"이 칸에 등록된 모양이 없습니다.");return;
   }
   eye.shapes.add(Logic.codes.charAt(i),f);saveShapes();say(Logic.labels[i]+" 모양을 등록했습니다. 인식한 칸을 확인하세요.");
  });
 }
 void rules(){
  halt("켜 둔 항목만 위에서부터 적용합니다.");
  LinearLayout all=col();all.addView(label("항목을 눌러 사용 여부를 바꾸세요. 올림으로 우선순위를 높입니다. 맞는 수가 없으면 중지합니다.",15,MUTED));LinearLayout list=col();all.addView(list);showRules(list);dialog("플레이 규칙",all);
 }
 void showRules(LinearLayout list){
  list.removeAllViews();
  for(int i=0;i<order.length;i++){
   int n=i,id=order[i];LinearLayout r=row();CheckBox check=new CheckBox(this);check.setText(Logic.names[id]);check.setChecked(on[id]);check.setTextSize(15);check.setTextColor(WHITE);
   check.setOnCheckedChangeListener((v,b)->{on[id]=b;prefs.edit().putBoolean("on"+id,b).apply();});share(r,check,5);
   Button up=btn("올림",PANEL,()->{if(n==0)return;order[n]=order[n-1];order[n-1]=id;prefs.edit().putInt("ord"+n,order[n]).putInt("ord"+(n-1),id).apply();showRules(list);});
   if(n==0)up.setVisibility(View.INVISIBLE);share(r,up,2);list.addView(r);
  }
 }
 void budget(){
  halt("이동 소진 · 광고 보상이 있으면 먼저 이용하세요.");
  LinearLayout l=col();TextView sum=label("",20,MINT);l.addView(sum);l.addView(label("아이폰에서 광고 보상을 먼저 확인하세요. 직접 사용한 골드만 기록합니다. 기록 한도는 한 판에 2,800골드입니다. 게임 지출을 차단할 수는 없습니다.",15,WHITE));
  Button add=btn("",MINT,()->{});l.addView(add);Runnable refresh=()->{
   int n=Logic.nextCost(spent);sum.setText(String.format(Locale.US,"%,d / 2,800 골드",spent));add.setEnabled(n!=0);add.setText(n==0?"기록 한도 도달":String.format(Locale.US,"%,d골드 사용 기록",n));prefs.edit().putInt("spent",spent).apply();info();
  };refresh.run();add.setOnClickListener(v->{spent+=Logic.nextCost(spent);refresh.run();});
  LinearLayout r=row();share(r,btn("기록 취소",PANEL,()->{spent=spent==2800?900:0;refresh.run();}),1);
  share(r,btn("새 판 시작",PANEL,()->{spent=0;refresh.run();if(!eye.auto)resetCheck();}),1);l.addView(r);dialog("한 판 골드 기록",l);
 }
 void calibrate(){
  halt("두 끝점이 각 칸의 중심에 와야 합니다.");
  if(!mouse.ready()){need("블루투스 마우스가 연결되지 않았습니다","포인터를 맞추려면 먼저 아이폰과 연결해야 합니다.","연결하기",this::connect);return;}
  final Locator.Grid ref=eye.tracker.lock;
  if(eye.auto&&(ref==null||eye.board==null||SystemClock.elapsedRealtime()-lastFrame>650)){
   say("판이 잡히고 민트색 격자가 나타나면 포인터를 누르세요.");return;
  }
  final int[] points=eye.auto?ref.anchors():new int[]{0,eye.cols*eye.rows-1};
  final int[] was={x1,x2,y1,y2};final float[] from={ax,ay,bx,by};final boolean[] touched={false};
  if(eye.auto){
   float px=ref.x(points[0]),py=ref.y(points[0]),qx=ref.x(points[1]),qy=ref.y(points[1]);
   if(bx-ax>.05f&&by-ay>.05f){ // carry the last calibration over to this board's two cells
    int u1=Locator.map(px,ax,bx,x1,x2),u2=Locator.map(qx,ax,bx,x1,x2),v1=Locator.map(py,ay,by,y1,y2),v2=Locator.map(qy,ay,by,y1,y2);
    x1=limit(u1);x2=limit(u2);y1=limit(v1);y2=limit(v2);
   }
   ax=px;ay=py;bx=qx;by=qy;
  }
  LinearLayout l=col();
  if(eye.auto)l.addView(label("민트색 격자의 왼쪽 위가 1행 1열입니다. 빈칸도 포함해 세세요. 두 위치를 기준으로 새 판의 좌표를 계산합니다.",15,MUTED));
  l.addView(label("테스트는 클릭 없이 이동만 합니다. 아이폰에서 원형 포인터가 각 칸의 정중앙에 오도록 값을 조절하세요. 오른쪽·아래로 보내려면 값을 늘립니다.",15,WHITE));
  TextView report=label("움직이지 않으면 아래 움직임 시험을 먼저 하세요.",15,MINT);l.addView(report);
  AlertDialog[] self=new AlertDialog[1];
  l.addView(btn("포인터 움직임 시험",PANEL,()->{if(self[0]!=null)self[0].dismiss();play.postDelayed(this::pointerTest,300);}));
  for(int i=0;i<2;i++){
   boolean first=i==0;String point=eye.auto?(points[i]/eye.cols+1)+"행 "+(points[i]%eye.cols+1)+"열 중심":first?"왼쪽 위 첫 칸":"오른쪽 아래 끝 칸";
   l.addView(label(point,17,MINT));
   Button confirm=btn("중심 일치 확인",PANEL,()->{});boolean had=first?firstOK:lastOK;confirm.setEnabled(had);confirm.setAlpha(had?1:.4f);if(had)confirm.setText("확인 완료 ✓");
   for(int j=0;j<2;j++){
    boolean x=j==0;LinearLayout r=row();TextView val=label((x?"가로 ":"세로 ")+(first?(x?x1:y1):(x?x2:y2)),15,WHITE);share(r,val,3);
    for(int d:new int[]{-20,-2,2,20})share(r,btn((d>0?"+":"")+d,PANEL,()->{
     if(mouse.active)return;
     int n=Math.max(0,Math.min(1600,(first?(x?x1:y1):(x?x2:y2))+d));
     if(first){firstOK=false;if(x)x1=n;else y1=n;}else{lastOK=false;if(x)x2=n;else y2=n;}
     touched[0]=true;saveCheck();confirm.setEnabled(false);confirm.setAlpha(.4f);confirm.setText("중심 일치 확인");
     val.setText((x?"가로 ":"세로 ")+n);info();
    }),2);l.addView(r);
   }
   LinearLayout r=row();
   share(r,btn("위치 시험",MINT,()->{
    if(mouse.active)return;
    if(!mouse.ready()){report.setText("블루투스 연결이 끊겼습니다. 창을 닫고 연결을 확인하세요.");return;}
    report.setText("포인터를 보내는 중");
    report.postDelayed(new Runnable(){public void run(){
     if(self[0]==null||!self[0].isShowing())return;
     if(mouse.active){report.postDelayed(this,300);return;}
     report.setText(mouse.failed>0||!mouse.ready()?"신호 전송 실패 · 연결을 확인하세요.":"신호 "+mouse.sent+"개 전송 완료 · 아이폰이 그대로면 움직임 시험을 하세요.");
    }},300);
    confirm.setEnabled(false);confirm.setAlpha(.4f);toast("포인터 이동 중 · 음량 버튼으로 중단");
    mouse.move(first?x1:x2,first?y1:y2,0,0,()->{confirm.setEnabled(true);confirm.setAlpha(1);toast("아이폰에서 중심을 확인하세요.");});
   }),1);
   confirm.setOnClickListener(v->{
    if(mouse.active)return;
    touched[0]=true;if(first)firstOK=true;else lastOK=true;
    confirm.setText("확인 완료 ✓");
    // Kept with the picture size: the position stays valid for later boards and restarts.
    prefs.edit().putInt("x1",x1).putInt("x2",x2).putInt("y1",y1).putInt("y2",y2).putFloat("ax",ax).putFloat("ay",ay).putFloat("bx",bx).putFloat("by",by)
     .putInt("calW",pane.size==null?0:pane.size.w).putInt("calH",pane.size==null?0:pane.size.h).apply();
    saveCheck();info();
    report.setText(firstOK&&lastOK?"두 칸 모두 확인했습니다. 닫고 한 수를 누르세요.":(first?"두 번째":"첫 번째")+" 칸도 위치 시험 후 확인을 누르세요.");
   });share(r,confirm,1);l.addView(r);
  }
  self[0]=dialog("포인터 보정",l);
  self[0].setOnDismissListener(d->{mouse.cancel();
   if(!touched[0]&&firstOK&&lastOK){x1=was[0];x2=was[1];y1=was[2];y2=was[3];ax=from[0];ay=from[1];bx=from[2];by=from[3];}
   if(firstOK&&lastOK)say("위치를 확인했습니다. 먼저 한 수를 시험하세요.");});
 }
 static int limit(int n){return Math.max(0,Math.min(1600,n));}
 int cx(int n){if(eye.auto)return Locator.map(eye.tracker.lock.x(n),ax,bx,x1,x2);return x1+Math.round((x2-x1)*(n%eye.cols)/(float)(eye.cols-1));}
 int cy(int n){if(eye.auto)return Locator.map(eye.tracker.lock.y(n),ay,by,y1,y2);return y1+Math.round((y2-y1)*(n/eye.cols)/(float)(eye.rows-1));}
 // The message line changes with every video event, so a missing step needs its own window.
 void need(String title,String text,String button,Runnable go){
  say(title);
  new AlertDialog.Builder(this).setTitle(title).setMessage(text).setPositiveButton(button,(d,i)->go.run()).setNegativeButton("닫기",null).show();
 }
 void start(boolean one){
  if(original)return;
  if(run||mouse.active){halt("직접 중지했습니다.");return;}
  if(!mouse.ready()){need("블루투스 마우스가 연결되지 않았습니다","화면은 보이지만 아이폰을 움직일 수 없는 상태입니다. 앱을 새로 설치하거나 다시 열면 연결이 끊깁니다. 위쪽 표시가 연결됨으로 바뀌어야 합니다.","연결하기",this::connect);return;}
  if(eye.auto&&eye.tracker.lock==null){need("퍼즐판을 찾는 중입니다","아이폰 화면이 들어오는지 확인하고, 블록이 멈춰 민트색 격자가 나타나면 다시 누르세요.","확인",()->{});return;}
  if(!firstOK||!lastOK){need("포인터 위치를 확인해야 합니다",(firstOK?"첫 번째 칸은 확인됐습니다. 두 번째 칸이 남았습니다.":lastOK?"두 번째 칸은 확인됐습니다. 첫 번째 칸이 남았습니다.":"두 칸 모두 확인이 필요합니다.")+" 위치 시험을 누르고, 아이폰 포인터가 칸 가운데에 오면 바로 오른쪽의 중심 일치 확인을 누르세요. 한 번 확인하면 앱을 다시 열어도 유지됩니다.","포인터 열기",this::calibrate);return;}
  float ux=eye.auto?(x2-x1)/(bx-ax)*eye.tracker.lock.dx:(x2-x1)/(float)(eye.cols-1),uy=eye.auto?(y2-y1)/(by-ay)*eye.tracker.lock.dy:(y2-y1)/(float)(eye.rows-1);
  if(!(ux>=3&&uy>=3)){need("두 칸 사이 간격이 너무 좁습니다","가로 "+x1+"~"+x2+", 세로 "+y1+"~"+y2+"입니다. 두 칸의 숫자가 뒤바뀌지 않았는지 보고, 아이폰 추적 속도를 조금 낮춘 뒤 다시 맞추세요.","포인터 열기",this::calibrate);return;}
  if(eye.rx==null||eye.rx.stopped||SystemClock.elapsedRealtime()-lastFrame>650){need("아이폰 화면이 들어오지 않습니다","Wi-Fi에서 수신을 시작하고 아이폰에서 방송을 켜세요.","Wi-Fi 열기",this::wifi);return;}
  if(eye.board==null||!Logic.stable(eye.board,eye.cols)){need("블록을 다시 확인해야 합니다","블록이 움직이는 중이거나 이미 세 개가 이어진 것으로 보입니다. 잘못 표시된 칸이 있으면 이 화면을 캡처해 두세요.","확인",()->{});return;}
  if(Logic.choose(eye.board,eye.cols,order,on,eye.tiles)==null){need("둘 수 있는 수가 없습니다","켜 둔 규칙에 맞는 수를 찾지 못했습니다. 규칙에서 꺼진 항목을 확인하세요.","규칙 열기",this::rules);return;}
  if(!one&&!guard){
   new AlertDialog.Builder(this).setTitle("아이폰 실제 조작").setMessage("버튼이나 결제 화면이 뜨면 즉시 중지하세요. 잘못 인식하면 엉뚱한 위치가 눌릴 수 있습니다. 운영사 제재 위험이 있습니다. 지금 한 판에서 최대 50수까지 시도합니다.").setPositiveButton("시작",(d,i)->{play.postDelayed(()->{if(live&&hasWindowFocus()){guard=true;start(false);guard=false;}},280);}).setNegativeButton("취소",null).show();return;
  }
  baseLight=light();baseKnown=known(eye.board);once=one;run=true;sent=null;last=null;turns=misses=0;banned.clear();started=waitUntil=SystemClock.elapsedRealtime();
  play.setText("즉시 중지");play.setBackground(bg(RED));info();say("퍼즐판이 멈출 때까지 기다리는 중입니다.");
 }
 int diff(char[] a,char[] b){if(a==null||b==null||a.length!=b.length)return 999;int n=0;for(int i=0;i<a.length;i++)if(a[i]!=b[i])n++;return n;}
 float light(){
  if(eye.samples==null)return 0;
  float v=0;for(float[] f:eye.samples)for(float channel:f)v+=channel;
  return v/(eye.samples.length*147);
 }
 int known(char[] b){int k=0;for(char c:b)if(Logic.basic(c)||Logic.power(c))k++;return k;}
 boolean similar(char[] b){float n=light();return n>baseLight*.74f&&n<baseLight*1.32f&&known(b)>=baseKnown*.72f;}
 // Touchpad: the pointer stays where the user leaves it, and nothing here moves it by itself.
 LinearLayout padPanel(){
  LinearLayout l=col();
  padState=label("",14,MINT);l.addView(padState);
  TextView area=label("여기를 문지르면 포인터가 움직입니다",16,MUTED);area.setGravity(Gravity.CENTER);area.setBackground(bg(PANEL));
  area.setOnTouchListener((v,e)->rub(e));
  l.addView(area,new LinearLayout.LayoutParams(-1,dp(170)));
  LinearLayout r=row();
  Button click=btn("클릭",MINT,()->{});click.setTextSize(20);click.setMinHeight(dp(72));
  // Down and up follow the finger like a real mouse button, so holding it while rubbing drags.
  click.setOnTouchListener((v,e)->{
   int what=e.getActionMasked();
   if(what==MotionEvent.ACTION_DOWN){v.setAlpha(.6f);press();}
   else if(what==MotionEvent.ACTION_UP||what==MotionEvent.ACTION_CANCEL){v.setAlpha(1);letGo();}
   return true;
  });
  share(r,click,3);
  grab=btn("잡고 끌기",PANEL,()->{
   if(!mouse.ready()){toast("블루투스 연결을 확인하세요.");return;}
   boolean now=!grabbed;if(now)press();else letGo();grabbed=now;padLook();
  });grab.setMinHeight(dp(72));share(r,grab,2);l.addView(r);
  r=row();
  share(r,btn("느리게",PANEL,()->gain(-1)),1);share(r,btn("빠르게",PANEL,()->gain(1)),1);share(r,btn("닫기",PANEL,this::touchMode),1);l.addView(r);
  return l;
 }
 void gain(int by){padLevel=Pad.level(padLevel+by);prefs.edit().putInt("padLevel",padLevel).apply();padLook();}
 void padLook(){
  if(padState==null)return;
  padState.setText((mouse.ready()?"연결됨":"블루투스 연결 끊김")+"  ·  빠르기 "+padLevel+" / "+Pad.GAIN.length+(grabbed?"  ·  누르고 있음":""));
  grab.setText(grabbed?"놓기":"잡고 끌기");grab.setTextColor(grabbed?BG:WHITE);grab.setBackground(bg(grabbed?RED:PANEL));
 }
 boolean rub(MotionEvent e){
  int id=e.getPointerId(0);
  if(e.getActionMasked()==MotionEvent.ACTION_DOWN)padTravel.clear();
  else if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&id==padFinger)
   for(int[] s:padTravel.move(e.getX(0)-padX,e.getY(0)-padY,padLevel))mouse.nudge(mouse.down?1:0,s[0],s[1]);
  padFinger=id;padX=e.getX(0);padY=e.getY(0);return true;
 }
 final Runnable lift=()->{if(mouse.down)mouse.report(0,0,0);};
 void press(){
  play.removeCallbacks(lift);
  if(!mouse.ready()){toast("블루투스 연결을 확인하세요.");return;}
  if(mouse.active)return;
  if(grabbed){grabbed=false;padLook();}
  if(mouse.down)mouse.report(0,0,0);
  mouse.report(1,0,0);pressed=SystemClock.elapsedRealtime();
 }
 // A very short tap is held a little longer, or the phone may miss it.
 void letGo(){play.removeCallbacks(lift);play.postDelayed(lift,Math.max(0,90-(SystemClock.elapsedRealtime()-pressed)));}
 void touchMode(){
  if(byTouch){setTouch(false);halt("터치패드를 닫았습니다. 격자가 다시 나타나면 자동 플레이를 쓸 수 있습니다.");return;}
  halt("터치패드를 엽니다.");
  if(!mouse.ready()){need("블루투스 마우스가 연결되지 않았습니다","먼저 아이폰과 연결해야 합니다.","연결하기",this::connect);return;}
  setTouch(true);
 }
 void setTouch(boolean now){
  if(now==byTouch)return;
  play.removeCallbacks(lift);mouse.cancel();grabbed=false;byTouch=now;eye.clearGrid();info();
  controls.setVisibility(now?View.GONE:View.VISIBLE);padView.setVisibility(now?View.VISIBLE:View.GONE);padLook();
 }
 boolean dragAllowed(){
  return run&&(!eye.auto||sentGrid!=null&&sentGrid.same(eye.tracker.lock))&&eye.rx!=null&&!eye.rx.stopped&&firstOK&&lastOK&&eye.tip!=null&&eye.board!=null&&sent!=null&&SystemClock.elapsedRealtime()-lastFrame<1200&&similar(eye.board)&&diff(sent,eye.board)<=1&&(eye.board[eye.tip.a]==sent[eye.tip.a]||eye.board[eye.tip.a]=='?')&&eye.board[eye.tip.b]==sent[eye.tip.b];
 }
 void scan(char[] b,long t){
  lastFrame=t;
  if(afterAt>0&&!mouse.active&&t>afterAt&&Logic.stable(b,eye.cols)){log.after(b,eye.cols);afterAt=0;}
  if(!run){if(!mouse.active)eye.tip=Logic.stable(b,eye.cols)?Logic.choose(b,eye.cols,order,on,eye.tiles):null;return;}
  if(mouse.active||t<waitUntil)return;
  if(!mouse.ready()){halt("블루투스 연결이 끊겼습니다.");return;}
  if(t-started>13000){halt("인식 시간 초과 · 광고와 골드는 아이폰에서 직접 확인하세요.");return;}
  if(diff(last,b)>1){stableAt=t;last=b;return;}
  if(t-stableAt<950)return;
  if(!similar(b)){halt("밝기 또는 인식한 블록 수가 달라져 중지했습니다.");return;}
  if(!Logic.stable(b,eye.cols)){halt("안정적인 퍼즐판이 아닙니다. 팝업과 격자를 확인하세요.");return;}
  if(sent!=null&&diff(sent,b)<2){
   if(t-started<=5000)return;
   if(++misses>4){halt("블록이 계속 옮겨지지 않아 중지했습니다. 포인터를 다시 맞추세요.");return;}
   if(misses%2==0&&eye.failed!=null){banned.put(eye.failed.a,sent[eye.failed.a]);banned.put(eye.failed.b,sent[eye.failed.b]);}
   log.add("다시 "+misses);sent=null;started=t;last=null;say("블록이 그대로여서 다시 시도합니다.");return;
  }
  if(sent!=null)misses=0;
  char[] use=b.clone();
  banned.entrySet().removeIf(e->e.getKey()>=b.length||b[e.getKey()]!=e.getValue());
  for(int k:banned.keySet())use[k]='?';
  Logic.Move m=Logic.choose(use,eye.cols,order,on,eye.tiles);
  if(m==null){halt("일치하는 규칙이 없어 멈췄습니다.");return;}
  if(last[m.a]!=b[m.a]||last[m.b]!=b[m.b]){last=b;stableAt=t;return;}
  int sx=cx(m.a),sy=cy(m.a),ex=cx(m.b),ey=cy(m.b);
  if(sx<0||sy<0||ex>1600||ey>1600||ex-sx+ey-sy<3){
   halt("좌표 범위를 벗어났습니다. 포인터를 다시 맞추세요.");return;
  }
  sentGrid=eye.tracker.lock;sent=b.clone();eye.tip=eye.failed=m;log.move(b,eye.cols,m);
  say(Logic.names[m.id]+"  ·  "+(m.a/eye.cols+1)+"행 "+(m.a%eye.cols+1)+"열에서 "+(m.b-m.a==1?"오른쪽":"아래")+"으로");
  mouse.move(sx,sy,ex-sx,ey-sy,()->{
   turns++;info();afterAt=SystemClock.elapsedRealtime()+2500;if(once||turns>=50){halt(turns+"수 전송 · 아이폰에서 실제 이동을 확인하세요.");return;}
   started=SystemClock.elapsedRealtime();waitUntil=started+1550;last=null;eye.tip=null;say("다음 판 상태를 확인하고 있습니다.");
  });
 }
}
