import com.extbridge.daemon.controller.LegacyInputWireCodec;
import com.extbridge.daemon.domain.LegacyInputDomain;
import com.extbridge.daemon.repo.LegacyInputCommands;
import com.extbridge.daemon.service.LegacyInputService;
import java.util.*;

public final class LegacyInputWireTest {
    static int checks=0;
    static void check(boolean condition,String name){if(!condition)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static final class Repo implements LegacyInputCommands {
        int mode; final List<String> effects=new ArrayList<>();
        public int getMode(){return mode;}
        public void setModeAndSync(int m){mode=m;effects.add("mode="+m);}
        public void back(){effects.add("back");}
        public void home(){effects.add("home");}
        public void mouse(int a,float x,float y){effects.add("mouse="+a+","+x+","+y);}
        public void key(int key,int meta){effects.add("key="+key+","+meta);}
        public void ascii(String s){effects.add("ascii="+s);}
        public void paste(boolean ctrl){effects.add("paste="+ctrl);}
        public void sideTouch(int a,float x,float y){effects.add("side="+a+","+x+","+y);}
        public boolean capturedMouse(int a,float x,float y,float z){effects.add("captured="+a+","+x+","+y+","+z);return a==2;}
        public boolean edgeHover(float x,float y){effects.add("hover="+x+","+y);return x==4;}
        public int cursorX(){return 192;}
        public int cursorY(){return 108;}
        public int lastInjectionStatus(){return -1;}
    }
    static final class Read implements LegacyInputWireCodec.Reader {
        final List<Object> values; int i;
        Read(Object...args){values=Arrays.asList(args);}
        public int readInt(){return (Integer)values.get(i++);}
        public float readFloat(){return (Float)values.get(i++);}
        public String readString(){return (String)values.get(i++);}
    }
    static List<Integer> call(LegacyInputWireCodec codec,int code,Object...args){
        Read read=new Read(args);
        List<Integer> result=new ArrayList<>();
        if(!codec.transact(code,read,result::add)||read.i!=args.length)throw new AssertionError("wire consumption "+code);
        return result;
    }
    public static void main(String[] args){
        Repo r=new Repo();LegacyInputWireCodec c=new LegacyInputWireCodec(new LegacyInputService(new LegacyInputDomain(r)));
        check(call(c,10).equals(List.of(1))&&r.effects.equals(List.of("mode=1")),"T1 daemon v1 10 toggle and sync");
        check(call(c,10).equals(List.of(0))&&call(c,14).equals(List.of(0)),"T1 daemon v1 10/14 roundtrip");
        check(call(c,19,-42).equals(List.of(1))&&call(c,19,0).equals(List.of(0)),"T1 daemon v1 19 original nonzero normalization");
        check(call(c,11).isEmpty()&&call(c,13).isEmpty()&&r.effects.subList(r.effects.size()-2,r.effects.size()).equals(List.of("back","home")),"T1 daemon v1 11/13 no invented result");
        check(call(c,17,8,1.25f,-2.5f).equals(List.of(192,108,-1))&&r.effects.get(r.effects.size()-1).equals("mouse=8,1.25,-2.5"),"T1 daemon v1 17 input order and failure result");
        check(call(c,18,0,42,9,null).equals(List.of(1))&&r.effects.get(r.effects.size()-1).equals("key=42,9"),"T1 daemon v1 18 key");
        check(call(c,18,1,0,0,"test").equals(List.of(1))&&r.effects.get(r.effects.size()-1).equals("ascii=test"),"T1 daemon v1 18 text");
        check(call(c,18,2,1,0,null).equals(List.of(1))&&r.effects.get(r.effects.size()-1).equals("paste=true"),"T1 daemon v1 18 ctrl paste");
        check(call(c,18,2,7,0,null).equals(List.of(1))&&r.effects.get(r.effects.size()-1).equals("paste=false"),"T1 daemon v1 18 ordinary paste");
        int n=r.effects.size();
        check(call(c,18,77,0,0,null).equals(List.of(1))&&r.effects.size()==n,"T1 daemon v1 18 unknown sub ack with no effect");
        check(call(c,41,3,11f,22f).equals(List.of(1))&&r.effects.get(r.effects.size()-1).equals("side=3,11.0,22.0"),"T1 daemon v1 41 direct side touch");
        check(call(c,42,2,1f,2f,3f).equals(List.of(1,192,108))&&call(c,42,7,1f,2f,3f).equals(List.of(0,192,108)),"T1 daemon v1 42 bool then coordinates");
        check(call(c,43,4f,8f).equals(List.of(1,192,108))&&call(c,43,1f,8f).equals(List.of(0,192,108)),"T1 daemon v1 43 entry result");
        check(c.transact(11,new Read(),null)&&c.transact(18,new Read(1,0,0,"oneway"),null),"T1 daemon v1 null reply still effects");
        check(!LegacyInputWireCodec.handles(12)&&!c.transact(12,new Read(),null),"T1 daemon unrelated opcode not consumed");
        System.out.println("TOTAL DAEMON INPUT "+checks+" checks");
    }
}
