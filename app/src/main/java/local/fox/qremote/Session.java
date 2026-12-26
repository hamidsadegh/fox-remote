package local.fox.qremote;

abstract class Session {
    interface Status { void show(String status); }
    volatile boolean ready,stopped,off;
    abstract void start();
    abstract void close();
    abstract void key(String code);
    abstract void type(String text);
    abstract void open(String url);
    void mouse(String action,int x,int y){}
}
