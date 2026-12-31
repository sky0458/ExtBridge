import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.*;
import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.service.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
public final class ActivationFacadeTest{
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS "+label);}
    static final class Discovery implements DiscoveryRepository{
        final List<String> calls;boolean started;Discovery( List<String> l){calls=l;}
        public DiscoveryEndpoints snapshot(){return new DiscoveryEndpoints("127.0.0.1",5555,"127.0.0.1",5556);}
        public boolean started(){return started;}
        public void start(Consumer<DiscoveryEndpoints> r){started=true;calls.add("discover");if(r!=null)r.accept(snapshot());}
        public void clearObserver(){calls.add("clear");}
        public void stop(){started=false;calls.add("stop");}
    }
    public static void main(String[] args){
        List<String> calls=new ArrayList<>();Discovery d=new Discovery(calls);
        ExecutorService pool=Executors.newSingleThreadExecutor();
        try{
            ActivationRunService run=new ActivationRunService(new ActivationAttemptDomain(),pool);
            ActivationFacadeService<String> a=new ActivationFacadeService<>(new ActivationFacadeService.Dependencies<String>(){
                public ActivationRunService activation(){return run;}
                public LocalActivationService local(){return new LocalActivationService(new LocalActivationDomain(new LocalAddressesRepository(){
                    public String localIpv4(){return "127.0.0.1";}public boolean ownsNumericAddress(String p){return true;}}));}
                public DiscoveryService discovery(String c){return new DiscoveryService(new DiscoveryDomain(d));}
                public ActivationFlowService flow(String c,Supplier<DiscoveryEndpoints> e,Runnable connected,Runnable check){throw new AssertionError("no activation requested in fixture");}
                public ActivationPreferencesService preferences(String c){throw new AssertionError("no persisted preference requested");}
                public ActivationUtilityService<String> utility(){return new ActivationUtilityService<>(new ActivationUtilityDomain<>(new ActivationUtilityRepository<String>(){
                    public boolean nativeAdbAvailable(String c){return false;}public void stopPrivateAdb(String c){}
                    public String buildPcAdbCommand(){return "pc";}public String buildDaemonBootstrapScript(String p,String h,int id){return "user="+id;}
                    public boolean hasSuBinaryHint(){return false;}
                }));}
            },new ActivationUiDomain<>(new ActivationUiRepository<String>(){
                public String applicationContext(String c){return "app";}
                public void post(Runnable r){r.run();}
                public void logFailure(String t,String m){}
                public int userId(){return 42;}
                public void show(String ctx,String text,DiscoveryEndpoints endpoints){calls.add("show="+endpoints.pairingPort);}
                public void cancel(String c){calls.add("cancel");}
            }));
            ok(a.getDiscoveryState().pairingPort==0&&a.buildDaemonBootstrapScript("stage").equals("user=42"),"T5 activation service default discovery + actual user-id platform port");
            a.showPairingNotification("activity",null);a.stopDiscoveryIfIdle();
            ok(calls.equals(List.of("discover","show=5555","clear"))&&d.started(),"T5 pairing notification owns mDNS after UI observer leaves");
            a.cancelPairingNotification("activity");a.stopDiscoveryIfIdle();
            ok(calls.equals(List.of("discover","show=5555","clear","cancel","stop"))&&!d.started(),"T5 cancelling pairing releases discovery when no UI owner");
            a.startDiscovery("activity",e->calls.add("ui="+e.connectPort));ok(calls.get(calls.size()-1).equals("ui=5556"),"T5 immutable typed discovery callback supplies original endpoint snapshot");
        }finally{pool.shutdownNow();}
    }
}
