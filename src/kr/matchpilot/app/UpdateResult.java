package kr.matchpilot.app;
import android.content.*;
// Hears how the installation ended. After a replacement it tries to open the app again, which Android may refuse.
public class UpdateResult extends BroadcastReceiver {
 public void onReceive(Context c,Intent in){
  if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(in.getAction())){
   try{c.startActivity(new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(RuntimeException ignored){}
  }else if(Updater.current!=null)Updater.current.result(in);
 }
}
