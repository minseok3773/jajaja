package kr.matchpilot.app;
import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.*;
import java.io.OutputStream;
// Replaces this app with a newer one signed with the same key. Android itself refuses any other signature.
final class Updater {
 static Updater current;
 final Main a;boolean busy,waiting;private long opened;
 Updater(Main a){this.a=a;current=this;}
 int installed(){try{return (int)a.getPackageManager().getPackageInfo(a.getPackageName(),0).getLongVersionCode();}catch(Exception e){return Integer.MAX_VALUE;}}
 boolean allowed(){return a.getPackageManager().canRequestPackageInstalls();}
 void open(){
  opened=SystemClock.elapsedRealtime();
  int now=installed(),seen=a.prefs.getInt("seenCode",0);
  if(seen!=now){a.prefs.edit().putInt("seenCode",now).remove("updateFail").apply();if(seen>0)a.say(a.version()+" 버전으로 업데이트했습니다.");}
  if(allowed())check(false);
  else if(!a.prefs.getBoolean("updateAsked",false))a.root.postDelayed(()->{if(a.live&&a.hasWindowFocus()&&!allowed())permit();},1500);
 }
 void resume(){if(waiting){waiting=false;if(allowed())check(true);else a.toast("자동 업데이트 권한이 꺼져 있습니다. 도움말에서 다시 켤 수 있습니다.");}}
 void permit(){
  a.prefs.edit().putBoolean("updateAsked",true).apply();
  a.need("자동 업데이트를 켤까요?","새 버전이 나오면 앱을 열 때 스스로 받아서 설치합니다. 다음 화면에서 매치파일럿의 ‘이 출처 허용’을 켜고 뒤로 돌아오세요. 처음 한 번만 하면 됩니다.","허용하러 가기",()->{
   waiting=true;
   try{a.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,android.net.Uri.parse("package:"+a.getPackageName())));}
   catch(RuntimeException e){waiting=false;a.say("설정에서 매치파일럿의 출처를 알 수 없는 앱 설치를 허용하세요.");}
  });
 }
 // Installing closes the app, so it never starts in the middle of something.
 boolean idle(){return a.live&&a.hasWindowFocus()&&!a.run&&!a.mouse.active&&!a.byTouch&&!a.recorder.on&&!a.recorder.closing&&a.eye.rx==null&&a.finder==null;}
 void check(boolean asked){
  if(busy)return;
  if(asked&&!allowed()){permit();return;}
  busy=true;if(asked)a.toast("새 버전을 확인합니다.");
  new Thread(()->{
   try{
    UpdateInfo i=UpdateInfo.newest(UpdateInfo.PLACES);
    if(i.code<=installed()){end(asked?"최신 버전입니다.":null);return;}
    String fail=a.prefs.getString("updateFail","");
    if(!asked&&fail.equals(i.code+":2")){end(null);return;}
    byte[] data=i.download();
    a.root.post(()->{
     if(a.isDestroyed()){busy=false;return;}
     boolean early=SystemClock.elapsedRealtime()-opened<20000;
     if(!asked&&!early||!idle()){busy=false;a.say("새 버전 "+i.name+"이 있습니다. 앱을 다시 열면 업데이트합니다.");return;}
     a.say(i.name+" 버전을 설치합니다. 앱이 닫히면 다시 여세요.");a.toast("업데이트 중 · 앱이 닫히면 다시 여세요.");
     a.prefs.edit().putString("updateFail",i.code+":"+(fail.startsWith(i.code+":")?2:1)).apply();
     new Thread(()->{try{install(data);}catch(Exception e){end("업데이트를 설치하지 못했습니다. 도움말에서 다시 시도하세요.");}},"update").start();
    });
   }catch(Exception e){end(asked?"새 버전을 확인하지 못했습니다. 인터넷 연결을 확인하세요.":null);}
  },"update").start();
 }
 private void end(String s){a.root.post(()->{busy=false;if(s!=null&&!a.isDestroyed()){a.say(s);a.toast(s);}});}
 private void install(byte[] data)throws Exception{
  PackageInstaller p=a.getPackageManager().getPackageInstaller();
  for(PackageInstaller.SessionInfo s:p.getMySessions())try{p.abandonSession(s.getSessionId());}catch(RuntimeException ignored){}
  PackageInstaller.SessionParams q=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
  q.setAppPackageName(a.getPackageName());q.setSize(data.length);
  if(Build.VERSION.SDK_INT>=31)q.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
  int id=p.createSession(q);
  try(PackageInstaller.Session s=p.openSession(id)){
   try(OutputStream o=s.openWrite("app.apk",0,data.length)){o.write(data);s.fsync(o);}
   Intent back=new Intent(a,UpdateResult.class).setAction("kr.matchpilot.app.UPDATE");
   s.commit(PendingIntent.getBroadcast(a,7,back,PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0)).getIntentSender());
  }
 }
 void result(Intent in){
  int state=in.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
  if(state==PackageInstaller.STATUS_SUCCESS)return;
  busy=false;if(a.isDestroyed())return;
  if(state==PackageInstaller.STATUS_PENDING_USER_ACTION){
   Intent ask=in.getParcelableExtra(Intent.EXTRA_INTENT);
   if(ask!=null)try{a.startActivity(ask);a.say("설치 확인 창에서 업데이트를 누르세요.");return;}catch(RuntimeException ignored){}
  }
  a.say(state==PackageInstaller.STATUS_FAILURE_ABORTED?"업데이트를 취소했습니다.":state==PackageInstaller.STATUS_FAILURE_BLOCKED?"갤럭시가 설치를 막았습니다. 설정 › 보안 및 개인정보 보호 › 보안 위험 자동 차단을 확인하세요.":"업데이트 실패 · 코드 "+state);
 }
}
