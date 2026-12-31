package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.model.ActivationState;
import com.extbridge.helper.sky0458.model.ActivationState.*;
import com.extbridge.helper.sky0458.model.DiscoveryEndpoints;
import java.util.function.Supplier;
public final class ActivationFacadeService<C> {
    private static final String TAG = "ExtBridgeAdb";
    private final ActivationRunService ACTIVATION;
    private final LocalActivationService LOCAL;
    private final ThreadLocal<ActivationRunService.Attempt> ATTEMPT=new ThreadLocal<>();

    public interface DiscoveryListener {void onDiscoveryUpdated(DiscoveryEndpoints state);}

    public interface ProgressListener {
        void onStep(String message);
        void onResult(boolean success, String message);
    }

    private volatile com.extbridge.helper.sky0458.service.DiscoveryService DISCOVERY;
    private volatile boolean sPairNotifShowing = false;

    public interface Dependencies<C> {
        ActivationRunService activation();
        LocalActivationService local();
        DiscoveryService discovery(C context);
        ActivationFlowService flow(C context,Supplier<DiscoveryEndpoints> endpoints,Runnable connected,Runnable check);
        ActivationPreferencesService preferences(C context);
        ActivationUtilityService<C> utility();
    }
    private final Dependencies<C> deps;
    private final com.extbridge.helper.sky0458.domain.ActivationUiDomain<C> platform;
    private final ActivationUtilityService<C> utility;
    public ActivationFacadeService(Dependencies<C> dependencies,com.extbridge.helper.sky0458.domain.ActivationUiDomain<C> platform){
        deps=java.util.Objects.requireNonNull(dependencies);this.platform=platform;
        ACTIVATION=deps.activation();LOCAL=deps.local();utility=deps.utility();
    }

    public ActivationState activationState(){return ACTIVATION.state();}
    public String getLocalIpv4(){return LOCAL.localIpv4();}
    private boolean isAllowedLocalHost(String host){return LOCAL.allowed(host);}
    public String buildPcAdbCommand(){return utility.buildPcAdbCommand();}
    private interface Work {void run();}
    private void submit(Route route,ProgressListener listener,Work action){
        boolean accepted=ACTIVATION.submit(route,attempt->{
            ATTEMPT.set(attempt);
            try{attempt.requireActive();action.run();}
            catch(java.util.concurrent.CancellationException cancelled){/* stale callbacks suppressed */}
            catch(Throwable failure){postResult(listener,false,"执行异常: "+failure.getClass().getSimpleName());}
            finally{ATTEMPT.remove();}
        });
        if(!accepted)postResult(listener,false,"已有激活流程进行中，请等待结束");
    }
    private void phase(Phase phase){
        ActivationRunService.Attempt attempt=ATTEMPT.get();
        if(attempt!=null){attempt.requireActive();attempt.phase(phase);}
    }
    private void requireActive(){
        ActivationRunService.Attempt attempt=ATTEMPT.get();
        if(attempt!=null)attempt.requireActive();
    }
    public synchronized DiscoveryEndpoints getDiscoveryState(){
        return DISCOVERY==null?new DiscoveryEndpoints("",0,"",0):DISCOVERY.snapshot();
    }
    public synchronized void startDiscovery(C ctx,DiscoveryListener listener){
        if(ctx==null)return;
        if(DISCOVERY==null)DISCOVERY=deps.discovery(ctx);
        DISCOVERY.start(listener==null?null:listener::onDiscoveryUpdated);
    }
    public synchronized void stopDiscoveryIfIdle(){if(DISCOVERY!=null)DISCOVERY.stopIfIdle(sPairNotifShowing);}
    public synchronized void stopDiscovery(){if(DISCOVERY!=null)DISCOVERY.stop();}

    private void stopLocalAdbServerSync(C appCtx){utility.stopPrivateAdb(appCtx);}

    public void killLocalAdbServerAsync(final C ctx) {
        if (ctx == null) return;
        final C appCtx = platform.applicationContext(ctx);
        ACTIVATION.cancelAndAfterIdle(() -> stopLocalAdbServerSync(appCtx));
    }

    public boolean isNativeAdbAvailable(C ctx){return utility.nativeAdbAvailable(ctx);}

    public void pairAndBootstrapAsync(
            final C ctx,
            final String pairHost,
            final int pairPort,
            final String pairCode,
            final String connectHost,
            final int connectPort,
            final ProgressListener listener) {
        final C appCtx = platform.applicationContext(ctx);
        submit(Route.WIRELESS_PAIR,listener,() -> {
            try {
                pairAndBootstrapSync(appCtx, pairHost, pairPort, pairCode, connectHost, connectPort, listener);
            } catch (Throwable t) {
                platform.logFailure(TAG,"pairAndBootstrap failed: "+t.getClass().getSimpleName());
                postResult(listener,false,"执行异常: "+t.getClass().getSimpleName());
            }
        });
    }

    public void connectAndBootstrapAsync(
            final C ctx,
            final String connectHost,
            final int connectPort,
            final ProgressListener listener) {
        final C appCtx = platform.applicationContext(ctx);
        submit(Route.WIRELESS_CONNECT,listener,() -> {
            try {
                connectAndBootstrapSync(appCtx, connectHost, connectPort, listener);
            } catch (Throwable t) {
                platform.logFailure(TAG,"connectAndBootstrap failed: "+t.getClass().getSimpleName());
                postResult(listener,false,"执行异常: "+t.getClass().getSimpleName());
            }
        });
    }

