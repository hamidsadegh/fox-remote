package local.fox.qremote;

enum Palette {
    OLD("Old",0xff0d1620,0xff152c36,0xff80f1c4,0xff80c8ff,0xff203342,0xff142330,0xff314958,0xfff0f8ff),
    CLASSIC("Classic",0xff1a1510,0xff30241b,0xffffbf63,0xffff9465,0xff40352b,0xff261f1b,0xff584536,0xfffff3dd),
    MODERN("Modern",0xff080b14,0xff131e32,0xff72f1e2,0xffc7b5ff,0xff202b40,0xff121929,0xff2b354b,0xffeff6ff);
    final String name;
    final int bg,top,accent,alt,tile,base,line,ink;
    Palette(String n,int b,int t,int a,int s,int k,int f,int l,int i){
        name=n;bg=b;top=t;accent=a;alt=s;tile=k;base=f;line=l;ink=i;
    }
}
