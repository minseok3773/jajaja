package kr.matchpilot.app;
import static kr.matchpilot.app.LinkStep.Next.*;
public class LinkCheck {
 static void eq(LinkStep.Next expected,LinkStep.Next now){if(now!=expected)throw new AssertionError(now+" vs "+expected);}
 public static void main(String[] args){
  LinkStep test=new LinkStep(10);
  eq(WAIT,test.next(50,true,false,false,false,true));
  eq(WAIT,test.next(450,false,false,false,true,true));
  eq(RETRY_HID,test.next(780,true,false,false,true,false));
  eq(WAIT,test.next(1000,true,false,false,true,false));
  eq(ATTACH,test.next(1400,true,false,false,true,true));
  eq(WAIT,test.next(2100,true,false,false,true,true));
  eq(CONNECTED,test.next(3100,true,true,true,true,true));
  eq(TIMEOUT,test.next(47000,true,false,false,true,true));
  eq(UNAVAILABLE,test.next(47000,true,false,false,true,false));
  eq(NO_BOND,test.next(47000,true,false,false,false,true));
  eq(DIFFERENT,new LinkStep(0).next(100,true,false,true,true,true));
  System.out.println("pairing and mouse connection state tests passed");
 }
}
