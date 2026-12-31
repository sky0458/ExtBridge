package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.model.ActivationState.Phase;
import com.extbridge.helper.sky0458.repo.WirelessActivationRepository;
/** Actual legacy wireless pair/connect/fallback/verify flow; no Android framework or subprocess types. */
public final class WirelessActivationDomain {
    private final WirelessActivationRepository repo;
    private final LocalActivationDomain network;
    public WirelessActivationDomain(WirelessActivationRepository repo){this.repo=repo;network=new LocalActivationDomain(repo);}
    public void pair(
            String pairHost,
            int pairPort,
            String pairCode,
            String connectHost,
            int connectPort,
            ActivationProgress progress) {
        if (!repo.nativeAvailable()) {
            progress.result( false, "内置 ADB 模块 (libadb.so) 不可用");
            return;
        }
        String pHost = (pairHost == null || pairHost.trim().isEmpty()) ? network.localIpv4() : pairHost.trim();
        if (!network.allowed(pHost)) {
            progress.result( false, "安全拦截：配对主机必须是本机回环或本机局域网 IP");
            return;
        }
        String code = pairCode == null ? "" : pairCode.trim();
        if (pairPort <= 0 || pairPort > 65535 || code.isEmpty()) {
            progress.result( false, "请填写完整的配对端口和 6 位配对码");
            return;
        }

        try {
            progress.step( "正在启动内置 ADB 服务...");
            progress.requireActive();
            ActivationCommandResult startRes = repo.startAdbServer(10000);
            if (startRes.code != 0) {
                progress.result( false, "ADB 服务启动失败:\n" + startRes.output);
                return;
            }

            String pairTarget = pHost + ":" + pairPort;
            progress.phase(Phase.PAIRING);
            progress.step( "正在与 " + pairTarget + " 配对...");
            progress.requireActive();
            ActivationCommandResult pairRes = repo.pair(pairTarget,code);
            String pOut = pairRes.output == null ? "" : pairRes.output.trim();
            boolean pairOk = pairRes.code == 0 && !pOut.toLowerCase().contains("failed") && !pOut.toLowerCase().contains("error");
            if (!pairOk) {
                progress.result( false, "配对失败 (" + pairTarget + "):\n" + pOut.replace(code,"[已隐藏]")
                        + "\n提示：请确保没有关闭系统的「与设备配对」弹窗导致配对码刷新。");
                return;
            }

            progress.phase(Phase.AWAITING_CONNECT);
            progress.step( "配对成功！正在等待无线调试连接端口...");
            String cHost = (connectHost != null && !connectHost.trim().isEmpty()) ? connectHost.trim() : pHost;
            int cPort = connectPort;
            if (cPort <= 0) {
                long deadline = repo.now() + 4500;
                while (repo.now() < deadline) {
                    DiscoveryEndpoints ds = repo.discovery();
                    if (ds.connectPort > 0) {
                        cPort = ds.connectPort;
                        if (!ds.connectHost.isEmpty()) cHost = ds.connectHost;
                        break;
                    }
                    try { repo.sleep(250); } catch (InterruptedException ignored) { break; }
                }
            }
            if (cPort <= 0) {
                progress.phase(Phase.PAIRED_WAITING_CONNECT);
                progress.result( true, "已成功完成设备配对！请关闭系统的配对弹窗，输入无线调试主界面显示的连接端口后点击「直接连接并启动」。");
                return;
            }
            connectCore(cHost,cPort,progress,false);
        } finally {
            repo.stopPrivateAdb();
        }
    }

    public void connect(
            String connectHost,
            int connectPort,
            ActivationProgress progress) {
        if (!repo.nativeAvailable()) {
            progress.result( false, "内置 ADB 模块 (libadb.so) 不可用");
            return;
        }
        if (connectPort <= 0 || connectPort > 65535) {
            progress.result( false, "请填写无线调试主页显示的端口号");
            return;
        }
        try {
            connectCore(connectHost,connectPort,progress,true);
        } finally {
            repo.stopPrivateAdb();
        }
    }

