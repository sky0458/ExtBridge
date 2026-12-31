import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.repo.*;
import com.extbridge.helper.sky0458.service.*;
import java.util.*;

public final class HelperEntrypointTest {
    static final class Provider implements ProviderCommandRepository<String,String>{
        List<String> calls=new ArrayList<>();boolean stopped;
        public boolean stopping(){return stopped;}
        public boolean matchesLiveDescriptor(String b){calls.add("descriptor");return "valid".equals(b);}
        public void installBinder(String b){calls.add("install");}
        public void ensureStarted(String c){calls.add("start");}
        public void refresh(String c){calls.add("refresh");}
        public void broadcastSync(String c){calls.add("broadcast");}
        public void edgeCapture(boolean e){calls.add("edge="+e);}
    }
    static final class Running implements BridgeRuntimeHooks{
        List<String> calls;boolean destroyed;Running(List<String> c){calls=c;}
        public boolean destroyed(){return destroyed;}
        public void refresh(){calls.add("refresh");}
        public void edgeCapture(boolean e){calls.add("edge="+e);}
    }
    static void ok(boolean b,String what){if(!b)throw new AssertionError(what);System.out.println("PASS "+what);}
    public static void main(String[] args){
        Provider p=new Provider();ProviderCommandService<String,String> s=new ProviderCommandService<>(new ProviderCommandDomain<>(p));
        p.stopped=true;ok(s.setBinder("app",()->{throw new AssertionError("stop must precede extras decode");})==ProviderReply.DENIED&&p.calls.isEmpty(),"T5 provider stop rejects before Binder decode");
        p.stopped=false;ok(s.setBinder("app",()->"invalid")==ProviderReply.EMPTY&&p.calls.equals(List.of("descriptor")),"T5 provider invalid descriptor yields legacy empty bundle");
        p.calls.clear();ok(s.setBinder("app",()->"valid")==ProviderReply.OK_WITH_PROCESS_TOKEN&&p.calls.equals(List.of("descriptor","install","start","refresh")),"T5 provider verified bind/start/refresh ordering and process token");
        p.calls.clear();ok(s.syncState("app")==ProviderReply.OK&&p.calls.equals(List.of("refresh","broadcast")),"T5 provider sync refresh before broadcast");
        p.calls.clear();p.stopped=true;ok(s.syncState("app")==ProviderReply.OK&&s.edgeCapture(()->{throw new AssertionError("stopped no decode");})==ProviderReply.OK&&p.calls.isEmpty(),"T5 stopped sync and edge ack without effects");
        p.stopped=false;ok(s.syncState(null)==ProviderReply.OK&&s.edgeCapture(()->false)==ProviderReply.OK&&p.calls.equals(List.of("edge=false")),"T5 null context sync and false edge semantics");
        List<String> log=new ArrayList<>();BridgeRuntimeService<String> life=new BridgeRuntimeService<>(new BridgeRuntimeDomain<>(ctx->log.add("start="+ctx)));
        life.ensureStarted(null);ok(log.isEmpty(),"T5 null service context never starts");
        life.ensureStarted("app");ok(log.equals(List.of("start=app")),"T5 absent runtime uses platform start");
        log.clear();Running running=new Running(log);life.publish(running);life.ensureStarted("app");ok(log.equals(List.of("refresh")),"T5 live runtime only refreshes");
        log.clear();running.destroyed=true;life.ensureStarted("app");ok(log.equals(List.of("start=app")),"T5 destroyed runtime restarts");
        log.clear();life.setStopping(true);life.ensureStarted("app");life.refresh("app");ok(log.isEmpty(),"T5 user stop gates lifecycle start and poll");
        life.setStopping(false);life.publish(null);life.refresh("app");life.edgeCapture(true);ok(log.isEmpty(),"T5 unpublished runtime receives no effect");
        life.publish(running);life.edgeCapture(false);ok(log.equals(List.of("edge=false")),"T5 explicit callback routes edge release");
        log.clear();NavigationService<String> nav=new NavigationService<>(new NavigationDomain<>());
        nav.observe(()->log.add("running="+nav.running()));nav.action(1);
        ok(log.isEmpty()&&nav.context()==null,"T5 accessibility disconnected no global action");
        nav.connect("access",code->log.add("action="+code));nav.action(3);nav.disconnect();
        ok(log.equals(List.of("running=true","action=3","running=false"))&&nav.context()==null,"T5 accessibility lifecycle state + framework action routing");
        log.clear();PairNotificationService<String> pair=new PairNotificationService<>(new PairNotificationDomain<>(new PairNotificationRepository<String>(){
            public void keepProcessAlive(String c){log.add("start="+c);}public boolean connected(){return false;}
        }));
        ok(pair.text(null).isEmpty()&&pair.text("    ").isEmpty()&&pair.text(" 123456 ").equals("123456"),"T5 inline pairing preserves raw trim and blank behavior");
        pair.keepProcessAlive("app");ok(!pair.connected()&&log.equals(List.of("start=app")),"T5 inline pairing uses runtime and real connected-status ports");
    }
}
