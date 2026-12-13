package T3;
// Fixture only. Compiled into the test APK, never the player.
public class e {
    public static e C(){return new e();}
    public e c(){return this;}
    public static final FakePlayer q=new FakePlayer();
    public static class FakePlayer {
        public c2.W observer;
        public void h0(c2.W w){observer=w;}
        public void M0(c2.W w){observer=null;}
        public int c(){return 3;}
        public void f(){paused=true;}
        public boolean E(){return !paused;}
        public boolean O(){return !paused;}
        public Object o0(){return song;}
        public int Q0(){return queueSize;}
        public int Y(){return 0;}
        public Item U0(int i){Item t=new Item();if(i==1)t.d.a="שיר שני";return t;}
        public Item J0(){Item t=U0(index);t.a=""+(index+1);return t;}
    }
    public static int index,queueSize=2;
    public static boolean paused;
    public void W0(){paused=!paused;android.util.Log.i("PanelTest","tile paused="+paused);}
    public void U(){index=1;q.observer.changed();}
    public void m0(){index=0;q.observer.changed();}
    public final State u=new State();
    public final Favs J0=new Favs();
    public static class Favs {public Object getValue(){return java.util.Collections.emptySet();}}
    public static class State {public State getValue(){return this;}public final Song a=index==0?song:other;}
    public static final Song song=new Song();
    static final Song other=new Song();static {other.b="שיר שני";other.a=2;}
    public static class Song {
        public long a=1,e=0;
        public String b="שיר לדוגמה",c="האמן שלי",d="האלבום",o="content://files/audio/1";
    }
    public static int selected=-1;
    public Object o0(){return song;}
    public int Q0(){return queueSize;}
    public int Y(){return 0;}
    public Item U0(int i){Item t=new Item();if(i==1)t.d.a="שיר שני";return t;}
    public void f0(int i){selected=i;}
    public boolean O(){return true;}
    public long A(){return 225000;}
    public static long position=95000;
    public long k0(){return position;}
    public void E0(long ms){position=ms;}
    public Item J0(){return new Item();}
    public static class Item {
        public String a="1";
        public Metadata d=new Metadata();
    }
    public static class Metadata {
        public String a="שיר לדוגמה";
        public String b="האמן שלי";
    }
}
