package local.fox.qremote;


import android.graphics.*;

import android.widget.FrameLayout;
import android.animation.ValueAnimator;
import android.view.animation.DecelerateInterpolator;

/** The pad redraws only while touched and during a short release animation. */
final class Orbit extends FrameLayout {
    final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path wave=new Path();
    final float density=getResources().getDisplayMetrics().density;
    final ValueAnimator release=ValueAnimator.ofFloat(1,0);
    Shader spectrum, bloom;
    float fx,fy,pressure;
    boolean swipe;
    final Palette theme;
    int direction=-1;
    Orbit(Main c){
        super(c);theme=c.theme;
        setWillNotDraw(false);
        release.setDuration(420);
        release.setInterpolator(new DecelerateInterpolator());
        release.addUpdateListener(a->{pressure=(float)a.getAnimatedValue();invalidate();});
    }
    void touch(float x,float y,boolean end){
        if(end){release.start();return;}
        release.cancel();fx=x;fy=y;pressure=1;invalidate();
    }
    @Override protected void onDetachedFromWindow(){release.cancel();super.onDetachedFromWindow();}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){
        if(w<=0||h<=0)return;
        spectrum=theme!=Palette.MODERN?new LinearGradient(0,0,w,0,new int[]{theme.line,theme.accent,theme.alt,theme.line},null,Shader.TileMode.CLAMP):new LinearGradient(0,0,w,0,new int[]{0x0020bfff,0xff38f5ea,0xff66baff,0xffa788ff,0xffff94e0,0x008850fc},
            new float[]{0,.17f,.42f,.67f,.85f,1},Shader.TileMode.CLAMP);
        bloom=new RadialGradient(0,0,72*density,0x7787f9ff,0x0013afff,Shader.TileMode.CLAMP);
    }
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),d=density;
        float mid=h*.5f+14*d;
        if(swipe){drawSwipe(c,w,h,mid,d);return;}
        ink.setStyle(Paint.Style.FILL);ink.setShader(null);ink.setColor(0x47486c92);
        for(float x=w/2% (15*d);x<w;x+=15*d)
            for(float y=10*d;y<h-12*d;y+=15*d)c.drawCircle(x,y,.72f*d,ink);
        float amplitude=Math.min(124*d,(h-76*d)*.33f);
        float bend=pressure*(fy-mid)*.95f;
        float offset=pressure*(fx-w*.5f)*.39f;
        ink.setShader(spectrum);ink.setStyle(Paint.Style.STROKE);
        c.save();

        for(int i=0;i<42;i++){
            float t=i/41f;
            float a=t;
            float crest=mid-amplitude*(.22f+1.12f*a);
            float trough=mid+amplitude*(1.02f-.61f*a);
            wave.rewind();
            wave.moveTo(0,mid+amplitude*(.33f-.53f*a));
            wave.cubicTo(.20f*w+offset,crest,.28f*w+offset,trough+amplitude*.85f,
                    .5f*w+offset,mid+amplitude*(.44f-a*.76f)+bend);
            wave.cubicTo(.70f*w+offset,crest-amplitude*.34f,.78f*w+offset,trough+amplitude*.35f,w,mid-amplitude*.12f);
            if(i%4==0){
                ink.setStrokeWidth(10*d);ink.setAlpha(13);c.drawPath(wave,ink);
            }
            ink.setStrokeWidth((i==41||i==0?1.35f:.68f)*d);
            ink.setAlpha((int)(76+155*Math.pow(Math.abs(2*t-1),3)));
            c.drawPath(wave,ink);
        }
        c.restore();
        if(pressure>0){
            c.save();c.translate(fx,fy);
            ink.setShader(bloom);ink.setStyle(Paint.Style.FILL);ink.setAlpha((int)(255*pressure));
            c.drawCircle(0,0,72*d,ink);
            ink.setShader(null);ink.setColor(0xffe6ffff);ink.setAlpha((int)(235*pressure));
            c.drawCircle(0,0,5*d,ink);
            ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(d);
            c.drawCircle(0,0,(24+26*(1-pressure))*d,ink);
            c.restore();
        }
    }


    private void drawSwipe(Canvas c,float w,float h,float mid,float d){
        ink.setShader(null);ink.setStyle(Paint.Style.FILL);
        ink.setColor(theme.alt);ink.setAlpha(17);
        c.drawRoundRect(0,0,w,h,26*d,26*d,ink);
        if(h<134*d)return;
        float unit=Math.min(w*.24f,(h-78*d)*.38f);
        c.save();c.translate(w/2,mid);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeCap(Paint.Cap.ROUND);ink.setStrokeJoin(Paint.Join.ROUND);
        for(int i=0;i<4;i++){
            boolean lit=direction==i;
            for(int j=0;j<3;j++){
                float x=(.36f+j*.26f+(lit?.16f*pressure:0))*unit;
                float size=unit*.16f;
                ink.setColor(theme.alt);
                ink.setAlpha(Math.min(255,210-j*67+(lit?(int)(130*pressure):0)));
                ink.setStrokeWidth(d*(lit?3.5f:2.2f));
                wave.rewind();wave.moveTo(x-size,-size);wave.lineTo(x,0);wave.lineTo(x-size,size);
                c.drawPath(wave,ink);
            }
            c.rotate(90);
        }
        ink.setColor(theme.alt);ink.setStyle(Paint.Style.FILL);
        c.drawCircle(0,0,3*d,ink);c.restore();
        if(pressure>0){
            ink.setAlpha((int)(70*pressure));c.drawCircle(fx,fy,27*d,ink);
        }
    }
}
