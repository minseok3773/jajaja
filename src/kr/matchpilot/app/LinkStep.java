package kr.matchpilot.app;
final class LinkStep {
 enum Next { WAIT, RETRY_HID, ATTACH, CONNECTED, DIFFERENT, NO_BOND, UNAVAILABLE, TIMEOUT }
 final long start;
 private boolean sent,seenBond;
 private long lastTry;
 LinkStep(long start){this.start=start;lastTry=start-2000;}
 Next next(long now,boolean active,boolean matching,boolean busy,boolean bonded,boolean registered){
  if(matching)return Next.CONNECTED;
  if(busy)return Next.DIFFERENT;
  if(now-start>=45000)return bonded?(registered?Next.TIMEOUT:Next.UNAVAILABLE):Next.NO_BOND;
  if(!active)return Next.WAIT;
  if(!bonded)return seenBond?Next.NO_BOND:Next.WAIT;
  seenBond=true;
  if(!registered){
   if(now-lastTry>=2000){lastTry=now;return Next.RETRY_HID;}
   return Next.WAIT;
  }
  if(!sent){sent=true;return Next.ATTACH;}
  return Next.WAIT;
 }
}