    private void connectCore(
            String connectHost,
            int connectPort,
            ActivationProgress progress,
            boolean needStartServer) {
        String host = (connectHost == null || connectHost.trim().isEmpty()) ? network.localIpv4() : connectHost.trim();
        if (!network.allowed(host)) {
            progress.result( false, "安全拦截：无线调试连接地址仅允许本机 IP");
            return;
        }
        String target = host + ":" + connectPort;

        progress.phase(Phase.STARTING);
        progress.step( "正在连接无线调试 " + target + "...");
        if (needStartServer) {
            progress.requireActive();
            ActivationCommandResult startRes = repo.startAdbServer(8000);
            if (startRes.code != 0) {
                progress.result( false, "ADB 服务启动失败:\n" + startRes.output);
                return;
            }
        }
        progress.requireActive();
        ActivationCommandResult connRes = repo.connect(target,12000);
        String cOut = connRes.output == null ? "" : connRes.output.trim();
        String cLow = cOut.toLowerCase();
        boolean connOk = (cLow.contains("connected to") || cLow.contains("already connected"))
                && !cLow.contains("failed") && !cLow.contains("cannot connect") && !cLow.contains("unable to connect");
        if (!connOk && !"127.0.0.1".equals(host)) {
            String fbTarget = "127.0.0.1:" + connectPort;
            progress.requireActive();
            ActivationCommandResult fbRes = repo.connect(fbTarget,10000);
            String fbOut = fbRes.output == null ? "" : fbRes.output.trim();
            String fbLow = fbOut.toLowerCase();
            boolean fbOk = (fbLow.contains("connected to") || fbLow.contains("already connected"))
                    && !fbLow.contains("failed") && !fbLow.contains("cannot connect") && !fbLow.contains("unable to connect");
            if (fbOk) {
                target = fbTarget;
                connOk = true;
            }
        }
        if (!connOk) {
            progress.result( false, "连接无线调试失败 (" + target + "):\n" + cOut
                    + "\n若为新设备，请先用「配对码」完成配对并确认连接端口已更新。");
            return;
        }

        progress.step( "已连接！正在释放 extbridge.jar 并授权启动守护进程...");
        String[] staged = repo.stageArtifact();
        String localStagePath = (staged != null) ? staged[0] : null;
        String expectedSha = (staged != null && staged[1] != null) ? staged[1] : repo.artifactSha();
        if(expectedSha==null||!expectedSha.matches("[0-9a-fA-F]{64}")){
            progress.result(false,"无法从 APK 验证内置 extbridge.jar SHA-256");
            return;
        }
        String remoteTmp = repo.newRemoteStagePath();
        boolean pushedOk = false;

        if (localStagePath != null) {
            if (repo.stageValid(localStagePath)) {
                // Tier 1: Direct `adb push` via SYNC protocol — completely bypasses `pm path`, `/data/app` SELinux,
                // Xiaomi Second Space / Split APKs, and Toybox `unzip` quirks!
                progress.requireActive();
                ActivationCommandResult pushRes = repo.pushArtifact(target,localStagePath,remoteTmp);
                if (pushRes.code == 0) {
                    pushedOk = true;
                } else {
                    // Tier 2: Raw stdin stream into `cat > remoteTmp`
                    progress.requireActive();
                    ActivationCommandResult pipeRes = repo.pipeArtifact(target,localStagePath,remoteTmp);
                    if (pipeRes.code == 0) {
                        pushedOk = true;
                    }
                }
            }
        }

        progress.requireActive();
        ActivationCommandResult shRes=repo.launchAdbDaemon(target,remoteTmp,pushedOk,expectedSha);
        if (shRes.code != 0 || shRes.output == null || !shRes.output.contains("LAUNCH_DONE")) {
            try { repo.discardAdbStage(target,remoteTmp); } catch (Throwable ignored) {}
            progress.result( false, "远程 Shell 启动失败:\n" + shRes.output);
            return;
        }

        progress.requireActive();
        if (repo.autoCloseWifiAdb()) {
            try { repo.closeWifiAdb(target); } catch (Throwable ignored) {}
        }

        verify(0,progress, "无线调试激活成功，ExtBridge 服务已就绪！");
    }

    public void verify(int diagSource, ActivationProgress progress, String successMsg) {
        progress.phase(Phase.VERIFYING);
        progress.step( "守护进程已拉起，正在验证 Binder 连接...");
        long deadline = repo.now() + 12000;
        while (repo.now() < deadline) {
            progress.requireActive();
            repo.requestBinder();
            if (repo.binderConnected()) {
                progress.phase(Phase.CONNECTED);
                repo.onConnected();
                progress.result( true, successMsg);
                return;
            }
            try { repo.sleep(250); } catch (InterruptedException ignored) { break; }
        }
        String tailDiag="";
        String diag=diagSource==1?repo.rootDiagnostic():diagSource==2?repo.shizukuDiagnostic():"";
        if(diag!=null&&!diag.trim().isEmpty())tailDiag="\n日志摘要:\n"+diag.trim();
        progress.result( false, "守护进程命令已下发，但暂未收到 Binder 握手，请稍等几秒或查看 /data/local/tmp/extbridge_sky0458.log" + tailDiag);
    }

}
