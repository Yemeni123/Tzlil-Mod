package T3;
// Fixture only. Compiled into the test APK, never the player.
public class e {
    public static e C(){return new e();}
    public e c(){return this;}
    public final e q=this;
    public final State u=new State();
    public final Favs J0=new Favs();
    public static class Favs {public Object getValue(){return java.util.Collections.emptySet();}}
    public static class State {public State getValue(){return this;}public final Song a=song;}
    public static final Song song=new Song();
    public static class Song {
        public long a=1,e=0;
        public String b="שיר לדוגמה",c="האמן שלי",d="האלבום",o="content://files/audio/1";
    }
    public static int selected=-1;
    public Object o0(){return song;}
    public int Q0(){return 2;}
    public int Y(){return 0;}
    public Item U0(int i){Item t=new Item();if(i==1)t.d.a="שיר שני";return t;}
    public void f0(int i){selected=i;}
    public boolean O(){return true;}
    public long A(){return 225000;}
    public long k0(){return 95000;}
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
