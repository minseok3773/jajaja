package kr.matchpilot.app;

// The discoverability request, the adapter mode and HID registration are separate.
final class PairStatus {
 static final int UNKNOWN=-1, HIDDEN=0, VISIBLE=1;
 long deadline; int result=-1;
 void finish(int seconds,long now){
  result=Math.max(0,seconds);deadline=now+1000L*result;
 }
 String title(int mode,boolean registered,boolean connected,long now){
  if(connected)return "마우스 연결됨";
  if(mode==VISIBLE){
   long left=(deadline-now+999)/1000;
   if(!registered)return "검색 가능 · 마우스 확인 중";
   return left>0?"검색 가능 · 약 "+left+"초":"검색 가능";
  }
  if(mode==UNKNOWN)return "검색 상태 확인 불가";
  if(result==0)return "검색 허용 취소 또는 실패";
  if(result>0&&now>=deadline)return "검색 시간 종료";
  if(result>0)return "검색 모드 꺼짐";
  return "아이폰 연결 준비";
 }
 static boolean closeReceiver(boolean stopped,boolean receiving){return stopped&&receiving;}
}
