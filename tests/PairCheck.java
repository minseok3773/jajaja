package kr.matchpilot.app;
public class PairCheck {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  PairStatus p=new PairStatus();p.finish(120,5000);
  check(p.title(1,true,false,5000).equals("검색 가능 · 약 120초"));
  check(p.title(1,true,false,65000).equals("검색 가능 · 약 60초"));
  check(p.title(0,true,false,65000).equals("검색 모드 꺼짐"));
  check(p.title(0,true,false,125000).equals("검색 시간 종료"));
  check(p.title(1,false,false,65000).contains("마우스 확인 중"));
  check(p.title(-1,true,false,7000).equals("검색 상태 확인 불가"));
  p.finish(0,55000);
  check(p.title(0,true,false,55000).contains("취소"));
  check(p.title(1,true,false,55000).equals("검색 가능"));
  check(p.title(0,true,true,55000).equals("마우스 연결됨"));
  check(!PairStatus.closeReceiver(false,true)&&!PairStatus.closeReceiver(true,false)&&!PairStatus.closeReceiver(false,false));
  check(PairStatus.closeReceiver(true,true));
  System.out.println("Pair status and receiver tests passed");
 }
}
