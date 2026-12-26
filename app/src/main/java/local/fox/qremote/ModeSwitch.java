package local.fox.qremote;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.widget.Switch;

/** One switch, two distinct endpoints. Both the label and thumb are draggable. */
final class ModeSwitch extends View {
    private final Main host;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable pointer,swipe;
    private ValueAnimator animator;
    private float progress,start;
    private boolean dragged;

    ModeSwitch(Main host){
        super(host);
        this.host=host;
        progress=host.swipe?1:0;
        pointer=host.icon("pointer",host.BG,18);
        swipe=host.icon("swipe",host.BG,18);
        p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        setOnClickListener(v->choose(!host.swipe));
        setFocusable(true);
    }
    void choose(boolean arrows){
        if(arrows!=host.swipe)performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        host.mode(arrows);
        if(animator!=null)animator.cancel();
        animator=ValueAnimator.ofFloat(progress,arrows?1:0);
        animator.setDuration(270);
        animator.setInterpolator(new OvershootInterpolator(1.05f));
        animator.addUpdateListener(a->{progress=(float)a.getAnimatedValue();invalidate();});
        animator.start();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        float x=e.getX(),half=getWidth()/2f;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                if(animator!=null)animator.cancel();
                start=x;dragged=false;break;
            case MotionEvent.ACTION_MOVE:
                if(Math.abs(x-start)>host.dp(5))dragged=true;
                if(dragged){progress=Math.max(0,Math.min(1,x/half-.5f));invalidate();}
                break;
            case MotionEvent.ACTION_UP:
                if(dragged)choose(x>=half);
                else performClick();
                break;
            case MotionEvent.ACTION_CANCEL:choose(host.swipe);break;
        }
        return true;
    }
    @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info){
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(Switch.class.getName());info.setCheckable(true);info.setChecked(host.swipe);
        info.setContentDescription(host.swipe?"Swipe navigation. Switch to pointer":"Pointer. Switch to swipe navigation");
    }
    @Override protected void onDraw(Canvas c){
        float half=getWidth()*.5f,h=getHeight(),r=h/2,inset=host.dp(4);
        p.setColor(host.theme.tile);c.drawRoundRect(0,0,getWidth(),h,r,r,p);
        p.setColor(host.swipe?host.theme.alt:host.MINT);
        c.drawRoundRect(inset+half*progress,inset,half*(1+progress)-inset,h-inset,r,r,p);
        for(int i=0;i<2;i++){
            boolean active=i==1?host.swipe:!host.swipe;
            int color=active?host.BG:host.MUTED;
            Drawable icon=i==0?pointer:swipe;
            String label=i==0?"Pointer":"Swipe";
            p.setTextSize(host.dp(13));
            float size=half>=host.dp(90)?host.dp(17):0;
            float offset=size>0?size+host.dp(5):0;
            float left=i*half+(half-offset-p.measureText(label))/2;
            if(size>0){
                icon.setTint(color);icon.setBounds((int)left,(int)(r-size/2),(int)(left+size),(int)(r+size/2));
                icon.draw(c);
            }
            p.setColor(color);c.drawText(label,left+offset,r-(p.ascent()+p.descent())/2,p);
        }
    }
}
