package local.fox.qremote;

/** Slow drags step every 8 dp. Faster drags use 4 dp detents, retaining the remainder. */
final class Tuner {
    private float last, travel;
    private long time;
    void start(float y,long now){last=y;time=now;travel=0;}
    int move(float y,long now){
        float delta=last-y;
        float speed=Math.abs(delta)/Math.max(1,now-time);
        last=y;time=now;
        if(travel*delta<0)travel=0;
        travel+=delta;
        int pitch=speed>=.6f?4:8;
        int n=(int)(travel/pitch);
        travel-=pitch*n;
        return Math.max(-8,Math.min(8,n));
    }
}
