import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.model.ActivationState.*;
import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.service.*;
import com.extbridge.helper.sky0458.repo.LocalAddressesRepository;
import com.extbridge.helper.sky0458.repo.DiscoveryRepository;
import com.extbridge.helper.sky0458.repo.ActivationPreferences;
import com.extbridge.helper.sky0458.model.ActivationPreferenceFlag;
import com.extbridge.helper.sky0458.repo.manager.*;
import com.extbridge.helper.sky0458.repo.manager.activation.BootstrapCommands;
import java.util.*;
import java.util.concurrent.*;

public class ActivationIpcTest {
    static int checks;
    static void ok(boolean result,String test){if(!result)throw new AssertionError(test);checks++;System.out.println("PASS "+test);}
    static class Reader implements LegacyStatusCodec.Reader {
        final List<Object> values;int pos;
        Reader(Object... values){this.values=Arrays.asList(values);}
        public int readInt(){return (Integer)values.get(pos++);}
        public String readString(){return (String)values.get(pos++);}
        public int dataAvail(){int n=0;for(int i=pos;i<values.size();i++){Object o=values.get(i);n+=o instanceof String?4+((((String)o).length()+1)*2+3)/4*4:4;}return n;}
    }
    public static void main(String[] args)throws Exception{
        ActivationAttemptDomain domain=new ActivationAttemptDomain();
        long a=domain.begin(Route.WIRELESS_PAIR);
        ok(a>0&&domain.active(a)&&domain.begin(Route.ROOT)==0,"T1 one active attempt, no queued duplicate activation");
        ok(domain.phase(a,Phase.PAIRING)&&domain.phase(a,Phase.AWAITING_CONNECT),"T1 typed pairing and connection progression");
        ok(domain.phase(a,Phase.PAIRED_WAITING_CONNECT)&&domain.snapshot().terminal(),"T1 paired alone not daemon connected");
        ok(domain.begin(Route.SHIZUKU)==0&&domain.canNotify(a),"T1 terminal result but worker still owns cleanup");
        domain.finishWorker(a);long b=domain.begin(Route.WIRELESS_CONNECT);
        ok(b>a&&!domain.canNotify(a)&&!domain.phase(a,Phase.CONNECTED),"T1 stale prior completion cannot cover new result");
        domain.cancel();
        ok(!domain.active(b)&&!domain.canNotify(b)&&domain.snapshot().phase==Phase.CANCELLED,"T1 stop fence explicit terminal");
        domain.finishWorker(b);
        ExecutorService executor=Executors.newSingleThreadExecutor();
        try{
            ActivationRunService run=new ActivationRunService(new ActivationAttemptDomain(),executor);
            CountDownLatch entered=new CountDownLatch(1),released=new CountDownLatch(1);
            ok(run.submit(Route.ROOT,attempt->{entered.countDown();try{Thread.sleep(10000);}catch(InterruptedException expected){}finally{
                released.countDown();
            }}),"T1 start actual serial mock worker");
            ok(entered.await(2,TimeUnit.SECONDS)&&!run.submit(Route.SHIZUKU,a2->{}),"T1 coalesce concurrent attempt");
            run.cancel();
            ok(released.await(2,TimeUnit.SECONDS)&&run.state().phase==Phase.CANCELLED,"T1 cancel interrupts local worker");
            CountDownLatch cleaned=new CountDownLatch(1);run.afterIdle(cleaned::countDown);
            ok(cleaned.await(2,TimeUnit.SECONDS),"T1 cleanup sequenced after cancellation");
        }finally{executor.shutdownNow();}
        PairingInput p=PairingInputDomain.parse("551857：36565","127.0.0.1",1,"10.0.0.2");
        ok(p.port==36565&&p.code.equals("551857")&&p.host.equals("127.0.0.1"),"T1 original colon code/port syntax");
        p=PairingInputDomain.parse("36565 551857","",1,"10.0.0.2");
        ok(p.port==36565&&p.code.equals("551857")&&p.host.equals("10.0.0.2"),"T1 original port/code syntax");
        p=PairingInputDomain.parse("10.0.0.2 36565 551857","",0,"127.0.0.1");
        ok(p.host.equals("10.0.0.2")&&p.port==36565,"T1 full host/port/code syntax");
        int[] calls={0};
        LocalActivationService network=new LocalActivationService(new LocalActivationDomain(new LocalAddressesRepository(){
            public String localIpv4(){return "10.0.0.2";}
            public boolean ownsNumericAddress(String v){calls[0]++;return v.equals("10.0.0.2")||v.equals("fe80::1");}
        }));
        ok(network.allowed("localhost")&&network.allowed("[::1]")&&calls[0]==0,"T1 loopback without network lookup");
        ok(!network.allowed("example.com")&&!network.allowed("deadbeef")&&!network.allowed("999.1.1.1")&&calls[0]==0,"T1 no hostnames or invalid dotted addresses reach repo");
        ok(network.allowed("10.0.0.2")&&network.allowed("[fe80::1%wlan0]")&&!network.allowed("8.8.8.8"),"T1 local numeric allow, foreign numeric deny");
        String cmd=BootstrapCommands.buildShellSwapAndLaunchScript("'/data/local/tmp/extb_sky0458_fake.jar'","a".repeat(64));
        ok(cmd.indexOf("--verify-helper")>=0&&cmd.indexOf("--verify-helper")<cmd.indexOf("--stop"),"T1 generated command verifies identity before stopping");
        ok(cmd.contains("ERR_JAR_SHA256")&&cmd.contains("ERR_FINAL_SHA256")&&cmd.contains("com.extbridge.helper.sky0458"),"T1 hash and fork path guards remain");
        ok(BootstrapCommands.buildPcAdbCommand().contains("--verify-helper"),"T1 PC command remains fail closed");
        OwnedConnection<Object> lease=new OwnedConnection<>();Object one=new Object(),two=new Object();
        lease.install(one);long generation=lease.generation();lease.install(two);
        ok(!lease.clear(one)&&lease.current()==two&&lease.generation()>generation,"T1 stale Binder death cannot clear replacement");
        ok(lease.clear(two)&&lease.current()==null,"T1 current Binder death clears exactly lease");
        Object[] core={8,19,3440,1440,6000,2560,1440,240,6000,1,100,200,2,"1:3440x1440@60.0","BBQ"};
        LegacyStatusRecord status=new LegacyStatusRecord();
        ok(LegacyStatusCodec.decode(status,new Reader(core))&&status.connected&&status.extId==8&&status.physFps==60&&status.mirrorMode==0,"T1 v1 minimum old status optional defaults");
        List<Object> full=new ArrayList<>(Arrays.asList(core));full.addAll(Arrays.asList(1,0,3,-2,1,65,"a.b","c.d",2,22,1920,1080,100,0,2000,1440));
        status=new LegacyStatusRecord();
        ok(LegacyStatusCodec.decode(status,new Reader(full.toArray()))&&status.mirrorMode==1&&status.virtRot==3&&status.splitRatioPct==65&&status.sideVdId==22&&status.mirH==1440,"T1 full v1 status raw fields/order");
        status=new LegacyStatusRecord();
        ok(!LegacyStatusCodec.decode(status,new Reader(8,19))&&!status.connected,"T1 truncated core never claims Binder connected");
        Object[] bad=Arrays.copyOf(core,core.length+6);bad[15]=1;bad[16]=0;bad[17]=0;bad[18]=1;bad[19]=1;bad[20]=50;
        status=new LegacyStatusRecord();
        ok(!LegacyStatusCodec.decode(status,new Reader(bad))&&!status.connected,"T1 split tail truncated, fail closed");
        int[] ownership={0,0};
        DiscoveryService discovery=new DiscoveryService(new DiscoveryDomain(new DiscoveryRepository(){
            public DiscoveryEndpoints snapshot(){return new DiscoveryEndpoints("127.0.0.1",1234,"",0);}
            public boolean started(){return true;}
            public void start(java.util.function.Consumer<DiscoveryEndpoints> observer){if(observer!=null)observer.accept(snapshot());}
            public void clearObserver(){ownership[0]++;}
            public void stop(){ownership[1]++;}
        }));
        discovery.stopIfIdle(true);ok(ownership[0]==1&&ownership[1]==0,"T1 notification owns discovery after UI closes");
        discovery.stopIfIdle(false);ok(ownership[1]==1,"T1 idle discovery stops when no notification owner");
        Map<ActivationPreferenceFlag,Boolean> values=new EnumMap<>(ActivationPreferenceFlag.class);
        ActivationPreferencesService prefs=new ActivationPreferencesService(new ActivationPreferencesDomain(new ActivationPreferences(){
            public boolean enabled(ActivationPreferenceFlag flag){return values.getOrDefault(flag,false);}
            public void set(ActivationPreferenceFlag flag,boolean enabled){values.put(flag,enabled);}
        }));
        ok(!prefs.enabled(ActivationPreferenceFlag.AUTO_ROOT)&&!prefs.enabled(ActivationPreferenceFlag.AUTO_SHIZUKU)&&!prefs.enabled(ActivationPreferenceFlag.AUTO_CLOSE_WIFI_ADB),"T1 activation pref defaults disabled");
        prefs.set(ActivationPreferenceFlag.AUTO_SHIZUKU,true);
        ok(prefs.enabled(ActivationPreferenceFlag.AUTO_SHIZUKU)&&!prefs.enabled(ActivationPreferenceFlag.AUTO_ROOT),"T1 separate prior explicit auto activation flags");
        System.out.println("TOTAL ACTIVATION "+checks+" checks");
    }
}
