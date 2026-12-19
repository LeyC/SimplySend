package lan.nearbox;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ScrollView;

/** A top-edge gesture on the main screen. A refresh never restarts the sharing service. */
final class RefreshScroll extends ScrollView {
    private final Paint label=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
    private final float density=getResources().getDisplayMetrics().density;
    private final Runnable refresh;
    private float x,y,distance;
    private boolean candidate,dragging,done;
    private ValueAnimator animation;
    private final Runnable settle=()->animateDistance(0);
    RefreshScroll(Context context,int accent,Runnable refresh){
        super(context);
        this.refresh=refresh;
        label.setColor(accent);
        label.setTextSize(14*getResources().getDisplayMetrics().scaledDensity);
        label.setTextAlign(Paint.Align.CENTER);
        label.setFakeBoldText(true);
        setOverScrollMode(OVER_SCROLL_NEVER);
    }
    private void move(float offset){
        distance=offset;
        if(getChildCount()>0)getChildAt(0).setTranslationY(offset);
        invalidate();
    }
    private void animateDistance(float to){
        if(animation!=null)animation.cancel();
        animation=ValueAnimator.ofFloat(distance,to);
        animation.addUpdateListener(a->move((Float)a.getAnimatedValue()));
        animation.setDuration(180).start();
    }
    private boolean ready(){return distance>=50*density;}
    private void complete(){
        done=true;
        refresh.run();
        announceForAccessibility(getContext().getString(R.string.pull_done));
        animateDistance(43*density);
        removeCallbacks(settle);
        postDelayed(settle,650);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            x=e.getX();y=e.getY();
            candidate=distance==0&&getScrollY()==0&&y>=getPaddingTop();
            dragging=false;
        }
        if(action==MotionEvent.ACTION_POINTER_DOWN){
            candidate=false;
            if(dragging)move(0);
        }
        if(action==MotionEvent.ACTION_MOVE&&candidate){
            float dy=e.getY()-y,dx=Math.abs(e.getX()-x);
            if(!dragging&&(dy< -slop||dx>slop&&dx>=dy||canScrollVertically(-1)))candidate=false;
            if(!dragging&&candidate&&dy>slop&&dy>dx){
                MotionEvent cancel=MotionEvent.obtain(e);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);cancel.recycle();
                dragging=true;done=false;
            }
            if(dragging){
                boolean armed=ready();
                move(Math.min(80*density,Math.max(0,(dy-slop)*.55f)));
                if(!armed&&ready())performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            }
        }
        if(!dragging)return super.dispatchTouchEvent(e);
        if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP){
            boolean apply=candidate&&action==MotionEvent.ACTION_UP&&ready();
            dragging=candidate=false;
            if(apply)complete();else animateDistance(0);
        }
        return true;
    }
    @Override protected void dispatchDraw(Canvas canvas){
        super.dispatchDraw(canvas);
        if(distance<=0)return;
        label.setAlpha((int)(255*Math.min(1,distance/(35*density))));
        int id=done?R.string.pull_done:ready()?R.string.pull_release:R.string.pull_start;
        canvas.drawText(getContext().getString(id),getWidth()/2f,
            getPaddingTop()+(distance-label.descent()-label.ascent())/2,label);
    }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
        super.onInitializeAccessibilityNodeInfo(info);
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(R.id.refresh_home,getContext().getString(R.string.pull_action)));
    }
    @Override public boolean performAccessibilityAction(int action,Bundle args){
        if(action!=R.id.refresh_home)return super.performAccessibilityAction(action,args);
        scrollTo(0,0);complete();return true;
    }
    @Override protected void onDetachedFromWindow(){
        removeCallbacks(settle);
        if(animation!=null)animation.cancel();
        move(0);super.onDetachedFromWindow();
    }
}
