import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.model.ActivationState.Phase;
import com.extbridge.helper.sky0458.repo.PrivilegedActivationRepository;
import com.extbridge.helper.sky0458.domain.*;
import com.extbridge.helper.sky0458.service.ActivationFlowService;
import com.extbridge.helper.sky0458.repo.manager.activation.BootstrapCommands;
import java.util.*;
import java.util.concurrent.CancellationException;

/** Execute production pure flows against typed fake ports, never native adb/su/Shizuku. */
public final class ActivationFlowTest {
    static int checks;
    static void ok(boolean b,String what){if(!b)throw new AssertionError(what);checks++;System.out.println("PASS "+what);}
    static class Events implements ActivationProgress {
        List<Phase> phases=new ArrayList<>(); Boolean success;String message;
        boolean cancel=false;
        public void phase(Phase p){requireActive();phases.add(p);}
        public void step(String s){}
        public void result(boolean s,String m){success=s;message=m;}
        public void requireActive(){if(cancel)throw new CancellationException();}
    }
    static class Fake implements PrivilegedActivationRepository {
        List<String> calls=new ArrayList<>();long time;
        int discoveredPort=0,connectAttempts=0,verifications=0;
        boolean firstConnectFails=false,bindReady=true,pushFails=false,stageValid=true,rootDenied=false,shizukuAllowed=true,shizukuStageFails=false,autoClose=false,validHash=true,invalidPair=false;
        String hash(){return validHash?"a".repeat(64):"";}
        ActivationCommandResult ok(String op){calls.add(op);return new ActivationCommandResult(0,"");}
        public String localIpv4(){return "10.0.0.2";}
        public boolean ownsNumericAddress(String address){return "10.0.0.2".equals(address);}
        public boolean nativeAvailable(){return true;}
        public ActivationCommandResult startAdbServer(long t){return ok("start");}
        public ActivationCommandResult pair(String target,String code){calls.add("pair");return invalidPair?new ActivationCommandResult(1,"error "+code):new ActivationCommandResult(0,"paired");}
        public ActivationCommandResult connect(String target,long t){calls.add("connect:"+target);if(firstConnectFails&&connectAttempts++==0)return new ActivationCommandResult(1,"failed");return new ActivationCommandResult(0,"connected to "+target);}
        public String[] stageArtifact(){calls.add("stage");return new String[]{"fixture.jar",hash()};}
        public String artifactSha(){return hash();}
        public boolean stageValid(String path){return stageValid;}
        public String newRemoteStagePath(){return "fixture-remote";}
        public ActivationCommandResult pushArtifact(String target,String local,String remote){calls.add("push");return new ActivationCommandResult(pushFails?1:0,"");}
        public ActivationCommandResult pipeArtifact(String target,String local,String remote){return ok("pipe");}
        public ActivationCommandResult launchAdbDaemon(String target,String remote,boolean pushed,String expectedSha){calls.add("launch:"+pushed);return new ActivationCommandResult(0,"LAUNCH_DONE");}
        public void discardAdbStage(String target,String remote){calls.add("discard");}
        public void closeWifiAdb(String target){calls.add("closeWifi");}
        public boolean autoCloseWifiAdb(){return autoClose;}
        public DiscoveryEndpoints discovery(){return new DiscoveryEndpoints("",0,"10.0.0.2",discoveredPort);}
        public void stopPrivateAdb(){calls.add("cleanup");}
        public void requestBinder(){calls.add("request");verifications++;}
        public boolean binderConnected(){return bindReady&&verifications>=2;}
        public void onConnected(){calls.add("connected");}
        public String rootDiagnostic(){calls.add("rootDiag");return "diagnostic";}
        public String shizukuDiagnostic(){calls.add("shizukuDiag");return "";}
        public long now(){return time;}
        public void sleep(long ms){time+=ms;}
        public boolean shizukuAlive(){return true;}
        public boolean shizukuPreV11(){return false;}
        public boolean shizukuGranted(){return shizukuAllowed;}
        public ArtifactBytes readArtifactBytes(){calls.add("asset");return new ArtifactBytes(new byte[5000],hash());}
        public ActivationCommandResult rootLaunch(String stage,String sha){calls.add("root");return new ActivationCommandResult(rootDenied?12:0,rootDenied?"NO_ROOT":"LAUNCH_DONE");}
        public ActivationCommandResult shizukuStage(String remote,byte[] jar){calls.add("shizukuStage");return new ActivationCommandResult(shizukuStageFails?1:0,shizukuStageFails?"ERR":"STAGE_OK");}
        public ActivationCommandResult shizukuLaunch(String remote,String sha,boolean staged){calls.add("shizukuLaunch:"+staged);return new ActivationCommandResult(0,"LAUNCH_DONE");}
        public void discardShizukuStage(String remote){calls.add("shizukuDiscard");}
        public void enableAutoRoot(){calls.add("autoRoot");}
        public void enableAutoShizuku(){calls.add("autoShizuku");}
        ActivationFlowService service(){return new ActivationFlowService(new WirelessActivationDomain(this),new PrivilegedActivationDomain(this));}
    }
    public static void main(String[] args){
        Fake f=new Fake();Events e=new Events();
        f.firstConnectFails=true;f.pushFails=true;f.autoClose=true;
        f.service().connect("10.0.0.2",36565,e);
        ok(Boolean.TRUE.equals(e.success)&&e.phases.contains(Phase.CONNECTED),"T1 typed flow requires verified Binder connection");
        ok(f.calls.equals(List.of("start","connect:10.0.0.2:36565","connect:127.0.0.1:36565","stage","push","pipe","launch:true","closeWifi","request","request","connected","cleanup")),"T1 original connect/fallback/push-pipe/cleanup order");
        f=new Fake();e=new Events();f.service().pair("127.0.0.1",36565,"111111","",0,e);
        ok(Boolean.TRUE.equals(e.success)&&e.phases.contains(Phase.PAIRED_WAITING_CONNECT)&&!e.phases.contains(Phase.CONNECTED),"T1 pairing-only old successful UI result separate from connected");
        ok(f.calls.equals(List.of("start","pair","cleanup")),"T1 no launch when pairing lacks connection port");
        f=new Fake();e=new Events();f.invalidPair=true;
        f.service().pair("127.0.0.1",36565,"111111","",0,e);
        ok(Boolean.FALSE.equals(e.success)&&!e.message.contains("111111"),"T1 pairing error retains category but redacts secret");
        f=new Fake();e=new Events();f.service().pair("example.com",1234,"111111","",0,e);
        ok(Boolean.FALSE.equals(e.success)&&f.calls.isEmpty(),"T1 foreign pairing rejected before any command");
        f=new Fake();e=new Events();f.validHash=false;f.service().connect("127.0.0.1",1234,e);
        ok(Boolean.FALSE.equals(e.success)&&f.calls.stream().noneMatch(x->x.startsWith("launch")),"T1 no verified bundled SHA no activation");
        f=new Fake();e=new Events();f.bindReady=false;f.service().connect("127.0.0.1",1234,e);
        ok(Boolean.FALSE.equals(e.success)&&f.verifications==48&&f.calls.get(f.calls.size()-1).equals("cleanup"),"T1 old 12s verify budget and cleanup on no Binder");
        f=new Fake();e=new Events();f.rootDenied=true;f.service().root(true,e);
        ok(Boolean.FALSE.equals(e.success)&&f.calls.equals(List.of("stage","root")),"T1 root denial never marks auto or connected");
        f=new Fake();e=new Events();f.service().root(true,e);
        ok(Boolean.TRUE.equals(e.success)&&f.calls.equals(List.of("stage","root","autoRoot","request","request","connected")),"T1 root launch then auto preference and authenticated handshake");
        f=new Fake();e=new Events();f.shizukuAllowed=false;f.service().shizuku(true,e);
        ok(Boolean.FALSE.equals(e.success)&&f.calls.isEmpty(),"T1 Shizuku denied no asset/process access");
        f=new Fake();e=new Events();f.shizukuStageFails=true;f.service().shizuku(true,e);
        ok(Boolean.TRUE.equals(e.success)&&f.calls.equals(List.of("asset","shizukuStage","shizukuLaunch:false","autoShizuku","request","request","connected")),"T1 Shizuku old stdin fallback route then handshake");
        String root=BootstrapCommands.rootScript("/fake/stage.jar","a".repeat(64),0,"/data/local/tmp/extb_sky0458_fake.jar");
        ok(root.indexOf("ERR_STAGE_HASH")<root.indexOf("run_as_shell")&&root.contains("su 2000")&&root.contains("--verify-helper"),"T1 root command stages and verifies before shell attempt");
        String sh=BootstrapCommands.shizukuLaunchScript("/data/local/tmp/extb_sky0458_fake.jar","a".repeat(64),false,0);
        ok(sh.contains("UID_NOW=")&&sh.contains("--verify-helper")&&sh.contains("su 2000"),"T1 Shizuku command maintains shell/verification guards");
        System.out.println("TOTAL FLOW "+checks+" checks");
    }
}
