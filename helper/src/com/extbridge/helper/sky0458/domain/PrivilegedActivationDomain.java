package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.PrivilegedActivationRepository;
/** Old explicit root/Shizuku activation decisions, using isolated repo and no Android objects. */
public final class PrivilegedActivationDomain {
    private final PrivilegedActivationRepository repo;
    public PrivilegedActivationDomain(PrivilegedActivationRepository repo){this.repo=repo;}
    public boolean root(boolean markAutoRoot,ActivationProgress progress){
            progress.step( "正在请求 Root (su) 权限...");
            String[] staged = repo.stageArtifact();
            if (staged == null || staged[0] == null || staged[1] == null || !staged[1].matches("[0-9a-fA-F]{64}")) {
                progress.result( false, "无法从 APK 释放并校验 extbridge.jar");
                return false;
            }
            progress.requireActive();
            ActivationCommandResult res = repo.rootLaunch(staged[0],staged[1]);
            String out = res.output == null ? "" : res.output.trim();
            if (res.code != 0 || !out.contains("LAUNCH_DONE")) {
                String hint = out.contains("NO_ROOT")
                        ? "未获取到 Root 权限（请在 Magisk / KernelSU / APatch 弹窗中允许授权，或改用无线调试/ADB激活）。"
                        : ("Root 执行失败（设备可能未 Root 或未对 ExtBridge 授权 Root）：\n" + out);
                progress.result( false, hint);
                return false;
            }

            progress.requireActive();
            if (markAutoRoot) {
                repo.enableAutoRoot();
            }
            return true;
    }
    public boolean shizuku(boolean markAutoShizuku,ActivationProgress progress){
            if (!repo.shizukuAlive()) {
                progress.result( false, "未检测到运行中的 Shizuku 服务，请先启动 Shizuku（或使用内置无线调试激活）。");
                return false;
            }
            if (repo.shizukuPreV11()) {
                progress.result( false, "当前 Shizuku 版本过低（需 v11 及以上）。");
                return false;
            }
            if (!repo.shizukuGranted()) {
                progress.result( false, "尚未授予 ExtBridge 使用 Shizuku 的权限，请先点击授权按钮。");
                return false;
            }

            progress.step( "正在通过 Shizuku 释放 extbridge.jar 并拉起守护进程...");
            ArtifactBytes artifact=repo.readArtifactBytes();
            byte[] jarBytes=artifact==null?null:artifact.bytes();
            String expSha=artifact==null?"":artifact.sha256;
            if (jarBytes == null || jarBytes.length < 4096 || !expSha.matches("[0-9a-fA-F]{64}")) {
                progress.result( false, "无法读取 APK 内置 assets/extbridge.jar");
                return false;
            }

            String tmpJar=repo.newRemoteStagePath();
            progress.requireActive();
            ActivationCommandResult stageRes = repo.shizukuStage(tmpJar,jarBytes);
            boolean stdinStaged = (stageRes.code == 0 && stageRes.output.contains("STAGE_OK"));

            progress.requireActive();
            ActivationCommandResult res = repo.shizukuLaunch(tmpJar,expSha,stdinStaged);
            if (res.code != 0 || !res.output.contains("LAUNCH_DONE")) {
                repo.discardShizukuStage(tmpJar);
                progress.result( false, "Shizuku 启动守护进程失败:\n" + res.output);
                return false;
            }

            progress.requireActive();
            if (markAutoShizuku) {
                repo.enableAutoShizuku();
            }
            return true;
    }
}
