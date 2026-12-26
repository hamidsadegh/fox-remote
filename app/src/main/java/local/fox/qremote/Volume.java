package local.fox.qremote;

import android.graphics.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Bundle;

/** Relative tuning drum. No absolute volume is reported by the TV. */
final class Volume extends View {
    private final Main host;
    private final Tuner tuner=new Tuner();
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF body=new RectF();
    private final float d=getResources().getDisplayMetrics().density;
    private Shader drum;
    private float start,offset;
    private boolean dragged,cancelled;
    private int pending;
    private final Runnable pump=new Runnable(){
        public void run(){
            if(pending==0||!isShown()||!host.active||host.link==null||!host.link.ready){
                pending=0;return;
            }
            int direction=Integer.signum(pending);
            pending-=direction;
            step(direction);
            if(pending!=0)postDelayed(this,42);
        }
    };
    void cancelSteps(){pending=0;removeCallbacks(pump);}
    @Override protected void onDetachedFromWindow(){cancelSteps();super.onDetachedFromWindow();}
    Volume(Main host){
        super(host);
        this.host=host;
        setFocusable(true);
        setContentDescription("TV volume. Slide up or down. Tap plus or minus for one step.");
        setOnClickListener(v->host.toast("Slide up or down for volume"));
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){
        if(w<=0||h<=0)return;
        Palette a=host.theme;
        body.set(1*d,1*d,w-d,h-d);
        drum=new LinearGradient(0,0,0,h,new int[]{a.bg,a.base,a.tile,a.base,a.bg},null,Shader.TileMode.CLAMP);
    }
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),r=w*.28f;
        Palette a=host.theme;
        p.setShader(drum);p.setStyle(Paint.Style.FILL);c.drawRoundRect(body,r,r,p);
        p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d);
        p.setColor(a.line);c.drawRoundRect(body,r,r,p);
        p.setStrokeCap(Paint.Cap.ROUND);
        float pitch=Math.min(6*d,h*.06f);
        for(int i=-12;i<=12;i++){
            float y=h*.5f+i*pitch+offset%(4*pitch);
            if(y<h*.24f||y>h*.76f)continue;
            p.setColor(i%4==0?a.ink:0xff9aacc2);
            p.setAlpha((int)(210*(1-Math.abs(y-h/2)/(.32f*h))));
            float side=(i%4==0?.24f:.35f)*w;
            c.drawLine(side,y,w-side,y,p);
        }
        p.setColor(a.accent);p.setStrokeWidth(2*d);
        c.drawLine(w*.11f,h/2,w*.89f,h/2,p);
        p.setStyle(Paint.Style.FILL);c.drawCircle(w*.11f,h/2,2.7f*d,p);
        p.setColor(a.ink);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(Math.min(22*d,h*.28f));
        float off=-(p.ascent()+p.descent())/2;
        c.drawText("+",w/2,h*.14f+off,p);c.drawText("−",w/2,h*.86f+off,p);
    }
    void step(int n){
        if(host.link==null||!host.link.ready){host.toast("Connect to the TV first");return;}
        host.key(n>0?"VOLUP":"VOLDOWN");
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        offset-=n*6*d;invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        int a=e.getActionMasked();
        float y=e.getY()/d;
        if(a==MotionEvent.ACTION_DOWN){
            start=y;cancelSteps();cancelled=dragged=false;tuner.start(y,e.getEventTime());setPressed(true);
        }
        if(e.getPointerCount()>1||a==MotionEvent.ACTION_CANCEL)cancelled=true;
        if(cancelled)cancelSteps();
        if(!cancelled){
            if(Math.abs(y-start)>5)dragged=true;
            int n=tuner.move(y,e.getEventTime());
            if(n!=0){
                dragged=true;
                if(pending*n<0)cancelSteps();
                boolean schedule=pending==0;
                pending=Math.max(-8,Math.min(8,pending+n));
                if(schedule)pump.run();
            }
            if(a==MotionEvent.ACTION_UP&&!dragged){
                if(e.getY()<getHeight()*.36f)step(1);
                else if(e.getY()>getHeight()*.64f)step(-1);
                else performClick();
            }
        }
        if(cancelled||a==MotionEvent.ACTION_UP)setPressed(false);
        return true;
    }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
        super.onInitializeAccessibilityNodeInfo(info);
        info.setScrollable(true);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int action,Bundle args){
        if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD){step(1);return true;}
        if(action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){step(-1);return true;}
        return super.performAccessibilityAction(action,args);
    }
}
