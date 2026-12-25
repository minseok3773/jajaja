package kr.matchpilot.app;
import android.graphics.*;
import android.view.*;
import android.widget.FrameLayout;

// Always measure both siblings against the same space. Never clip video to the controls.
final class VideoPane extends FrameLayout {
 ScreenSize size;
 final Paint edge=new Paint();
 final int gap;
 VideoPane(Main a){
  super(a);gap=a.dp(4);setWillNotDraw(false);
  edge.setColor(0xff688298);edge.setStyle(Paint.Style.STROKE);edge.setStrokeWidth(Math.max(1,a.dp(1)));
 }
 void setSize(ScreenSize s){size=s;requestLayout();invalidate();}
 protected void onMeasure(int wm,int hm){
  int w=MeasureSpec.getSize(wm),h=MeasureSpec.getSize(hm);
  setMeasuredDimension(w,h);
  ScreenSize s=size==null?new ScreenSize(w,h):size.fit(w-gap*2,h-gap*2);
  for(int i=0;i<getChildCount();i++)getChildAt(i).measure(
   MeasureSpec.makeMeasureSpec(s.w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(s.h,MeasureSpec.EXACTLY));
 }
 protected void onLayout(boolean changed,int l,int t,int r,int b){
  for(int i=0;i<getChildCount();i++){
   View child=getChildAt(i);
   int w=child.getMeasuredWidth(),h=child.getMeasuredHeight(),x=(r-l-w)/2,y=(b-t-h)/2;
   child.layout(x,y,x+w,y+h);
  }
 }
 protected void onDraw(Canvas c){
  if(size==null||getChildCount()==0)return;
  View v=getChildAt(0);float pad=gap*.5f;
  c.drawRect(v.getLeft()-pad,v.getTop()-pad,v.getRight()+pad,v.getBottom()+pad,edge);
 }
}