    public void pairFromNotificationAsync(
            final C ctx,
            final String rawInput,
            final ProgressListener listener) {
        final C appCtx = platform.applicationContext(ctx);
        submit(Route.NOTIFICATION_PAIR,listener,() -> {
            DiscoveryEndpoints ds = getDiscoveryState();
            com.extbridge.helper.sky0458.model.PairingInput parsed=utility.parsePairing(rawInput,ds.pairingHost,ds.pairingPort,getLocalIpv4());
            String code=parsed.code,host=parsed.host;
            int pairPort=parsed.port;

            if (code.isEmpty()) {
                postResult(listener, false, "请输入 6 位配对码");
                return;
            }
            if (!isAllowedLocalHost(host)) {
                postResult(listener, false, "安全拦截：配对地址仅允许本机 IP（拒绝外部地址 " + host + "）");
                return;
            }
            if (pairPort <= 0 || pairPort > 65535) {
                postResult(listener, false, "未自动发现配对端口，请按「配对码:端口」输入（例如 551857:36565）");
                return;
            }
            pairAndBootstrapSync(appCtx, host, pairPort, code, ds.connectHost, ds.connectPort, listener);
        });
    }

    private com.extbridge.helper.sky0458.service.ActivationFlowService activationFlow(C ctx) {
        return deps.flow(ctx,()->{
            DiscoveryEndpoints ds=getDiscoveryState();
            return new com.extbridge.helper.sky0458.model.DiscoveryEndpoints(ds.pairingHost,ds.pairingPort,ds.connectHost,ds.connectPort);
        },()->cancelPairingNotification(ctx),this::requireActive);
    }
    private com.extbridge.helper.sky0458.model.ActivationProgress progress(ProgressListener listener){
        return new com.extbridge.helper.sky0458.model.ActivationProgress(){
            public void phase(Phase p){ActivationFacadeService.this.phase(p);}
            public void step(String text){postStep(listener,text);}
            public void result(boolean ok,String text){postResult(listener,ok,text);}
            public void requireActive(){ActivationFacadeService.this.requireActive();}
        };
    }
    private void pairAndBootstrapSync(C ctx,String host,int port,String code,String connect,int connectPort,ProgressListener listener){
        activationFlow(ctx).pair(host,port,code,connect,connectPort,progress(listener));
    }
    private void connectAndBootstrapSync(C ctx,String host,int port,ProgressListener listener){
        activationFlow(ctx).connect(host,port,progress(listener));
    }

    private com.extbridge.helper.sky0458.service.ActivationPreferencesService activationPrefs(C ctx){return deps.preferences(ctx);}
    public boolean isAutoCloseWifiAdbEnabled(C ctx){return activationPrefs(ctx).enabled(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_CLOSE_WIFI_ADB);}
    public void setAutoCloseWifiAdbEnabled(C ctx,boolean enabled){activationPrefs(ctx).set(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_CLOSE_WIFI_ADB,enabled);}
    public boolean isAutoRootEnabled(C ctx){return activationPrefs(ctx).enabled(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_ROOT);}
    public void setAutoRootEnabled(C ctx,boolean enabled){activationPrefs(ctx).set(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_ROOT,enabled);}
    public boolean isAutoShizukuEnabled(C ctx){return activationPrefs(ctx).enabled(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_SHIZUKU);}
    public void setAutoShizukuEnabled(C ctx,boolean enabled){activationPrefs(ctx).set(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_SHIZUKU,enabled);}

    public boolean hasSuBinaryHint(){return utility.hasSuBinaryHint();}

    public void rootBootstrapAsync(C ctx,boolean markAutoRoot,ProgressListener listener) {
        C app=platform.applicationContext(ctx);
        submit(Route.ROOT,listener,()->activationFlow(app).root(markAutoRoot,progress(listener)));
    }

    public void shizukuBootstrapAsync(C ctx,boolean markAutoShizuku,ProgressListener listener) {
        C app=platform.applicationContext(ctx);
        submit(Route.SHIZUKU,listener,()->activationFlow(app).shizuku(markAutoShizuku,progress(listener)));
    }

    public String buildDaemonBootstrapScript(String stagedJarPath) {
        return buildDaemonBootstrapScript(stagedJarPath, "");
    }

    public String buildDaemonBootstrapScript(String stagedJarPath,String expectedSha256){
        return utility.buildDaemonBootstrapScript(stagedJarPath,expectedSha256,platform.userId());
    }

    public void showPairingNotification(C ctx,String statusText){
        sPairNotifShowing=true;
        if((DISCOVERY==null||!DISCOVERY.started())&&ctx!=null)startDiscovery(platform.applicationContext(ctx),null);
        platform.show(ctx,statusText,getDiscoveryState());
    }
    public void cancelPairingNotification(C ctx){sPairNotifShowing=false;platform.cancel(ctx);}
    private void postStep(final ProgressListener l, final String msg) {
        ActivationRunService.Attempt attempt=ATTEMPT.get();
        if(l!=null)platform.post(()->{if(attempt==null||attempt.canNotify())l.onStep(msg);});
    }

    private void postResult(final ProgressListener l, final boolean ok, final String msg) {
        ActivationRunService.Attempt attempt=ATTEMPT.get();
        if(attempt!=null&&attempt.active())attempt.phase(ok?Phase.CONNECTED:Phase.FAILED);
        if(l!=null)platform.post(()->{if(attempt==null||attempt.canNotify())l.onResult(ok,msg);});
    }

    private int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Throwable t) { return def; }
    }
}
