package com.extbridge.helper.sky0458.controller;
import android.content.Context;
import com.extbridge.helper.sky0458.service.ShizukuAccessService;
/** UI activation status and existing request entrypoints. */
public final class ShizukuBootstrap {
    private static ShizukuAccessService<Context> service;
    public static void install(ShizukuAccessService<Context> value){service=java.util.Objects.requireNonNull(value);}
    private ShizukuBootstrap(){}
    public interface PermissionResultCallback {void onPermissionResult(boolean granted);}
    public static void bindUiCallbacks(Runnable stateObserver,PermissionResultCallback callback){service.bindUiCallbacks(stateObserver,callback==null?null:callback::onPermissionResult);}
    public static void unbindUiCallbacks(){service.unbindUiCallbacks();}
    public static boolean isShizukuInstalled(Context ctx){return service.installed(ctx);}
    public static boolean isBinderAlive(){return service.binderAlive();}
    public static boolean isPreV11(){return service.preV11();}
    public static boolean isPermissionGranted(){return service.permissionGranted();}
    public static boolean isReadyAndGranted(){return service.readyAndGranted();}
    public static boolean shouldShowRationale(){return service.showRationale();}
    public static int getRemoteUid(){return service.remoteUid();}
    public static boolean requestPermissionIfPossible(){return service.requestPermissionIfPossible();}
    public static boolean openShizukuAppOrWebsite(Context ctx){return service.openAppOrWebsite(ctx);}
    public static String buildStateSummary(Context ctx) {
        if (isBinderAlive()) {
            if (isPreV11()) {
                return "当前 Shizuku 版本过低（低于 v11），请升级 Shizuku 后重试。";
            }
            int uid = getRemoteUid();
            String mode = (uid == 0) ? "Root / Sui 模式" : ("ADB Shell 模式 · uid=" + (uid > 0 ? uid : 2000));
            if (isPermissionGranted()) {
                return "Shizuku 服务运行中（" + mode + "）· 已授权，可免配对码一键激活";
            }
            if (shouldShowRationale()) {
                return "Shizuku 服务运行中（" + mode + "）· 曾在弹窗中设为不再询问，请打开 Shizuku 手动勾选 ExtBridge";
            }
            return "Shizuku 服务运行中（" + mode + "）· 点击下方按钮授权后自动激活";
        }
        if (isShizukuInstalled(ctx)) {
            return "已安装 Shizuku，但后台服务尚未启动。点击「打开 Shizuku」启动后再返回即可一键激活。";
        }
        return "未检测到 Shizuku / Sui 服务。若设备已常驻 Shizuku 可免输配对码秒级激活；未安装也可直接使用左侧「无线调试」。";
    }
}
