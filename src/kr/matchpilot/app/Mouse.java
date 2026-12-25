package kr.matchpilot.app;
import android.bluetooth.*;
import android.content.*;
import android.os.*;
import java.util.*;
final class Mouse implements BluetoothProfile.ServiceListener {
 final Main a;
 final Handler main=new Handler(Looper.getMainLooper());
 BluetoothAdapter adapter;BluetoothHidDevice hid;BluetoothDevice phone;
 boolean registered,opened,pending,active,down;
 int job,sent,failed;
 // Report ID 2 is the boot-protocol mouse. Using it in the descriptor too keeps one report valid
 // whichever protocol the phone selects. ID 1 would be read as a keyboard in boot mode.
 static final byte ID=2;
 int protocol=-1,asked,joins,drops,moved;
 String detail(){return "진단 "+(protocol<0?"요청 없음":protocol==0?"부트":"리포트")+" · 문의 "+asked+"회 · 연결 "+joins+" · 끊김 "+drops+" · 전송 "+sent+" · 실패 "+failed+" · 손 "+moved;}
 static final byte[] DESC={5,1,9,2,(byte)161,1,(byte)133,ID,9,1,(byte)161,0,
  5,9,25,1,41,3,21,0,37,1,117,1,(byte)149,3,(byte)129,2,117,5,(byte)149,1,(byte)129,1,
  5,1,9,48,9,49,21,(byte)129,37,127,117,8,(byte)149,2,(byte)129,6,(byte)192,(byte)192};
 Mouse(Main a){this.a=a;BluetoothManager bm=a.getSystemService(BluetoothManager.class);adapter=bm==null?null:bm.getAdapter();}
 void init(){
  if(adapter==null||!adapter.isEnabled()){a.say("블루투스를 켠 뒤 연결을 눌러 주세요.");return;}
  if(hid!=null){if(!registered)register();return;}
  if(opened)return;
  opened=adapter.getProfileProxy(a,this,BluetoothProfile.HID_DEVICE);
  if(!opened)a.say("공기계가 블루투스 HID 기능을 지원하지 않습니다.");
  main.postDelayed(()->{if(opened&&hid==null){a.say("HID 응답 없음 · 기기 지원 여부를 확인하세요.");}},4800);
 }
 public void onServiceConnected(int id,BluetoothProfile profile){
  if(a.isDestroyed()){adapter.closeProfileProxy(id,profile);return;}
  hid=(BluetoothHidDevice)profile;register();
 }
 public void onServiceDisconnected(int id){hid=null;pending=opened=registered=false;lost("블루투스 서비스 종료");}
 void lost(String s){cancel();phone=null;a.off(s);a.btUpdate();}
 void register(){
  if(hid==null||pending||registered||!a.live)return;
  try{
   pending=hid.registerApp(new BluetoothHidDeviceAppSdpSettings("MatchPilot","Pointer","MatchPilot",BluetoothHidDevice.SUBCLASS1_MOUSE,DESC),null,null,a.getMainExecutor(),new BluetoothHidDevice.Callback(){
    public void onAppStatusChanged(BluetoothDevice d,boolean ok){
      if(a.isDestroyed()||hid==null)return;pending=false;registered=ok;
      if(!ok){lost("블루투스 등록 해제 · 연결을 눌러 주세요.");return;}
      a.btUpdate();a.nextCheck=0;a.eye.invalidate();if(a.finder==null&&a.pairing.result<0)a.say("마우스 기능 준비 완료 · 연결 › 갤럭시에서 아이폰 찾기를 누르세요.");
      for(BluetoothDevice dev:hid.getConnectedDevices())onConnectionStateChanged(dev,BluetoothProfile.STATE_CONNECTED);
    }
    public void onConnectionStateChanged(BluetoothDevice d,int state){
     if(state==BluetoothProfile.STATE_CONNECTED){
      if(phone!=null&&!phone.equals(d)){if(hid!=null)hid.disconnect(d);return;}
      if(phone==null)joins++;
      phone=d;a.off("마우스 연결됨 · 아이폰 포인터를 확인한 후 Wi-Fi를 누르세요.");a.btUpdate();a.eye.invalidate();
     }else if(state==BluetoothProfile.STATE_DISCONNECTED&&d.equals(phone)){drops++;lost("연결이 끊겨 중지했습니다.");}
    }
    public void onGetReport(BluetoothDevice d,byte type,byte id,int size){
     if(hid==null)return;
     asked++;
     if(id==ID||id==0)hid.replyReport(d,type,ID,new byte[]{(byte)(down?1:0),0,0});
     else hid.reportError(d,BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID);
    }
    public void onSetProtocol(BluetoothDevice d,byte value){protocol=value;}
    public void onSetReport(BluetoothDevice d,byte type,byte id,byte[] data){
     if(hid!=null)hid.reportError(d,BluetoothHidDevice.ERROR_RSP_SUCCESS);
    }
    public void onVirtualCableUnplug(BluetoothDevice d){if(d.equals(phone))lost("아이폰에서 연결을 해제했습니다.");}
   });
   if(!pending)a.say("마우스 기능 등록에 실패했습니다.");
  }catch(Exception e){pending=false;a.say("블루투스 권한과 기기 지원 여부를 확인하세요.");}
 }
 boolean ready(){return registered&&hid!=null&&phone!=null;}
 boolean report(int buttons,int x,int y){
  try{if(ready()&&hid.sendReport(phone,ID,new byte[]{(byte)buttons,(byte)x,(byte)y})){sent++;down=buttons!=0;return true;}}catch(Exception ignored){}
  failed++;
  return false;
 }
 void cancel(){job++;active=false;if(down)report(0,0,0);down=false;}
 void close(){cancel();try{if(hid!=null){if(registered)hid.unregisterApp();adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE,hid);}}catch(Exception ignored){}}
 // Each replay starts at the top-left corner. Keep report size and cadence uniform.
 void axis(ArrayList<int[]> q,int distance,boolean x,int button){
  while(distance!=0){int d=Math.max(-8,Math.min(8,distance));distance-=d;q.add(new int[]{button,x?d:0,x?0:d,18});}
 }
 void move(int x,int y,int dx,int dy,Runnable done){
  if(!ready()||active)return;
  ArrayList<int[]> q=new ArrayList<>();
  for(int i=0;i<18;i++)q.add(new int[]{0,-110,-110,17});
  q.add(new int[]{0,0,0,110});axis(q,x,true,0);axis(q,y,false,0);
  if(dx!=0||dy!=0){
   q.add(new int[]{0,0,0,145});q.add(new int[]{1,0,0,100});
   axis(q,dx,true,1);axis(q,dy,false,1);
   q.add(new int[]{1,0,0,65});q.add(new int[]{0,0,0,100});
   for(int i=0;i<18;i++)q.add(new int[]{0,-110,-110,17});
  }
  send(q,done);
 }
 // Left and right only, without going to a corner first. Step and interval show what the phone accepts.
 void sway(int step,int wait,Runnable done){
  if(!ready()||active)return;
  ArrayList<int[]> q=new ArrayList<>();
  for(int i=0;i<4;i++)for(int side=1;side>=-1;side-=2)for(int n=0;n<Math.max(1,240/step);n++)q.add(new int[]{0,side*step,0,wait});
  send(q,done);
 }
 // Direct finger movement from the test window.
 void nudge(int button,int x,int y){
  if(active)return;
  if(report(button,Math.max(-127,Math.min(127,x)),Math.max(-127,Math.min(127,y))))moved++;
 }
 void send(ArrayList<int[]> q,Runnable done){
  int token=++job;active=true;sent=failed=0;
  main.post(new Runnable(){int n;
   public void run(){
    if(job!=token)return;
    if(!a.live||!ready()){a.halt("중지 · 연결을 확인하세요.");return;}
    if(n==q.size()){active=false;done.run();return;}
    int[] r=q.get(n++);
    if(r[0]==1&&!down&&!a.dragAllowed()){a.halt("화면이 달라져 드래그를 취소했습니다.");return;}
    if(!report(r[0],r[1],r[2])){a.halt("전송 실패 · 연결을 확인하세요.");return;}
    main.postDelayed(this,r[3]);
   }
  });
 }
}
