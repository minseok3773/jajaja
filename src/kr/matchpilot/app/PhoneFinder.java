package kr.matchpilot.app;
import android.app.AlertDialog;
import android.bluetooth.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class PhoneFinder extends BroadcastReceiver {
 final Main a;
 final Mouse mouse;
 final BluetoothAdapter radio;
 final Handler main=new Handler(Looper.getMainLooper());
 final Set<BluetoothDevice> nearby=new LinkedHashSet<>();
 final Map<BluetoothDevice,Button> buttons=new LinkedHashMap<>();
 AlertDialog dialog,confirm;
 TextView state;
 LinearLayout list;
 Button again;
 boolean listening,searching,closed;
 BluetoothDevice target;
 LinkStep progress;
 long searchAt;
 final Runnable timeout=()->doneSearch();
 PhoneFinder(Main a){this.a=a;mouse=a.mouse;radio=mouse.adapter;}
 void open(){
  if(Build.VERSION.SDK_INT<31){a.say("직접 찾기는 안드로이드 12 이상에서 지원합니다. 기존 연결을 사용하세요.");return;}
  if(!a.allowed()||!a.modePermission()){a.ask();a.say("근처 기기 권한 허용 후 다시 눌러 주세요.");return;}
  if(mouse.ready()||radio==null||!radio.isEnabled()||!mouse.registered){a.say("마우스 기능 상태를 확인하세요.");return;}
  LinearLayout content=a.col();
  content.addView(a.label("아이폰에서 설정 › Bluetooth를 열어 둔 채 기다리세요. 목록에서 내 아이폰 이름만 선택하세요.",15,Main.WHITE));
  state=a.label("준비 중",16,Main.MINT);content.addView(state);
  again=a.btn("다시 검색",Main.PANEL,this::scan);content.addView(again);
  list=a.col();content.addView(list);
  dialog=a.dialog("갤럭시에서 아이폰 찾기",content);
  dialog.setOnDismissListener(d->close());
  IntentFilter filter=new IntentFilter(BluetoothDevice.ACTION_FOUND);
  filter.addAction(BluetoothDevice.ACTION_NAME_CHANGED);
  filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
  try{
   if(Build.VERSION.SDK_INT>=33)a.registerReceiver(this,filter,Context.RECEIVER_EXPORTED);
   else a.registerReceiver(this,filter);
   listening=true;scan();
  }catch(RuntimeException e){fail("검색을 열 수 없습니다. 근처 기기 권한을 확인하세요.");}
 }
 String name(BluetoothDevice device){
  String title=device.getName();
  if(title==null||title.trim().isEmpty())return "";
  return title.replaceAll("[\\p{Cntrl}\\p{Cf}]","").trim();
 }
 void add(BluetoothDevice d){
  if(d==null||d.getType()==BluetoothDevice.DEVICE_TYPE_LE)return;
  String title=name(d);
  if(title.isEmpty())return;
  if(!buttons.containsKey(d)){
   if(buttons.size()>=60)return;
   Button b=a.btn("",Main.PANEL,()->select(d));b.setAllCaps(false);
   LinearLayout row=a.row();a.share(row,b,1);list.addView(row);buttons.put(d,b);
  }
  String text=title+(d.getBondState()==BluetoothDevice.BOND_BONDED?"  ·  페어링됨":"");
  buttons.get(d).setText(text);
 }
 void scan(){
  if(closed||target!=null||searching)return;
  try{
   if(!a.modePermission()||!a.allowed()||!radio.isEnabled()){fail("블루투스와 근처 기기 권한을 확인하세요.");return;}
   if(mouse.ready()){fail("이미 연결된 기기를 확인하세요.");return;}
   if(radio.isDiscovering()){state.setText("다른 검색이 끝나면 다시 검색을 누르세요.");return;}
   list.removeAllViews();nearby.clear();buttons.clear();
   for(BluetoothDevice d:radio.getBondedDevices()){
    BluetoothClass c=d.getBluetoothClass();
    if(c!=null&&c.getMajorDeviceClass()==BluetoothClass.Device.Major.PHONE)add(d);
   }
   searchAt=SystemClock.elapsedRealtime();searching=radio.startDiscovery();
   if(!searching){state.setText("검색 시작 실패 · 블루투스와 권한을 확인하세요.");return;}
   state.setText("주변 기기 검색 중 · 아이폰 이름을 확인하세요.");
   again.setEnabled(false);main.postDelayed(timeout,24000);
  }catch(RuntimeException e){fail("검색 실패 · 근처 기기 권한을 확인하세요.");}
 }
 public void onReceive(Context c,Intent i){
  if(!searching||closed||target!=null)return;
  try{
   String action=i.getAction();
   if(BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)){
    if(SystemClock.elapsedRealtime()-searchAt>600&&!radio.isDiscovering())doneSearch();
    return;
   }
   BluetoothDevice d=i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
   if(d==null)return;
   if(BluetoothDevice.ACTION_FOUND.equals(action)&&nearby.size()<80)nearby.add(d);
   if(nearby.contains(d))add(d);
  }catch(RuntimeException e){fail("검색 정보 확인 실패 · 권한을 확인하세요.");}
 }
 void stopSearch(){
  main.removeCallbacks(timeout);
  if(!searching)return;
  searching=false;
  try{if(radio.isDiscovering())radio.cancelDiscovery();}catch(RuntimeException ignored){}
 }
 void doneSearch(){
  if(closed||target!=null)return;
  stopSearch();again.setEnabled(true);
  state.setText(buttons.isEmpty()?"이름이 확인된 기기가 없습니다. 아이폰의 일반 Bluetooth 설정을 열고 다시 검색하세요.":"검색 완료 · 본인 기기가 없으면 다시 검색하세요.");
 }
 void select(BluetoothDevice d){
  if(closed||target!=null)return;
  doneSearch();
  try{
   String label=name(d);
   if(label.isEmpty())return;
   confirm=new AlertDialog.Builder(a).setTitle("내 아이폰이 맞나요?").setMessage(label+"\n\n두 기기에 번호가 표시되면 서로 같은지 확인하고 승인하세요. 모르는 기기라면 취소하세요.")
    .setNegativeButton("취소",null).setPositiveButton("연결 요청",(v,n)->begin(d)).show();
  }catch(RuntimeException e){fail("선택한 기기의 정보를 확인할 수 없습니다.");}
 }
 void begin(BluetoothDevice d){
  if(closed||target!=null||!a.live)return;
  try{
   if(mouse.ready()){fail("이미 연결된 기기가 있습니다.");return;}
   if(!a.allowed()||!a.modePermission()){fail("근처 기기 권한을 확인하세요.");return;}
   list.setVisibility(View.GONE);again.setVisibility(View.GONE);
   target=d;progress=new LinkStep(SystemClock.elapsedRealtime());
   if(d.getBondState()==BluetoothDevice.BOND_NONE&&!d.createBond()){
    fail("페어링 시작 실패 · 아이폰의 일반 Bluetooth 화면을 확인하세요.");return;
   }
   state.setText("페어링 요청 중 · 두 기기에서 확인하세요.");
   main.postDelayed(this::tick,450);
  }catch(RuntimeException e){fail("페어링 요청을 보낼 수 없습니다.");}
 }
 void tick(){
  if(closed||target==null)return;
  try{
   if(!a.allowed()||!radio.isEnabled()){fail("블루투스 연결이 해제되었습니다.");return;}
   boolean bonded=target.getBondState()==BluetoothDevice.BOND_BONDED;
   boolean ready=mouse.ready();
   switch(progress.next(SystemClock.elapsedRealtime(),a.live,ready&&target.equals(mouse.phone),ready,bonded,mouse.registered&&mouse.hid!=null)){
    case CONNECTED:fail("마우스 연결됨 · 아이폰 원형 포인터를 확인하세요.");return;
    case DIFFERENT:fail("다른 기기가 연결되어 요청을 멈췄습니다.");return;
    case NO_BOND:fail("페어링이 완료되지 않았습니다. 아이폰 승인 여부를 확인하세요.");return;
    case RETRY_HID:state.setText("페어링 완료 · 마우스 등록 확인 중");mouse.init();break;
    case ATTACH:
     state.setText("페어링 완료 · 마우스 연결 확인 중");
     if(!mouse.hid.connect(target)&&mouse.hid.getConnectionState(target)==BluetoothProfile.STATE_DISCONNECTED){
      fail("페어링 완료 · 마우스 연결 요청 거절");return;
     }break;
    case UNAVAILABLE:fail("페어링 완료 · 마우스 등록 실패");return;
    case TIMEOUT:fail("페어링 완료 · 마우스 연결 응답 없음");return;
    default:break;
   }
   main.postDelayed(this::tick,450);
  }catch(RuntimeException e){fail("기기 상태를 확인할 수 없습니다. 연결을 다시 확인하세요.");}
 }
 void fail(String s){close();a.say(s);}
 void close(){
  if(closed)return;
  closed=true;stopSearch();main.removeCallbacksAndMessages(null);
  if(listening){try{a.unregisterReceiver(this);}catch(Exception ignored){}listening=false;}
  if(confirm!=null&&confirm.isShowing())confirm.dismiss();
  if(dialog!=null&&dialog.isShowing())dialog.dismiss();
  buttons.clear();nearby.clear();target=null;
  if(a.finder==this)a.finder=null;
 }
}
