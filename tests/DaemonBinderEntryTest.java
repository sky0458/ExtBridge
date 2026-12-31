import android.os.*;
import com.extbridge.daemon.controller.DaemonBinderEntry;
import com.extbridge.daemon.domain.PeerDeliveryDomain;
import java.util.*;
public final class DaemonBinderEntryTest{
    static int n;
    static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);n++;System.out.println("PASS "+s);}
    static final class Route implements DaemonBinderEntry.Route{
        final String id;final int code;final List<String> calls;final boolean result;
        Route(String name,int c,boolean result,List<String> calls){id=name;code=c;this.result=result;this.calls=calls;}
        public boolean handles(int code){calls.add("handles:"+id);return code==this.code;}
        public boolean transact(int c,Parcel d,Parcel r){calls.add("dispatch:"+id+":"+c);return result;}
    }
    public static void main(String[] args)throws Exception{
        List<String> trace=new ArrayList<>();Route first=new Route("first",10,true,trace),second=new Route("second",10,false,trace),third=new Route("third",27,true,trace),v2=new Route("v2",101,true,trace);
        DaemonBinderEntry b=new DaemonBinderEntry(uid->uid==2000,v2,first,second,third);
        Binder.uid=999;Parcel d=new Parcel(),r=new Parcel();
        check(b.simulate(IBinder.INTERFACE_TRANSACTION,d,r,0)&&r.written.equals("com.extbridge.daemon.IBridgeControl")&&trace.isEmpty()&&d.reads==0,"interface descriptor query remains harmless before auth");
        try{b.simulate(10,d,r,0);throw new AssertionError();}catch(SecurityException ok){}
        check(d.reads==0&&trace.isEmpty(),"untrusted peer denied before descriptor and routes");
        Binder.uid=2000;d.expected="wrong";
        try{b.simulate(10,d,r,0);throw new AssertionError();}catch(SecurityException ok){}
        check(d.reads==1&&trace.isEmpty(),"trusted uid with wrong descriptor never reaches a command");
        d.expected="com.extbridge.daemon.IBridgeControl";trace.clear();
        check(b.simulate(10,d,r,0)&&trace.equals(List.of("handles:first","dispatch:first:10")),"v1 route precedence first match only");
        trace.clear();check(b.simulate(27,d,r,0)&&trace.equals(List.of("handles:first","handles:second","handles:third","dispatch:third:27")),"v1 routes retain composition order");
        trace.clear();check(!b.simulate(10,null,r,0)&&trace.isEmpty(),"v1 null data fails closed");
        trace.clear();check(!b.simulate(100,d,null,0)&&trace.isEmpty(),"v2 null reply rejected");
        trace.clear();int prev=d.reads;check(b.simulate(101,d,r,0)&&d.reads==prev+1&&trace.equals(List.of("dispatch:v2:101")),"v2 supported range uses dedicated route after interface check");
        trace.clear();check(!b.simulate(70,d,r,0)&&Binder.superCalls==1,"unknown v1 opcode delegates to Binder without false success");
        PeerDeliveryDomain peer=new PeerDeliveryDomain();
        check(!peer.admitNeed(499)&&peer.admitNeed(500)&&!peer.admitNeed(999)&&peer.admitNeed(1000),"needBinder broadcast 500ms cadence");
        check(!peer.admitPush(699,false)&&peer.admitPush(700,false)&&!peer.admitPush(1399,false)&&peer.admitPush(1400,false),"old ordinary binder push 700ms cadence");
        check(peer.admitPush(1401,true)&&peer.lastAttempt()==1401&&!peer.admitPush(2000,false),"forced immediate push still sets ordinary throttle base");
        System.out.println("PASS "+n+" actual Binder entry isolated transport and peer timing cases");
    }
}
