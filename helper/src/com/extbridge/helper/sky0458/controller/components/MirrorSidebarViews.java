package com.extbridge.helper.sky0458.controller.components;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.service.LocalAudioService;
import com.extbridge.helper.sky0458.service.PomodoroService;
import java.util.*;
import java.util.concurrent.ExecutorService;
/** Real mirror sidebar card/view controller. Owns view refs, widget rendering, local timer scheduling and presentation updates. */
public final class MirrorSidebarViews{
    public interface Host{
        boolean destroyed();
        Handler handler();
        ExecutorService bg();
        DisplayUiText.MirrorTheme theme();
        LegacyStatusRecord status();
        LegacySystemRecord sys();
        LegacyTelemetryRecord telemetry();
        LocalMetricsSnapshot metrics();
        int battPct();
        boolean battCharging();
        LocalAudioService audio();
        MirrorWidgetHostOwner widgets();
        String memo();
        int widgetRatio(int slot);
        String packageLabel(String pkg);
        void cacheSys(LegacySystemRecord sys);
        void poll();
        void setMirrorMode(int mode);
        void setMirrorSideMode(int mode);
        void toggleInput();
        LegacySystemRecord toggleDimAndRead();
    }
    private final Host host;
    public MirrorSidebarViews(Host host){this.host=host;}
    private final PomodoroService pomodoro=new PomodoroService();
    private final Runnable mPomoTickTask=new Runnable(){
        @Override public void run(){
            if(host.destroyed()||!pomodoro.running()||host.handler()==null)return;
            if(mMirPomoTime!=null)refreshMirrorSideViews(host.status());
            if(pomodoro.running()&&!host.destroyed())host.handler().postDelayed(this,1000L);
        }
    };
    public void stopTimer(){if(host.handler()!=null)host.handler().removeCallbacks(mPomoTickTask);}
    private static int dp(Context ctx,float value){return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,value,ctx.getResources().getDisplayMetrics()));}
    private MiniIconView mMirAudioIcon;
    private TextView mMirAudioRoute;
    private TextView mMirAudioSub;
    private MiniBatteryView mMirBattIcon;
    private TextView mMirBattMain;
    private TextView mMirBattSub;
    private MiniIconView mMirBtIcon;
    private TextView mMirBtMain;
    private TextView mMirBtSub;
    private TextView mMirCalBody;
    private TextView mMirDimBtn;
    private TextView mMirDimMain;
    private FrameLayout mMirLeftWidgetBox;
    private TextView mMirMediaBadge;
    private TextView mMirMediaSub;
    private TextView mMirMediaTitle;
    private TextView mMirMemoBody;
    private TextView mMirNetMain;
    private TextView mMirNetSub;
    private TextView mMirPerfMain;
    private ProgressBar mMirPerfProg;
    private TextView mMirPerfSub;
    private TextView mMirPomoTime;
    private TextView mMirPomoToggleBtn;
    private TextView mMirQuickDimBtn;
    private FrameLayout mMirRightWidgetBox;
    private TextView mMirStorageMain;
    private ProgressBar mMirStorageProg;
    private TextView mMirStorageSub;
    private ProgressBar mMirVolProg;
    private MiniIconView mMirWifiIcon;
    private TextView mMirWifiMain;
    private TextView mMirWifiSub;
    private LinearLayout makeMirrorCard(Context ctx, boolean compact) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(host.theme().cardBgColor);
        bg.setCornerRadius(dp(ctx, compact ? 11 : 14));
        bg.setStroke(1, host.theme().cardStrokeColor);
        card.setBackground(bg);
        int ph = dp(ctx, compact ? 9 : 13);
        int pv = dp(ctx, compact ? 8 : 11);
        card.setPadding(ph, pv, ph, pv);
        return card;
    }

    private TextView makeMirPillBtn(Context ctx, String text, int bgColor, int fgColor, boolean compact) {
        TextView btn = new TextView(ctx);
        btn.setText(text);
        btn.setTextColor(fgColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, compact ? 11.5f : 12.5f);
        btn.getPaint().setFakeBoldText(true);
        btn.setGravity(Gravity.CENTER);
        btn.setSingleLine(true);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(ctx, 8));
        bg.setStroke(1, host.theme().cardStrokeColor);
        btn.setBackground(bg);
        btn.setPadding(dp(ctx, compact ? 7 : 10), dp(ctx, compact ? 4 : 6), dp(ctx, compact ? 7 : 10), dp(ctx, compact ? 4 : 6));
        return btn;
    }

    private void setMirPillBg(TextView btn, int bgColor) {
        if (btn == null) return;
        android.graphics.drawable.Drawable d = btn.getBackground();
        if (d instanceof GradientDrawable) {
            ((GradientDrawable) d).setColor(bgColor);
        }
    }

    private TextView makeMirLabel(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        if (bold) tv.getPaint().setFakeBoldText(true);
        return tv;
    }

    private LinearLayout buildMirPresetCard(Context ctx, String key, boolean compact) {
        if ("battery".equals(key)) return buildMirBattCard(ctx, compact);
        if ("wifi".equals(key)) return buildMirWifiCard(ctx, compact);
        if ("bt".equals(key)) return buildMirBtCard(ctx, compact);
        if ("audio".equals(key)) return buildMirAudioCard(ctx, compact);
        if ("media".equals(key)) return buildMirMediaCard(ctx, compact);
        if ("calendar".equals(key)) return buildMirCalCard(ctx, compact);
        if ("perf".equals(key)) return buildMirPerfCard(ctx, compact);
        if ("netspeed".equals(key)) return buildMirNetCard(ctx, compact);
        if ("storage".equals(key)) return buildMirStorageCard(ctx, compact);
        if ("pomodoro".equals(key)) return buildMirPomodoroCard(ctx, compact);
        if ("memo".equals(key)) return buildMirMemoCard(ctx, compact);
        if ("quickctrl".equals(key)) return buildMirQuickCtrlCard(ctx, compact);
        if ("screendim".equals(key)) return buildMirScreenDimCard(ctx, compact);
        return buildMirClockCard(ctx, compact);
    }

    private LinearLayout buildMirClockCard(Context ctx, boolean compact) {
        LinearLayout clockCard = makeMirrorCard(ctx, compact);
        TextClock clk = new TextClock(ctx);
        clk.setFormat24Hour("HH:mm");
        clk.setFormat12Hour("HH:mm");
        clk.setTextColor(host.theme().titleColor);
        clk.setTextSize(TypedValue.COMPLEX_UNIT_SP, compact ? 30f : 36f);
        clk.getPaint().setFakeBoldText(true);
        clk.setGravity(compact ? Gravity.CENTER : Gravity.LEFT);
        clockCard.addView(clk, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextClock dateClk = new TextClock(ctx);
        dateClk.setFormat24Hour("M/d EEEE");
        dateClk.setFormat12Hour("M/d EEEE");
        dateClk.setTextColor(host.theme().subColor);
        dateClk.setTextSize(TypedValue.COMPLEX_UNIT_SP, compact ? 12.5f : 14.5f);
        dateClk.setGravity(compact ? Gravity.CENTER : Gravity.LEFT);
        clockCard.addView(dateClk, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return clockCard;
    }

    private LinearLayout buildMirBattCard(Context ctx, boolean compact) {
        LinearLayout battCard = makeMirrorCard(ctx, compact);
        LinearLayout battRow = new LinearLayout(ctx);
        battRow.setOrientation(LinearLayout.HORIZONTAL);
        battRow.setGravity(Gravity.CENTER_VERTICAL);
        mMirBattIcon = new MiniBatteryView(ctx);
        battRow.addView(mMirBattIcon, new LinearLayout.LayoutParams(dp(ctx, compact ? 24 : 28), dp(ctx, compact ? 14 : 16)));
        mMirBattMain = makeMirLabel(ctx, "100%", compact ? 15.5f : 17.5f, host.theme().lightMode ? 0xFF16A34A : 0xFF4ADE80, true);
        LinearLayout.LayoutParams bmLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bmLp.leftMargin = dp(ctx, 7);
        battRow.addView(mMirBattMain, bmLp);
        battCard.addView(battRow);

        mMirBattSub = makeMirLabel(ctx, "电池状态读取中", compact ? 11.5f : 13f, host.theme().subColor, false);
        mMirBattSub.setMaxLines(2);
        mMirBattSub.setPadding(0, dp(ctx, 3), 0, 0);
        battCard.addView(mMirBattSub);
        return battCard;
    }

    private LinearLayout buildMirWifiCard(Context ctx, boolean compact) {
        LinearLayout wifiCard = makeMirrorCard(ctx, compact);
        LinearLayout wifiRow = new LinearLayout(ctx);
        wifiRow.setOrientation(LinearLayout.HORIZONTAL);
        wifiRow.setGravity(Gravity.CENTER_VERTICAL);
        mMirWifiIcon = new MiniIconView(ctx, 1, host.theme().accentColor);
        wifiRow.addView(mMirWifiIcon, new LinearLayout.LayoutParams(dp(ctx, compact ? 18 : 20), dp(ctx, compact ? 18 : 20)));
        mMirWifiMain = makeMirLabel(ctx, "Wi-Fi", compact ? 14f : 15.5f, host.theme().titleColor, true);
        mMirWifiMain.setSingleLine(true);
        mMirWifiMain.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams wmLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        wmLp.leftMargin = dp(ctx, 7);
        wifiRow.addView(mMirWifiMain, wmLp);
        wifiCard.addView(wifiRow);

        mMirWifiSub = makeMirLabel(ctx, "检测中", compact ? 11.5f : 13f, host.theme().subColor, false);
        mMirWifiSub.setMaxLines(2);
        mMirWifiSub.setEllipsize(TextUtils.TruncateAt.END);
        mMirWifiSub.setPadding(0, dp(ctx, 3), 0, 0);
        wifiCard.addView(mMirWifiSub);
        return wifiCard;
    }

    private LinearLayout buildMirBtCard(Context ctx, boolean compact) {
        LinearLayout btCard = makeMirrorCard(ctx, compact);
        LinearLayout btRow = new LinearLayout(ctx);
        btRow.setOrientation(LinearLayout.HORIZONTAL);
        btRow.setGravity(Gravity.CENTER_VERTICAL);
        mMirBtIcon = new MiniIconView(ctx, 2, host.theme().lightMode ? 0xFF4F46E5 : 0xFF818CF8);
        btRow.addView(mMirBtIcon, new LinearLayout.LayoutParams(dp(ctx, compact ? 18 : 20), dp(ctx, compact ? 18 : 20)));
        mMirBtMain = makeMirLabel(ctx, "蓝牙", compact ? 14f : 15.5f, host.theme().titleColor, true);
        mMirBtMain.setSingleLine(true);
        mMirBtMain.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams btmLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btmLp.leftMargin = dp(ctx, 7);
        btRow.addView(mMirBtMain, btmLp);
        btCard.addView(btRow);

        mMirBtSub = makeMirLabel(ctx, "无已连设备", compact ? 11.5f : 13f, host.theme().subColor, false);
        mMirBtSub.setMaxLines(2);
        mMirBtSub.setEllipsize(TextUtils.TruncateAt.END);
        mMirBtSub.setPadding(0, dp(ctx, 3), 0, 0);
        btCard.addView(mMirBtSub);
        return btCard;
    }

    private LinearLayout buildMirAudioCard(Context ctx, boolean compact) {
        LinearLayout audCard = makeMirrorCard(ctx, compact);
        LinearLayout audRow = new LinearLayout(ctx);
        audRow.setOrientation(LinearLayout.HORIZONTAL);
        audRow.setGravity(Gravity.CENTER_VERTICAL);
        mMirAudioIcon = new MiniIconView(ctx, MiniIconView.KIND_VOLUME, host.theme().accentColor);
        audRow.addView(mMirAudioIcon, new LinearLayout.LayoutParams(dp(ctx, compact ? 18 : 20), dp(ctx, compact ? 18 : 20)));
        mMirAudioRoute = makeMirLabel(ctx, "音频通道", compact ? 13.5f : 15f, host.theme().titleColor, true);
        mMirAudioRoute.setMaxLines(2);
        mMirAudioRoute.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams arLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        arLp.leftMargin = dp(ctx, 7);
        audRow.addView(mMirAudioRoute, arLp);
        audCard.addView(audRow);

        mMirAudioSub = makeMirLabel(ctx, "媒体音量", compact ? 11.5f : 12.5f, host.theme().subColor, false);
        mMirAudioSub.setPadding(0, dp(ctx, 4), 0, dp(ctx, 4));
        audCard.addView(mMirAudioSub);

        mMirVolProg = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        mMirVolProg.setMax(100);
        mMirVolProg.setProgress(50);
        try {
            mMirVolProg.getProgressDrawable().setColorFilter(host.theme().accentColor, PorterDuff.Mode.SRC_IN);
        } catch (Throwable ignored) {}
        audCard.addView(mMirVolProg, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 6)));

        LinearLayout ctrlRow = new LinearLayout(ctx);
        ctrlRow.setOrientation(LinearLayout.HORIZONTAL);
        ctrlRow.setPadding(0, dp(ctx, 6), 0, 0);
        TextView btnVolDown = makeMirPillBtn(ctx, "音量 -", host.theme().pillBgColor, host.theme().titleColor, compact);
        btnVolDown.setOnClickListener(v -> adjustMirVolume(AudioManager.ADJUST_LOWER));
        TextView btnMute = makeMirPillBtn(ctx, "静音", host.theme().pillBgColor, host.theme().titleColor, compact);
        btnMute.setOnClickListener(v -> adjustMirVolume(AudioManager.ADJUST_TOGGLE_MUTE));
        TextView btnVolUp = makeMirPillBtn(ctx, "音量 +", host.theme().pillBgColor, host.theme().titleColor, compact);
        btnVolUp.setOnClickListener(v -> adjustMirVolume(AudioManager.ADJUST_RAISE));
        LinearLayout.LayoutParams bLp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        bLp1.rightMargin = dp(ctx, 4);
        LinearLayout.LayoutParams bLp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        bLp2.rightMargin = dp(ctx, 4);
        ctrlRow.addView(btnVolDown, bLp1);
        ctrlRow.addView(btnMute, bLp2);
        ctrlRow.addView(btnVolUp, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        audCard.addView(ctrlRow);
        return audCard;
    }

    private void adjustMirVolume(int dir) {
        try {
            if (host.audio()!=null&&host.audio().available()) {
                host.audio().adjust(dir);
                refreshMirrorSideViews(host.status());
            }
        } catch (Throwable ignored) {}
    }

    private LinearLayout buildMirMediaCard(Context ctx, boolean compact) {
        LinearLayout mediaCard = makeMirrorCard(ctx, compact);
        mMirMediaBadge = makeMirLabel(ctx, "媒体播放", compact ? 12f : 13.5f,
                host.theme().lightMode ? 0xFF7C3AED : 0xFFA78BFA, true);
        HyperUi.setStartIcon(mMirMediaBadge, HyperUi.ICON_MEDIA,
                host.theme().lightMode ? 0xFF7C3AED : 0xFFA78BFA, 13f, 5f);
        mediaCard.addView(mMirMediaBadge);

        mMirMediaTitle = makeMirLabel(ctx, "当前暂无播放媒体", compact ? 13.5f : 15f, host.theme().titleColor, true);
        mMirMediaTitle.setMaxLines(2);
        mMirMediaTitle.setEllipsize(TextUtils.TruncateAt.END);
        mMirMediaTitle.setPadding(0, dp(ctx, 3), 0, 0);
        mediaCard.addView(mMirMediaTitle);

        mMirMediaSub = makeMirLabel(ctx, "", compact ? 11.5f : 12.5f, host.theme().subColor, false);
        mMirMediaSub.setMaxLines(2);
        mMirMediaSub.setEllipsize(TextUtils.TruncateAt.END);
        mMirMediaSub.setPadding(0, dp(ctx, 2), 0, 0);
        mediaCard.addView(mMirMediaSub);

        LinearLayout mediaBtns = new LinearLayout(ctx);
        mediaBtns.setOrientation(LinearLayout.HORIZONTAL);
        mediaBtns.setPadding(0, dp(ctx, 6), 0, 0);
        TextView btnPrev = makeMirPillBtn(ctx, "上一曲", host.theme().pillBgColor, host.theme().titleColor, compact);
        btnPrev.setOnClickListener(v -> sendMirMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        TextView btnPlay = makeMirPillBtn(ctx, "播放/暂停", HyperUi.HYPER_BLUE, 0xFFF8FAFC, compact);
        btnPlay.setOnClickListener(v -> sendMirMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        TextView btnNext = makeMirPillBtn(ctx, "下一曲", host.theme().pillBgColor, host.theme().titleColor, compact);
        btnNext.setOnClickListener(v -> sendMirMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT));
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        p1.rightMargin = dp(ctx, 4);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.25f);
        p2.rightMargin = dp(ctx, 4);
        mediaBtns.addView(btnPrev, p1);
        mediaBtns.addView(btnPlay, p2);
        mediaBtns.addView(btnNext, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        mediaCard.addView(mediaBtns);
        return mediaCard;
    }

    private void sendMirMediaKey(int keyCode) {
        try {
            if (host.audio()!=null&&host.audio().available()) {
                host.audio().mediaKey(keyCode);
                if (host.handler() != null) host.handler().postDelayed(host::poll, 350);
            }
        } catch (Throwable ignored) {}
    }

    private LinearLayout buildMirCalCard(Context ctx, boolean compact) {
        LinearLayout calCard = makeMirrorCard(ctx, compact);
        int calCol = host.theme().lightMode ? 0xFF059669 : 0xFF34D399;
        TextView calHdr = makeMirLabel(ctx, "日程日历", compact ? 12.5f : 14f, calCol, true);
        HyperUi.setStartIcon(calHdr, HyperUi.ICON_CALENDAR, calCol, 13f, 5f);
        calCard.addView(calHdr);
        mMirCalBody = makeMirLabel(ctx, "近两日暂无日程", compact ? 12f : 13f, host.theme().subColor, false);
        mMirCalBody.setMaxLines(compact ? 3 : 4);
        mMirCalBody.setEllipsize(TextUtils.TruncateAt.END);
        mMirCalBody.setPadding(0, dp(ctx, 3), 0, 0);
        calCard.addView(mMirCalBody);
        return calCard;
    }

    private LinearLayout buildMirPerfCard(Context ctx, boolean compact) {
        LinearLayout card = makeMirrorCard(ctx, compact);
        TextView hdr = makeMirLabel(ctx, "内存与系统负载", compact ? 12f : 13.5f, host.theme().accentColor, true);
        HyperUi.setStartIcon(hdr, HyperUi.ICON_CPU, host.theme().accentColor, 13f, 5f);
        card.addView(hdr);
        mMirPerfMain = makeMirLabel(ctx, "RAM 检测中…", compact ? 14f : 15.5f, host.theme().titleColor, true);
        mMirPerfMain.setPadding(0, dp(ctx, 3), 0, 0);
        card.addView(mMirPerfMain);
        mMirPerfSub = makeMirLabel(ctx, "CPU 核心状态", compact ? 11.5f : 12.5f, host.theme().subColor, false);
        mMirPerfSub.setPadding(0, dp(ctx, 2), 0, dp(ctx, 4));
        card.addView(mMirPerfSub);
        mMirPerfProg = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        mMirPerfProg.setMax(100);
        mMirPerfProg.setProgress(50);
        try { mMirPerfProg.getProgressDrawable().setColorFilter(host.theme().lightMode ? 0xFF16A34A : 0xFF22C55E, PorterDuff.Mode.SRC_IN); } catch (Throwable ignored) {}
        card.addView(mMirPerfProg, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 6)));
        return card;
    }

    private LinearLayout buildMirNetCard(Context ctx, boolean compact) {
        LinearLayout card = makeMirrorCard(ctx, compact);
        TextView hdr = makeMirLabel(ctx, "实时网速监控", compact ? 12f : 13.5f, host.theme().accentColor, true);
        HyperUi.setStartIcon(hdr, HyperUi.ICON_NET, host.theme().accentColor, 13f, 5f);
        card.addView(hdr);
        mMirNetMain = makeMirLabel(ctx, "↓ 0 KB/s · ↑ 0 KB/s", compact ? 13.5f : 15f, host.theme().titleColor, true);
        mMirNetMain.setPadding(0, dp(ctx, 3), 0, 0);
        card.addView(mMirNetMain);
        mMirNetSub = makeMirLabel(ctx, "实时流量统计中", compact ? 11.5f : 12.5f, host.theme().subColor, false);
        mMirNetSub.setPadding(0, dp(ctx, 2), 0, 0);
        card.addView(mMirNetSub);
        return card;
    }

    private LinearLayout buildMirStorageCard(Context ctx, boolean compact) {
        LinearLayout card = makeMirrorCard(ctx, compact);
        int stCol = host.theme().lightMode ? 0xFFD97706 : 0xFFFBBF24;
        TextView hdr = makeMirLabel(ctx, "存储与屏幕亮度", compact ? 12f : 13.5f, stCol, true);
        HyperUi.setStartIcon(hdr, HyperUi.ICON_STORAGE, stCol, 13f, 5f);
        card.addView(hdr);
        mMirStorageMain = makeMirLabel(ctx, "存储计算中…", compact ? 14f : 15.5f, host.theme().titleColor, true);
        mMirStorageMain.setPadding(0, dp(ctx, 3), 0, 0);
        card.addView(mMirStorageMain);
        mMirStorageSub = makeMirLabel(ctx, "亮度读取中", compact ? 11.5f : 12.5f, host.theme().subColor, false);
        mMirStorageSub.setPadding(0, dp(ctx, 2), 0, dp(ctx, 4));
        card.addView(mMirStorageSub);
        mMirStorageProg = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        mMirStorageProg.setMax(100);
        mMirStorageProg.setProgress(40);
        try { mMirStorageProg.getProgressDrawable().setColorFilter(stCol, PorterDuff.Mode.SRC_IN); } catch (Throwable ignored) {}
        card.addView(mMirStorageProg, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 6)));
        return card;
    }

    private LinearLayout buildMirPomodoroCard(Context ctx, boolean compact) {
        LinearLayout card = makeMirrorCard(ctx, compact);
        int pmCol = host.theme().lightMode ? 0xFFDB2777 : 0xFFF472B6;
        TextView hdr = makeMirLabel(ctx, "专注番茄钟", compact ? 12f : 13.5f, pmCol, true);
        HyperUi.setStartIcon(hdr, HyperUi.ICON_TIMER, pmCol, 13f, 5f);
        card.addView(hdr);
        mMirPomoTime = makeMirLabel(ctx, formatCountdown(pomodoro.remain()), compact ? 24f : 28f, host.theme().titleColor, true);
        mMirPomoTime.setPadding(0, dp(ctx, 2), 0, dp(ctx, 4));
        card.addView(mMirPomoTime);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        mMirPomoToggleBtn = makeMirPillBtn(ctx, pomodoro.running() ? "暂停" : "开始专注", HyperUi.HYPER_BLUE, Color.WHITE, compact);
        mMirPomoToggleBtn.setOnClickListener(v -> {
            pomodoro.toggle(SystemClock.elapsedRealtime());
            if (host.handler() != null) {
                host.handler().removeCallbacks(mPomoTickTask);
                if (pomodoro.running()) host.handler().postDelayed(mPomoTickTask, 1000L);
            }
            refreshMirrorSideViews(host.status());
        });
        TextView btnReset = makeMirPillBtn(ctx, "重置 25m", host.theme().pillBgColor, host.theme().titleColor, compact);
        btnReset.setOnClickListener(v -> {
            pomodoro.reset(SystemClock.elapsedRealtime());
            if (host.handler() != null) host.handler().removeCallbacks(mPomoTickTask);
            refreshMirrorSideViews(host.status());
        });
        if (pomodoro.running() && host.handler() != null) {
            host.handler().removeCallbacks(mPomoTickTask);
            host.handler().postDelayed(mPomoTickTask, 1000L);
        }
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f);
        lp1.rightMargin = dp(ctx, 5);
        row.addView(mMirPomoToggleBtn, lp1);
        row.addView(btnReset, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row);
        return card;
    }

    private LinearLayout buildMirMemoCard(Context ctx, boolean compact) {
        LinearLayout card = makeMirrorCard(ctx, compact);
        int mmCol = host.theme().lightMode ? 0xFF0D9488 : 0xFF2DD4BF;
        TextView hdr = makeMirLabel(ctx, "快捷桌面便签", compact ? 12f : 13.5f, mmCol, true);
        HyperUi.setStartIcon(hdr, HyperUi.ICON_MEMO, mmCol, 13f, 5f);
        card.addView(hdr);
        mMirMemoBody = makeMirLabel(ctx, host.memo(), compact ? 12f : 13f, host.theme().subColor, false);
        mMirMemoBody.setMaxLines(4);
        mMirMemoBody.setEllipsize(TextUtils.TruncateAt.END);
        mMirMemoBody.setPadding(0, dp(ctx, 4), 0, 0);
        card.addView(mMirMemoBody);
        return card;
    }

    private void toggleMirrorMainScreenDim() {
        host.bg().execute(() -> {
            LegacySystemRecord sys = host.toggleDimAndRead();
            if (host.handler() != null) host.handler().post(() -> {
                if (sys != null && sys.valid) host.cacheSys(sys);
                refreshMirrorSideViews(host.status());
                host.poll();
            });
        });
    }

    private LinearLayout buildMirScreenDimCard(Context ctx, boolean compact) {
        LinearLayout card = makeMirrorCard(ctx, compact);
        boolean dimmed = host.sys().valid && host.sys().screenDimmed;
        int dmCol = host.theme().lightMode ? 0xFFB45309 : 0xFFFBBF24;
        TextView hdr = makeMirLabel(ctx, "主屏最低亮度", compact ? 12f : 13.5f, dmCol, true);
        HyperUi.setStartIcon(hdr, HyperUi.ICON_MOON, dmCol, 13f, 5f);
        card.addView(hdr);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(ctx, 4), 0, 0);

        mMirDimMain = makeMirLabel(ctx,
                dimmed ? "主屏状态：最低亮度" : "主屏状态：正常亮度",
                compact ? 11.5f : 12.5f,
                dimmed ? 0xFFFDE047 : host.theme().subColor, false);
        row.addView(mMirDimMain, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        mMirDimBtn = makeMirPillBtn(ctx, dimmed ? "恢复亮度" : "最低亮度",
                dimmed ? HyperUi.HYPER_BLUE : 0xFF334155, Color.WHITE, compact);
        mMirDimBtn.setOnClickListener(v -> toggleMirrorMainScreenDim());
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp.leftMargin = dp(ctx, 6);
        row.addView(mMirDimBtn, bLp);

        card.addView(row);
        return card;
    }

    private LinearLayout buildMirQuickCtrlCard(Context ctx, boolean compact) {
        LinearLayout card = makeMirrorCard(ctx, compact);
        TextView hdr = makeMirLabel(ctx, "镜像快捷控制", compact ? 12f : 13.5f, host.theme().accentColor, true);
        HyperUi.setStartIcon(hdr, HyperUi.ICON_SLIDERS, host.theme().accentColor, 13f, 5f);
        card.addView(hdr);
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(ctx, 6), 0, 0);
        TextView bDex = makeMirPillBtn(ctx, "回 DeX", HyperUi.HYPER_BLUE, Color.WHITE, compact);
        bDex.setOnClickListener(v -> host.bg().execute(() -> {
            host.setMirrorMode(0);
            if (host.handler() != null) host.handler().post(host::poll);
        }));
        TextView bAlign = makeMirPillBtn(ctx, "换边", host.theme().accentBtnColor, Color.WHITE, compact);
        bAlign.setOnClickListener(v -> host.bg().execute(() -> {
            host.setMirrorSideMode(-1);
            if (host.handler() != null) host.handler().post(host::poll);
        }));
        TextView bInp = makeMirPillBtn(ctx, "切键鼠", 0xFF0F766E, Color.WHITE, compact);
        bInp.setOnClickListener(v -> host.bg().execute(() -> {
            host.toggleInput();
            if (host.handler() != null) host.handler().post(host::poll);
        }));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = dp(ctx, 4);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp2.rightMargin = dp(ctx, 4);
        row.addView(bDex, lp1);
        row.addView(bAlign, lp2);
        row.addView(bInp, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row);

        boolean dimmed = host.sys().valid && host.sys().screenDimmed;
        mMirQuickDimBtn = makeMirPillBtn(ctx,
                dimmed ? "主屏已最低亮度 · 点此恢复" : "主屏最低亮度（省电防刺眼）",
                dimmed ? HyperUi.HYPER_BLUE : 0xFF334155, Color.WHITE, compact);
        mMirQuickDimBtn.setOnClickListener(v -> toggleMirrorMainScreenDim());
        LinearLayout.LayoutParams dimLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dimLp.topMargin = dp(ctx, 5);
        card.addView(mMirQuickDimBtn, dimLp);
        return card;
    }

    private LinearLayout.LayoutParams mirCardLp(Context ctx, int bottomMarginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, bottomMarginDp);
        return lp;
    }

    private void addPresetCardsGrid(Context ctx, LinearLayout container, List<String> keys, int cols, boolean compact, int gapDp) {
        if (keys == null || keys.isEmpty()) return;
        if (cols <= 1) {
            for (int i = 0; i < keys.size(); i++) {
                boolean last = (i == keys.size() - 1);
                container.addView(buildMirPresetCard(ctx, keys.get(i), compact), mirCardLp(ctx, last ? 0 : gapDp));
            }
            return;
        }
        int i = 0;
        while (i < keys.size()) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setMeasureWithLargestChildEnabled(true);
            int remaining = keys.size() - i;
            if (remaining >= 2) {
                LinearLayout.LayoutParams c1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                c1.rightMargin = dp(ctx, gapDp);
                row.addView(buildMirPresetCard(ctx, keys.get(i), compact), c1);
                row.addView(buildMirPresetCard(ctx, keys.get(i + 1), compact),
                        new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
                i += 2;
            } else {
                row.addView(buildMirPresetCard(ctx, keys.get(i), compact),
                        new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                i += 1;
            }
            container.addView(row, mirCardLp(ctx, i >= keys.size() ? 0 : gapDp));
        }
    }

    public LinearLayout buildMirrorUnifiedSidebar(
            Context ctx, int wingW, int wingH, int leftWidgetId, int rightWidgetId, List<String> presets) {
        LinearLayout outer = new LinearLayout(ctx);
        outer.setBackgroundColor(0xFF000000 | host.theme().bgColor);
        outer.setClipChildren(true);
        outer.setClipToPadding(true);
        float density = Math.max(0.5f, ctx.getResources().getDisplayMetrics().density);
        float dpW = wingW / density;
        float dpH = wingH / density;
        boolean wideBanner = dpW > dpH * 1.35f && dpH < 560f;
        boolean wideBoard = dpW >= 460f;
        boolean hasAnyWidget = (leftWidgetId > 0 || rightWidgetId > 0);

        if (wideBanner) {
            outer.setOrientation(LinearLayout.HORIZONTAL);
            int pad = dp(ctx, 10);
            outer.setPadding(pad, pad, pad, pad);

            ScrollView sv = new ScrollView(ctx);
            sv.setVerticalScrollBarEnabled(false);
            LinearLayout cardsBox = new LinearLayout(ctx);
            cardsBox.setOrientation(LinearLayout.VERTICAL);
            addPresetCardsGrid(ctx, cardsBox, presets, dpW >= 680f ? 2 : 1, true, 7);
            sv.addView(cardsBox);
            float cardsWFrac = hasAnyWidget ? 0.52f : 0.76f;
            float widgetsWFrac = 1.0f - cardsWFrac;
            LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, cardsWFrac);
            svLp.rightMargin = dp(ctx, 10);
            outer.addView(sv, svLp);

            LinearLayout widgetRow = new LinearLayout(ctx);
            widgetRow.setOrientation(LinearLayout.HORIZONTAL);
            outer.addView(widgetRow, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, widgetsWFrac));
            int both = (leftWidgetId > 0 && rightWidgetId > 0) ? 2 : 1;
            int widgetGap = both == 2 ? dp(ctx, 8) : 0;
            int availW = Math.round(((wingW - pad * 2 - dp(ctx, 10)) * widgetsWFrac - widgetGap) / (float) both);
            int availH = Math.max(dp(ctx, 80), wingH - pad * 2);
            appendUnifiedWidgetSlotsHorizontal(ctx, widgetRow, leftWidgetId, rightWidgetId, availW, availH, 8);
        } else if (wideBoard) {
            outer.setOrientation(LinearLayout.HORIZONTAL);
            int pad = dp(ctx, 14);
            outer.setPadding(pad, pad, pad, pad);

            ScrollView sv = new ScrollView(ctx);
            sv.setVerticalScrollBarEnabled(false);
            LinearLayout infoCol = new LinearLayout(ctx);
            infoCol.setOrientation(LinearLayout.VERTICAL);
            addPresetCardsGrid(ctx, infoCol, presets, dpW >= 780f ? 2 : 1, false, 9);
            sv.addView(infoCol);
            float infoFrac = hasAnyWidget ? 0.47f : 0.76f;
            float widgetFrac = 1.0f - infoFrac;
            LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, infoFrac);
            infoLp.rightMargin = dp(ctx, 12);
            outer.addView(sv, infoLp);

            LinearLayout widgetCol = new LinearLayout(ctx);
            widgetCol.setOrientation(LinearLayout.VERTICAL);
            outer.addView(widgetCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, widgetFrac));

            int colAvailPx = Math.round((wingW - pad * 2 - dp(ctx, 12)) * widgetFrac);
            int colAvailH = Math.max(dp(ctx, 120), wingH - pad * 2);
            appendUnifiedWidgetSlots(ctx, widgetCol, leftWidgetId, rightWidgetId, colAvailPx, colAvailH, false, 10);
        } else {
            outer.setOrientation(LinearLayout.VERTICAL);
            int padH = dp(ctx, dpW < 180f ? 6 : 8);
            int padV = dp(ctx, 10);
            outer.setPadding(padH, padV, padH, padV);

            boolean compactCards = dpW < 290f;
            int gap = dpW < 220f ? 6 : 7;
            int innerW = Math.max(dp(ctx, 60), wingW - padH * 2);
            int innerH = Math.max(dp(ctx, 120), wingH - padV * 2);

            LinearLayout cardsBlock = new LinearLayout(ctx);
            cardsBlock.setOrientation(LinearLayout.VERTICAL);
            addPresetCardsGrid(ctx, cardsBlock, presets, 1, compactCards, gap);
            cardsBlock.measure(
                    View.MeasureSpec.makeMeasureSpec(innerW, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(innerH, View.MeasureSpec.AT_MOST));
            int cardsMeasuredH = cardsBlock.getMeasuredHeight();
            int remainH = innerH - cardsMeasuredH - dp(ctx, 8);
            boolean needScroll = dpH < 660f
                    || (hasAnyWidget && remainH < dp(ctx, (leftWidgetId > 0 && rightWidgetId > 0) ? 260 : 170))
                    || (!hasAnyWidget && cardsMeasuredH > innerH);

            if (needScroll) {
                ScrollView sv = new ScrollView(ctx);
                sv.setVerticalScrollBarEnabled(false);
                sv.addView(cardsBlock);
                float cardsWeight = hasAnyWidget ? 0.52f : 1.0f;
                LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, cardsWeight);
                if (hasAnyWidget) svLp.bottomMargin = dp(ctx, 8);
                outer.addView(sv, svLp);

                if (hasAnyWidget) {
                    LinearLayout widgetHolder = new LinearLayout(ctx);
                    widgetHolder.setOrientation(LinearLayout.VERTICAL);
                    outer.addView(widgetHolder, new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.48f));
                    int wAvailH = Math.max(dp(ctx, 90), Math.round((innerH - dp(ctx, 8)) * 0.48f));
                    appendUnifiedWidgetSlots(ctx, widgetHolder, leftWidgetId, rightWidgetId, innerW, wAvailH, compactCards, 8);
                }
            } else {
                outer.addView(cardsBlock, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                View spacer = new View(ctx);
                outer.addView(spacer, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 8)));
                LinearLayout widgetHolder = new LinearLayout(ctx);
                widgetHolder.setOrientation(LinearLayout.VERTICAL);
                outer.addView(widgetHolder, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
                appendUnifiedWidgetSlots(ctx, widgetHolder, leftWidgetId, rightWidgetId, innerW, Math.max(dp(ctx, 90), remainH), compactCards, 8);
            }
        }
        return outer;
    }

    private void appendUnifiedWidgetSlots(
            Context ctx, LinearLayout container, int leftWidgetId, int rightWidgetId,
            int availWpx, int availHpx, boolean compact, int gapDp) {
        mMirLeftWidgetBox = null;
        mMirRightWidgetBox = null;
        boolean hasL = leftWidgetId > 0;
        boolean hasR = rightWidgetId > 0;
        int eachH = (hasL && hasR)
                ? Math.max(dp(ctx, 72), (availHpx - dp(ctx, gapDp)) / 2)
                : Math.max(dp(ctx, 72), availHpx);

        if (hasL || !hasR) {
            mMirLeftWidgetBox = new FrameLayout(ctx);
            LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
            if (hasR) lLp.bottomMargin = dp(ctx, gapDp);
            container.addView(mMirLeftWidgetBox, lLp);
            mountSidebarAppWidget(ctx, mMirLeftWidgetBox, leftWidgetId, 0, availWpx, eachH, compact);
        }
        if (hasR) {
            mMirRightWidgetBox = new FrameLayout(ctx);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
            container.addView(mMirRightWidgetBox, rLp);
            mountSidebarAppWidget(ctx, mMirRightWidgetBox, rightWidgetId, 1, availWpx, eachH, compact);
        }
    }

    private void appendUnifiedWidgetSlotsHorizontal(
            Context ctx, LinearLayout container, int leftWidgetId, int rightWidgetId,
            int availWpx, int availHpx, int gapDp) {
        mMirLeftWidgetBox = null;
        mMirRightWidgetBox = null;
        boolean hasL = leftWidgetId > 0;
        boolean hasR = rightWidgetId > 0;
        if (hasL || !hasR) {
            mMirLeftWidgetBox = new FrameLayout(ctx);
            LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            if (hasR) lLp.rightMargin = dp(ctx, gapDp);
            container.addView(mMirLeftWidgetBox, lLp);
            mountSidebarAppWidget(ctx, mMirLeftWidgetBox, leftWidgetId, 0, availWpx, availHpx, true);
        }
        if (hasR) {
            mMirRightWidgetBox = new FrameLayout(ctx);
            container.addView(mMirRightWidgetBox, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            mountSidebarAppWidget(ctx, mMirRightWidgetBox, rightWidgetId, 1, availWpx, availHpx, true);
        }
    }

    public LinearLayout buildMirrorDualWing(
            Context ctx, int wingW, int wingH, int widgetId, boolean isLeft, List<String> presets) {
        float density = Math.max(0.5f, ctx.getResources().getDisplayMetrics().density);
        float dpW = wingW / density;
        boolean horizWing = dpW > (wingH / density) * 1.4f;
        boolean compact = dpW < 230f || horizWing;
        int slot = isLeft ? 0 : 1;

        LinearLayout outer = new LinearLayout(ctx);
        outer.setOrientation(horizWing ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        outer.setBackgroundColor(0xFF000000 | host.theme().bgColor);
        outer.setClipChildren(true);
        outer.setClipToPadding(true);
        int padH = dp(ctx, compact ? 6 : 12);
        int padV = dp(ctx, compact ? 8 : 14);
        outer.setPadding(padH, padV, padH, padV);

        ScrollView sv = new ScrollView(ctx);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout cardsCol = new LinearLayout(ctx);
        cardsCol.setOrientation(LinearLayout.VERTICAL);
        addPresetCardsGrid(ctx, cardsCol, presets, horizWing && dpW >= 540f ? 2 : 1, compact, compact ? 7 : 9);
        sv.addView(cardsCol);

        FrameLayout wBox = new FrameLayout(ctx);
        if (isLeft) mMirLeftWidgetBox = wBox;
        else mMirRightWidgetBox = wBox;

        int innerW = Math.max(dp(ctx, 56), wingW - padH * 2);
        int innerH = Math.max(dp(ctx, 80), wingH - padV * 2);
        float cardsFrac = (widgetId > 0) ? (horizWing ? 0.55f : 0.54f) : 0.80f;
        float widgetFrac = 1.0f - cardsFrac;
        if (horizWing) {
            LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, cardsFrac);
            svLp.rightMargin = dp(ctx, 8);
            outer.addView(sv, svLp);
            outer.addView(wBox, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, widgetFrac));
            int availW = Math.round(Math.max(dp(ctx, 56), innerW - dp(ctx, 8)) * widgetFrac);
            mountSidebarAppWidget(ctx, wBox, widgetId, slot, availW, innerH, compact);
        } else {
            LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, cardsFrac);
            svLp.bottomMargin = dp(ctx, 8);
            outer.addView(sv, svLp);
            outer.addView(wBox, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, widgetFrac));
            int availH = Math.round(Math.max(dp(ctx, 72), innerH - dp(ctx, 8)) * widgetFrac);
            mountSidebarAppWidget(ctx, wBox, widgetId, slot, innerW, availH, compact);
        }
        return outer;
    }

    public void mountSidebarAppWidget(
            Context ctx, FrameLayout box, int widgetId, int slot, int availWpx, int availHpx, boolean compact) {
        if (box == null) return;
        box.removeAllViews();
        box.setClipChildren(true);
        box.setClipToPadding(true);
        if (widgetId > 0 && (availWpx < dp(ctx, 90) || availHpx < dp(ctx, 72))) {
            LinearLayout smallCard = makeMirrorCard(ctx, true);
            smallCard.setGravity(Gravity.CENTER);
            TextView stv = makeMirLabel(ctx, "空间较窄\n未挂载小组件", 11f, host.theme().subColor, false);
            stv.setGravity(Gravity.CENTER);
            smallCard.addView(stv);
            box.addView(smallCard, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));
            return;
        }
        if (widgetId > 0 && host.widgets().manager() != null && host.widgets().host() != null) {
            try {
                AppWidgetProviderInfo info = host.widgets().manager().getAppWidgetInfo(widgetId);
                if (info != null) {
                    AppWidgetHostView hv = host.widgets().host().createView(ctx, widgetId, info);
                    hv.setAppWidget(widgetId, info);
                    float density = Math.max(0.5f, ctx.getResources().getDisplayMetrics().density);
                    int ratioMode = host.widgetRatio(slot);
                    float ratio;
                    if (ratioMode == 1) {
                        ratio = 1.0f;
                    } else if (ratioMode == 2) {
                        ratio = 0.75f;
                    } else if (ratioMode == 3) {
                        ratio = 16f / 9f;
                    } else if (ratioMode == 4) {
                        ratio = 0f; // fill slot
                    } else {
                        if (Build.VERSION.SDK_INT >= 31 && info.targetCellWidth > 0 && info.targetCellHeight > 0) {
                            ratio = info.targetCellWidth / (float) info.targetCellHeight;
                        } else if (info.minWidth > 0 && info.minHeight > 0) {
                            ratio = info.minWidth / (float) info.minHeight;
                        } else {
                            ratio = 1.15f;
                        }
                        ratio = Math.max(0.45f, Math.min(2.4f, ratio));
                    }

                    int fitW = availWpx;
                    int fitH = availHpx;
                    if (ratio > 0.01f) {
                        fitH = Math.round(fitW / ratio);
                        if (fitH > availHpx) {
                            fitH = availHpx;
                            fitW = Math.round(fitH * ratio);
                        }
                        fitW = Math.max(Math.min(availWpx, dp(ctx, 88)), Math.min(availWpx, fitW));
                        fitH = Math.max(Math.min(availHpx, dp(ctx, 72)), Math.min(availHpx, fitH));
                    }

                    int dpFitW = Math.max(60, Math.round(fitW / density));
                    int dpFitH = Math.max(60, Math.round(fitH / density));
                    try {
                        Bundle opts = new Bundle();
                        opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, dpFitW);
                        opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, dpFitW);
                        opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, dpFitH);
                        opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, dpFitH);
                        if (Build.VERSION.SDK_INT >= 31) {
                            ArrayList<android.util.SizeF> sizes = new ArrayList<>();
                            sizes.add(new android.util.SizeF(dpFitW, dpFitH));
                            opts.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, sizes);
                        }
                        hv.updateAppWidgetOptions(opts);
                    } catch (Throwable ignored) {}
                    GradientDrawable wBg = new GradientDrawable();
                    wBg.setColor(host.theme().widgetBgColor);
                    wBg.setCornerRadius(dp(ctx, 12));
                    wBg.setStroke(1, host.theme().cardStrokeColor);
                    hv.setBackground(wBg);
                    hv.setClipChildren(true);
                    hv.setClipToPadding(true);
                    hv.setClipToOutline(true);
                    hv.setPadding(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4));
                    FrameLayout.LayoutParams hvLp = new FrameLayout.LayoutParams(
                            fitW, fitH, Gravity.CENTER);
                    box.addView(hv, hvLp);
                    return;
                }
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }
        // Subtle placeholder card showing how to add system widgets
        LinearLayout hint = makeMirrorCard(ctx, compact);
        hint.setGravity(Gravity.CENTER);
        TextView ht = makeMirLabel(ctx,
                compact ? "系统小组件\n可在控制台绑定" : "暂无绑定系统小组件\n可在 ExtBridge 控制台\n添加天气/时钟/日历等小组件",
                compact ? 11.5f : 13f, host.theme().subColor, false);
        ht.setGravity(Gravity.CENTER);
        hint.addView(ht);
        FrameLayout.LayoutParams hLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP);
        box.addView(hint, hLp);
    }

    private static String formatSpeedRate(double bytesPerSec) {
        if (bytesPerSec < 1024.0) return String.format(Locale.US, "%.0f B/s", Math.max(0.0, bytesPerSec));
        if (bytesPerSec < 1024.0 * 1024.0) return String.format(Locale.US, "%.1f KB/s", bytesPerSec / 1024.0);
        return String.format(Locale.US, "%.2f MB/s", bytesPerSec / (1024.0 * 1024.0));
    }

    private static String formatCountdown(long totalSec) {
        long s = Math.max(0L, totalSec);
        long m = s / 60L;
        long r = s % 60L;
        return String.format(Locale.US, "%02d:%02d", m, r);
    }

    public void refreshMirrorSideViews(LegacyStatusRecord st) {
        com.extbridge.helper.sky0458.model.LocalMetricsSnapshot metrics=host.metrics();
        if (mMirBattIcon != null) mMirBattIcon.setBattery(host.battPct(), host.battCharging());
        if (mMirBattMain != null) {
            mMirBattMain.setText(host.battPct() + "%" + (host.battCharging() ? " · 充电中" : ""));
            int chgCol = host.theme().lightMode ? 0xFF16A34A : 0xFF4ADE80;
            int lowCol = host.theme().lightMode ? 0xFFDC2626 : 0xFFF87171;
            mMirBattMain.setTextColor(host.battCharging() ? chgCol : (host.battPct() <= 20 ? lowCol : host.theme().titleColor));
        }
        if (mMirBattSub != null) {
            String bd = (host.telemetry() != null && !host.telemetry().battDetail.isEmpty())
                    ? host.telemetry().battDetail : (host.battCharging() ? "充电中" : "电池供电");
            mMirBattSub.setText(bd);
        }
        if (mMirWifiIcon != null) mMirWifiIcon.setActiveState(host.sys().valid && host.sys().wifiOn);
        if (mMirWifiMain != null) {
            if (!host.sys().valid || !host.sys().wifiOn) mMirWifiMain.setText("Wi-Fi 已关闭");
            else mMirWifiMain.setText(host.sys().wifiSsid.isEmpty() ? "Wi-Fi 未连接" : host.sys().wifiSsid);
        }
        if (mMirWifiSub != null) {
            String wd = (host.telemetry() != null && !host.telemetry().wifiDetail.isEmpty())
                    ? host.telemetry().wifiDetail : ((host.sys().valid && host.sys().wifiOn) ? "已连接" : "点击系统设置开启");
            mMirWifiSub.setText(wd);
        }
        if (mMirBtIcon != null) mMirBtIcon.setActiveState(host.sys().valid && host.sys().btOn);
        if (mMirBtMain != null) {
            mMirBtMain.setText((host.sys().valid && host.sys().btOn) ? "蓝牙已开启" : "蓝牙已关闭");
        }
        if (mMirBtSub != null) {
            if (!host.sys().valid || !host.sys().btOn) mMirBtSub.setText("未启用");
            else mMirBtSub.setText(host.sys().btName.isEmpty() ? "暂未连接音频/外设" : host.sys().btName);
        }

        if (mMirAudioRoute != null) {
            String route = (host.telemetry() != null && !host.telemetry().audioRoute.isEmpty())
                    ? host.telemetry().audioRoute : "平板扬声器";
            mMirAudioRoute.setText(route);
        }
        if (host.audio()!=null&&host.audio().available() && mMirVolProg != null) {
            int max = host.audio().maximum();
            int cur = host.audio().volume();
            int pct = Math.round(cur * 100f / max);
            mMirVolProg.setProgress(pct);
            if (mMirAudioIcon != null) mMirAudioIcon.setVolumeLevel(cur == 0 ? 0 : (pct > 50 ? 2 : 1));
            if (mMirAudioSub != null) {
                String ad = (host.telemetry() != null && !host.telemetry().audioDetail.isEmpty())
                        ? host.telemetry().audioDetail : ("媒体音量 " + pct + "%");
                mMirAudioSub.setText(ad);
            }
        }

        if (mMirMediaBadge != null && mMirMediaTitle != null && mMirMediaSub != null) {
            if (host.telemetry() != null && !host.telemetry().mediaTitle.isEmpty()) {
                String stTag = (host.telemetry().mediaState == 3) ? "正在播放"
                        : (host.telemetry().mediaState == 2 ? "已暂停" : "最近播放");
                String appName = resolvePkgLabel(host.telemetry().mediaPkg);
                mMirMediaBadge.setText(appName.isEmpty() ? stTag : (stTag + " · " + appName));
                mMirMediaTitle.setText(host.telemetry().mediaTitle);
                mMirMediaSub.setText(host.telemetry().mediaSubtitle);
                mMirMediaSub.setVisibility(host.telemetry().mediaSubtitle.isEmpty() ? View.GONE : View.VISIBLE);
            } else {
                mMirMediaBadge.setText("媒体播放");
                mMirMediaTitle.setText("当前暂无媒体会话");
                mMirMediaSub.setVisibility(View.GONE);
            }
        }
        if (mMirCalBody != null) {
            String cal = (host.telemetry() != null && !host.telemetry().calendarText.isEmpty())
                    ? host.telemetry().calendarText : "近两日暂无日历日程";
            mMirCalBody.setText(cal);
        }

        if (mMirPerfMain != null && mMirPerfSub != null && mMirPerfProg != null && metrics.sampled) {
            long upMin = SystemClock.elapsedRealtime() / 60000L;
            mMirPerfMain.setText(String.format(Locale.US, "可用 %.1f / %.0f GB", metrics.memAvailGb, metrics.memTotalGb));
            mMirPerfSub.setText(String.format(Locale.US, "已用 %d%% · %d核心 · 运行 %dh%02dm",
                    metrics.memPct, Runtime.getRuntime().availableProcessors(), upMin / 60L, upMin % 60L));
            mMirPerfProg.setProgress(metrics.memPct);
        }

        if (mMirNetMain != null && mMirNetSub != null && metrics.sampled) {
            mMirNetMain.setText("↓ " + formatSpeedRate(metrics.rxRate));
            mMirNetSub.setText("↑ " + formatSpeedRate(metrics.txRate)
                    + String.format(Locale.US, " · 累计 %.1f MB", metrics.rxTotalMb));
        }

        if (mMirStorageMain != null && mMirStorageSub != null && mMirStorageProg != null && metrics.sampled) {
            mMirStorageMain.setText(String.format(Locale.US, "剩 %.1f GB (总 %.0fG)",
                    metrics.storageAvailGb, metrics.storageTotalGb));
            mMirStorageSub.setText("已用 " + metrics.storagePct + "% · 主屏亮度 " + metrics.brightnessPct + "%");
            mMirStorageProg.setProgress(metrics.storagePct);
        }

        if (mMirPomoTime != null) {
            if(pomodoro.tick(SystemClock.elapsedRealtime())&&host.handler()!=null)host.handler().removeCallbacks(mPomoTickTask);
            mMirPomoTime.setText(formatCountdown(pomodoro.remain()));
            if (mMirPomoToggleBtn != null) {
                mMirPomoToggleBtn.setText(pomodoro.running() ? "暂停" : "开始专注");
            }
        }

        if (mMirMemoBody != null) {
            mMirMemoBody.setText(host.memo());
        }

        boolean dimmed = host.sys().valid && host.sys().screenDimmed;
        if (mMirDimMain != null) {
            mMirDimMain.setText(dimmed ? "主屏状态：最低亮度" : "主屏状态：正常亮度");
            mMirDimMain.setTextColor(dimmed
                    ? (host.theme().lightMode ? 0xFFB45309 : 0xFFFDE047)
                    : host.theme().subColor);
        }
        if (mMirDimBtn != null) {
            mMirDimBtn.setText(dimmed ? "恢复亮度" : "最低亮度");
            setMirPillBg(mMirDimBtn, dimmed ? HyperUi.HYPER_BLUE : 0xFF334155);
        }
        if (mMirQuickDimBtn != null) {
            mMirQuickDimBtn.setText(dimmed ? "主屏已最低亮度 · 点此恢复" : "主屏最低亮度（省电防刺眼）");
            setMirPillBg(mMirQuickDimBtn, dimmed ? HyperUi.HYPER_BLUE : 0xFF334155);
        }
    }

    private String resolvePkgLabel(String pkg){return host.packageLabel(pkg);}

    public void resetMirrorSideChildRefs() {
        mMirBattIcon = null;
        mMirBattMain = null;
        mMirBattSub = null;
        mMirWifiIcon = null;
        mMirWifiMain = null;
        mMirWifiSub = null;
        mMirBtIcon = null;
        mMirBtMain = null;
        mMirBtSub = null;
        mMirAudioIcon = null;
        mMirAudioRoute = null;
        mMirAudioSub = null;
        mMirVolProg = null;
        mMirMediaBadge = null;
        mMirMediaTitle = null;
        mMirMediaSub = null;
        mMirCalBody = null;
        mMirPerfMain = null;
        mMirPerfSub = null;
        mMirPerfProg = null;
        mMirNetMain = null;
        mMirNetSub = null;
        mMirStorageMain = null;
        mMirStorageSub = null;
        mMirStorageProg = null;
        mMirPomoTime = null;
        mMirPomoToggleBtn = null;
        mMirMemoBody = null;
        mMirDimMain = null;
        mMirDimBtn = null;
        mMirQuickDimBtn = null;
        mMirLeftWidgetBox = null;
        mMirRightWidgetBox = null;
    }

}
