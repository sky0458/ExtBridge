package com.extbridge.helper.sky0458.controller



import com.extbridge.helper.sky0458.controller.ui.MainUiDependencies
import com.extbridge.helper.sky0458.controller.ui.OutputChooserHandle
import com.extbridge.helper.sky0458.protocol.ManifestComponents
import com.extbridge.helper.sky0458.protocol.LegacyUiModes
import com.extbridge.helper.sky0458.model.LegacyStatusRecord
import com.extbridge.helper.sky0458.model.LegacySystemRecord
import com.extbridge.helper.sky0458.model.LegacyApplyRecord
import com.extbridge.helper.sky0458.service.ActivationFacadeService

import com.extbridge.helper.sky0458.controller.components.DisplayUiText


import android.app.ActivityOptions
import android.app.NotificationManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.extbridge.helper.sky0458.controller.ui.ActivationSheet
import com.extbridge.helper.sky0458.controller.ui.CustomMirrorColorDialog
import com.extbridge.helper.sky0458.controller.ui.CustomResolutionDialog
import com.extbridge.helper.sky0458.controller.ui.DevOptionsGuideDialog
import com.extbridge.helper.sky0458.controller.ui.DiagnosticsSheet
import com.extbridge.helper.sky0458.controller.ui.EdidAndRefreshSheet
import com.extbridge.helper.sky0458.controller.ui.ExtHyperTheme
import com.extbridge.helper.sky0458.controller.ui.ExtTextField
import com.extbridge.helper.sky0458.controller.ui.ExtThemePrefs
import com.extbridge.helper.sky0458.controller.ui.ExtVectorIcons
import com.extbridge.helper.sky0458.controller.ui.HyperAmber
import com.extbridge.helper.sky0458.controller.ui.HyperBentoTile
import com.extbridge.helper.sky0458.controller.ui.HyperBlue
import com.extbridge.helper.sky0458.controller.ui.HyperGreen
import com.extbridge.helper.sky0458.controller.ui.HyperPurple
import com.extbridge.helper.sky0458.controller.ui.HyperRed
import com.extbridge.helper.sky0458.controller.ui.MirrorLayoutSelectorGrid
import com.extbridge.helper.sky0458.controller.ui.MirrorMemoDialog
import com.extbridge.helper.sky0458.controller.ui.MirrorPresetManagerSheet
import com.extbridge.helper.sky0458.controller.ui.MirrorWidgetSlotSheet
import com.extbridge.helper.sky0458.controller.ui.PermissionChecklistDialog
import com.extbridge.helper.sky0458.controller.ui.StatusPillBadge
import com.extbridge.helper.sky0458.controller.ui.WidgetCandidateItem
import com.extbridge.helper.sky0458.controller.ui.isEffectiveDark
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.util.Locale
import kotlin.math.roundToInt

open class MainEntry : ComponentActivity() {
    private val client get()=deps.client
    private val runtime get()=deps.runtime
    private val mirror get()=deps.mirror
    private val dock get()=deps.dock
    private val activation get()=deps.activation
    private val shizuku get()=deps.shizuku
    private val onboarding get()=deps.onboarding
    private val widgets get()=deps.widgets
    private val widgetPending by lazy { widgets.pending() }
    private val stateRefreshRevision = java.util.concurrent.atomic.AtomicLong()
    private var outputController: OutputChooserHandle? = null

    companion object {
        private lateinit var deps: MainUiDependencies
        @JvmStatic fun install(value: MainUiDependencies) { deps=value }
        private val RES_PRESETS = arrayOf(
            intArrayOf(3840, 2160),
            intArrayOf(3440, 1440),
            intArrayOf(2560, 1600),
            intArrayOf(2560, 1440),
            intArrayOf(2560, 1080),
            intArrayOf(1920, 1200),
            intArrayOf(1920, 1080),
            intArrayOf(1600, 900),
            intArrayOf(1280, 720),
        )
        private val RES_DROPDOWN_LABELS = listOf(
            "3840×2160 · 4K 超采",
            "3440×1440 · 21:9 准4K",
            "2560×1600 · 2.5K 16:10",
            "2560×1440 · 2K 原生推荐",
            "2560×1080 · 21:9 带鱼屏",
            "1920×1200 · 16:10 宽屏",
            "1920×1080 · 1080p 标准",
            "1600×900 · 900p 轻量",
            "1280×720 · 720p 省流稳帧",
            "自定义宽高…",
        )
        private val ROT_LABELS = listOf(
            "0° 正常横屏",
            "90° 顺时针竖屏",
            "180° 倒置横屏",
            "270° 逆时针竖屏",
        )
        private val DPI_QUICK_PRESETS = listOf(120, 160, 200, 240, 280)


        private const val REQ_NOTIF_STARTUP = 3901
        private const val REQ_NOTIF_DEV_GATE = 3902
        private const val REQ_BIND_APPWIDGET = 4101
        private const val REQ_CONF_APPWIDGET = 4102

        private const val PERM_MODE_NONE = 0
        private const val PERM_MODE_STARTUP = 1
        private const val PERM_MODE_DEV_GATE = 2
    }

    data class AppRuleEntry(
        val pkg: String,
        val label: String,
        val icon: ImageBitmap?,
        val mode: Int,
    )

    private val handler = Handler(Looper.getMainLooper())

    // Reactive Compose state
    private var themeModeIdx by mutableIntStateOf(0)
    private var navTab by mutableIntStateOf(0)
    private var displaySubTab by mutableIntStateOf(0) // 0=DeX, 1=Mirror

    private var daemonStatus by mutableStateOf(LegacyStatusRecord())
    private var screenDimmed by mutableStateOf(false)
    private var dockAutoHide by mutableStateOf(false)

    // DeX canvas editing state
    private var selW by mutableIntStateOf(2560)
    private var selH by mutableIntStateOf(1440)
    private var selDpi by mutableIntStateOf(240)
    private var selFps by mutableFloatStateOf(60f)
    private var selRot by mutableIntStateOf(0)
    private var selPhysModeId by mutableIntStateOf(-1)
    private var physNotice by mutableStateOf("")
    private var initedFromDaemon = false
    private var suppressDaemonSyncUntilMs = 0L
    private var lastPhysW = 0
    private var lastPhysH = 0
    private var lastPhysFps = 60f

    // Mirror sidebar state
    private var mirrorSideMode by mutableIntStateOf(1)
    private val mirrorPresets = mutableStateListOf<String>()
    private var mirrorThemeId by mutableStateOf("night")
    private var mirrorSpeedIdx by mutableIntStateOf(1)
    private var mirrorMemoPreview by mutableStateOf("")
    private var widgetSlot0Label by mutableStateOf<String?>(null)
    private var widgetSlot1Label by mutableStateOf<String?>(null)
    private var widgetSlot0Ratio by mutableIntStateOf(0)
    private var widgetSlot1Ratio by mutableIntStateOf(0)

    // Permission & Onboarding state
    private var notifGranted by mutableStateOf(true)
    private var overlayGranted by mutableStateOf(true)
    private var a11yGranted by mutableStateOf(true)
    private var pendingPermMode = PERM_MODE_NONE
    private var startupPermInProgress = false
    private var waitingSettingsReturn = false
    private var userSkippedActivation = false
    private var autoShizukuTried = false
    private var autoRootTried = false
    private var pendingShizukuAutoRun = false

    // Overlay Sheets & Dialogs visibility
    private var showDiagSheet by mutableStateOf(false)
    private var showActivationSheet by mutableStateOf(false)
    private var activationInitTab by mutableIntStateOf(0)
    private var showPermDialog by mutableStateOf(false)
    private var permDialogIsDevGate by mutableStateOf(false)
    private var showDevGuideDialog by mutableStateOf(false)
    private var showCustomResDialog by mutableStateOf(false)
    private var showEdidSheet by mutableStateOf(false)
    private var showPresetMgrSheet by mutableStateOf(false)
    private var showMemoDialog by mutableStateOf(false)
    private var showCustomColorDialog by mutableStateOf(false)
    private var showWidgetSheet by mutableStateOf(false)
    private var activeWidgetSlot by mutableIntStateOf(0)

    // Activation sheet live state
    private var autoShizukuEnabled by mutableStateOf(false)
    private var shizukuAlive by mutableStateOf(false)
    private var shizukuGranted by mutableStateOf(false)
    private var shizukuInstalled by mutableStateOf(false)
    private var shizukuRationale by mutableStateOf(false)
    private var shizukuSummary by mutableStateOf("")
    private var autoRootEnabled by mutableStateOf(false)
    private var autoCloseWifiAdbEnabled by mutableStateOf(false)
    private var hasSuHint by mutableStateOf(false)
    private var mdnsHint by mutableStateOf("")
    private var pairHost by mutableStateOf("")
    private var pairPort by mutableStateOf("")
    private var pairCode by mutableStateOf("")
    private var connPort by mutableStateOf("")
    private var hostEdited = false
    private var pairPortEdited = false
    private var connPortEdited = false
    private var actWorking by mutableStateOf(false)
    private var actStatusText by mutableStateOf("")
    private var actStatusColor by mutableStateOf(HyperBlue)

    // Widget picker & App rules cache
    private val widgetCandidates = mutableStateListOf<WidgetCandidateItem>()
    private var widgetLoading by mutableStateOf(false)

    private val appRuleItems = mutableStateListOf<AppRuleEntry>()
    private var appRulesLoading by mutableStateOf(false)
    private var appRulesLoadedOnce = false

    private val binderReadyCb = Runnable {
        handler.post {
            if (!isFinishing && !isDestroyed) refreshAllState(syncFromDaemon = true)
        }
    }

    private val refreshLoop = object : Runnable {
        override fun run() {
            val connected = client.getService() != null
            if (!connected) {
                client.requestBinder(this@MainEntry)
            }
            refreshAllState(syncFromDaemon = false)
            handler.postDelayed(this, if (connected) 2000L else 1200L)
        }
    }

    private val autoPromptCheck: Runnable = object : Runnable {
        override fun run() {
            if (isFinishing || startupPermInProgress || showPermDialog) return
            if (client.getService() != null) return
            if (!autoShizukuTried && activation.isAutoShizukuEnabled(this@MainEntry) && shizuku.readyAndGranted()) {
                autoShizukuTried = true
                Toast.makeText(this@MainEntry, "正在通过 Shizuku 自动激活 ExtBridge 服务…", Toast.LENGTH_SHORT).show()
                activation.shizukuBootstrapAsync(this@MainEntry, false, object : ActivationFacadeService.ProgressListener {
                    override fun onStep(message: String?) {}
                    override fun onResult(success: Boolean, message: String?) {
                        refreshAllState(syncFromDaemon = true)
                        if (!success && !isFinishing && !userSkippedActivation && !showActivationSheet) {
                            handler.post(autoPromptCheck)
                        }
                    }
                })
                return
            }
            if (!autoRootTried && activation.isAutoRootEnabled(this@MainEntry)) {
                autoRootTried = true
                Toast.makeText(this@MainEntry, "正在尝试自动 Root 激活 ExtBridge 服务…", Toast.LENGTH_SHORT).show()
                activation.rootBootstrapAsync(this@MainEntry, false, object : ActivationFacadeService.ProgressListener {
                    override fun onStep(message: String?) {}
                    override fun onResult(success: Boolean, message: String?) {
                        refreshAllState(syncFromDaemon = true)
                        if (!success && !isFinishing && !userSkippedActivation && !showActivationSheet) {
                            openActivationSheet()
                        }
                    }
                })
                return
            }
            if (!userSkippedActivation && !showActivationSheet) {
                openActivationSheet()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ensureOnDisplay0()) return
        enableEdgeToEdge()
        outputController = deps.output.apply(this)

        themeModeIdx = deps.theme.apply(this).get()
        runtime.setStopping(false)
        runtime.ensureStarted(this)

        bindShizukuCallbacks()
        syncLocalPrefsToState()
        refreshAllState(syncFromDaemon = true)

        if (!onboarding.startupDone(this) && !hasAllCorePerms()) {
            startupPermInProgress = true
            handler.postDelayed({ startFirstLaunchPermissions() }, 220L)
        }

        val verName = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "3.5.6"
        }.getOrDefault("3.5.6")

        setContent {
            ExtHyperTheme(themeModeIndex = themeModeIdx) {
                val dark = isEffectiveDark(themeModeIdx)
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }
                MainAppShell(versionName = verName)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        outputController?.start()
        bindShizukuCallbacks()
        client.setOnBinderReady(binderReadyCb)
        if (client.getService() == null) client.requestBinder(this)
        runtime.setStopping(false)
        runtime.ensureStarted(this)
        syncLocalPrefsToState()

        if (waitingSettingsReturn) {
            waitingSettingsReturn = false
            runtime.refresh(this)
            refreshAllState(syncFromDaemon = false)
            if (pendingPermMode == PERM_MODE_STARTUP) {
                finishOrPromptStartupPerms()
            } else if (pendingPermMode == PERM_MODE_DEV_GATE) {
                if (hasAllCorePerms()) {
                    completeDevGateAndLaunch()
                } else {
                    openPermDialog(isDevGate = true)
                }
            }
        } else {
            refreshAllState(syncFromDaemon = false)
        }

        handler.removeCallbacks(refreshLoop)
        handler.post(refreshLoop)
        handler.removeCallbacks(autoPromptCheck)
        if (!startupPermInProgress) {
            handler.postDelayed(autoPromptCheck, 450L)
        }
    }

    override fun onPause() {
        outputController?.stop()
        stateRefreshRevision.incrementAndGet()
        super.onPause()
        client.removeOnBinderReady(binderReadyCb)
        handler.removeCallbacks(refreshLoop)
        handler.removeCallbacks(autoPromptCheck)
    }

    override fun onDestroy() {
        shizuku.unbindUiCallbacks()
        activation.stopDiscoveryIfIdle()
        handler.removeCallbacksAndMessages(null)
        outputController?.close()
        outputController = null
        super.onDestroy()
    }

    private fun bindShizukuCallbacks() {
        shizuku.bindUiCallbacks(
            {
                if (!isFinishing && !isDestroyed) {
                    refreshShizukuUiState()
                    if (!startupPermInProgress && !autoShizukuTried &&
                        client.getService() == null &&
                        activation.isAutoShizukuEnabled(this) &&
                        shizuku.readyAndGranted()
                    ) {
                        handler.removeCallbacks(autoPromptCheck)
                        handler.post(autoPromptCheck)
                    }
                }
            },
            { granted ->
                if (!isFinishing && !isDestroyed) {
                    refreshShizukuUiState()
                    val shouldRun = pendingShizukuAutoRun
                    pendingShizukuAutoRun = false
                    if (granted && shouldRun) {
                        triggerShizukuActivation()
                    } else if (!granted) {
                        actWorking = false
                        actStatusColor = HyperRed
                        actStatusText = "未获得 Shizuku 授权；若曾勾选不再询问，请打开 Shizuku 手动勾选 ExtBridge。"
                    }
                }
            },
        )
    }

    private fun shizukuSummary(): String {
        if(shizuku.binderAlive()) {
            if(shizuku.preV11()) return "当前 Shizuku 版本过低（低于 v11），请升级 Shizuku 后重试。"
            val uid=shizuku.remoteUid()
            val mode=if(uid==0) "Root / Sui 模式" else "ADB Shell 模式 · uid=${if(uid>0) uid else 2000}"
            if(shizuku.permissionGranted()) return "Shizuku 服务运行中（$mode）· 已授权，可免配对码一键激活"
            if(shizuku.showRationale()) return "Shizuku 服务运行中（$mode）· 曾在弹窗中设为不再询问，请打开 Shizuku 手动勾选 ExtBridge"
            return "Shizuku 服务运行中（$mode）· 点击下方按钮授权后自动激活"
        }
        if(shizuku.installed(this)) return "已安装 Shizuku，但后台服务尚未启动。点击「打开 Shizuku」启动后再返回即可一键激活。"
        return "未检测到 Shizuku / Sui 服务。若设备已常驻 Shizuku 可免输配对码秒级激活；未安装也可直接使用左侧「无线调试」。"
    }

    private fun refreshShizukuUiState() {
        shizukuInstalled = shizuku.installed(this)
        shizukuAlive = shizuku.binderAlive()
        shizukuGranted = shizuku.permissionGranted()
        shizukuRationale = shizuku.showRationale()
        shizukuSummary = shizukuSummary()
    }

    private fun ensureOnDisplay0(): Boolean {
        return try {
            val d = display
            if (d != null && d.displayId != 0) {
                val i = Intent().setClassName(this, ManifestComponents.MAIN_ACTIVITY)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                val opts = ActivityOptions.makeBasic().setLaunchDisplayId(0)
                startActivity(i, opts.toBundle())
                finishAndRemoveTask()
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun syncLocalPrefsToState() {
        dockAutoHide = dock.enabled(this)
        autoShizukuEnabled = activation.isAutoShizukuEnabled(this)
        autoRootEnabled = activation.isAutoRootEnabled(this)
        autoCloseWifiAdbEnabled = activation.isAutoCloseWifiAdbEnabled(this)
        hasSuHint = activation.hasSuBinaryHint()
        refreshShizukuUiState()
        mirrorThemeId = mirror.getMirrorThemeId(this)
        mirrorSpeedIdx = mirror.getMirrorCursorSpeedIdx(this)
        mirrorMemoPreview = mirror.getMirrorMemoText(this)
        val slots = mirror.getMirrorPresetSlots(this)
        mirrorPresets.clear()
        mirrorPresets.addAll(slots)
        widgetSlot0Ratio = mirror.getMirrorWidgetRatio(this, 0)
        widgetSlot1Ratio = mirror.getMirrorWidgetRatio(this, 1)
        widgetSlot0Label = resolveBoundWidgetLabel(0)
        widgetSlot1Label = resolveBoundWidgetLabel(1)
    }

    private fun resolveBoundWidgetLabel(slot: Int): String? {
        val wid=mirror.getMirrorWidgetId(this,slot)
        if(wid<=0)return null
        return runCatching {
            val lbl=widgets.label(this,wid) ?: return null
            val idx=mirror.getMirrorWidgetRatio(this,slot)
            lbl+if(idx in 1..DisplayUiText.MIRROR_WIDGET_RATIO_LABELS.lastIndex) " (${DisplayUiText.MIRROR_WIDGET_RATIO_LABELS[idx]})" else ""
        }.getOrNull()
    }

    private fun refreshAllState(syncFromDaemon: Boolean) {
        notifGranted = checkNotifPerm()
        overlayGranted = onboarding.overlay(this)
        a11yGranted = checkA11yPerm()
        dockAutoHide = dock.enabled(this)

        val refreshRevision = stateRefreshRevision.incrementAndGet()
        Thread {
            val st = client.readStatus(LegacyStatusRecord())
            val sys = if (st.connected) client.getSysStatus(LegacySystemRecord()) else LegacySystemRecord()
            runOnUiThread {
                if (isFinishing || isDestroyed || refreshRevision != stateRefreshRevision.get()) return@runOnUiThread
                val prevMode = daemonStatus.mirrorMode
                val wasConnected = daemonStatus.connected
                daemonStatus = st
                screenDimmed = (sys.valid && sys.screenDimmed) || runtime.blackoutActive()

                if (st.connected) {
                    userSkippedActivation = false
                    if (showActivationSheet) {
                        showActivationSheet = false
                        activation.stopDiscovery()
                        activation.cancelPairingNotification(this)
                        Toast.makeText(this, "ExtBridge 核心服务已连接", Toast.LENGTH_SHORT).show()
                    }
                    val syncAllowed = android.os.SystemClock.uptimeMillis() >= suppressDaemonSyncUntilMs
                    if ((syncFromDaemon && !initedFromDaemon) || (!wasConnected)) {
                        initedFromDaemon = true
                        selW = st.virtW
                        selH = st.virtH
                        selDpi = st.virtDpi
                        selFps = st.virtFps
                        selRot = st.virtRot
                        displaySubTab = if (st.mirrorMode == LegacyUiModes.MIRROR_MODE_MIRROR) 1 else 0
                    } else if (syncAllowed && selRot != st.virtRot) {
                        selW = st.virtW
                        selH = st.virtH
                        selRot = st.virtRot
                    }
                    if (prevMode != st.mirrorMode) {
                        displaySubTab = if (st.mirrorMode == LegacyUiModes.MIRROR_MODE_MIRROR) 1 else 0
                    }
                    if (syncAllowed) {
                        mirrorSideMode = st.mirrorSideMode
                    }
                    if (st.physW > 0 && st.physH > 0) {
                        lastPhysW = st.physW
                        lastPhysH = st.physH
                        lastPhysFps = if (st.physFps > 10f) st.physFps else 60f
                    }
                }
            }
        }.start()
    }

    // --- UI Composable Hierarchy ---

    @Composable
    private fun MainAppShell(versionName: String) {
        val navItems = remember {
            listOf(
                Triple("控制台", ExtVectorIcons.Dashboard, "ExtBridge"),
                Triple("显示与边栏", ExtVectorIcons.DisplayTuning, "显示与边栏"),
                Triple("应用规则", ExtVectorIcons.AppRules, "分应用显示规则"),
                Triple("设置", ExtVectorIcons.SettingsGear, "设置与服务"),
            )
        }

        LaunchedEffect(navTab, daemonStatus.connected) {
            if (navTab == 2 && daemonStatus.connected && !appRulesLoadedOnce && !appRulesLoading) {
                loadAppRulesAsync()
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 760.dp
            val scrollBehavior = MiuixScrollBehavior()

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    if (!isWide) {
                        TopAppBar(
                            title = navItems[navTab].third,
                            subtitle = headerSubtitle(versionName),
                            scrollBehavior = scrollBehavior,
                            actions = { TopBarQuickActions() },
                        )
                    }
                },
                bottomBar = {
                    if (!isWide) {
                        NavigationBar {
                            navItems.forEachIndexed { idx, (label, icon, _) ->
                                NavigationBarItem(
                                    selected = (navTab == idx),
                                    onClick = { navTab = idx },
                                    icon = icon,
                                    label = label,
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            header = {
                                Box(
                                    modifier = Modifier
                                        .padding(vertical = 8.dp)
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(HyperBlue.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = ExtVectorIcons.MonitorDex,
                                        contentDescription = "ExtBridge",
                                        tint = HyperBlue,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                        ) {
                            navItems.forEachIndexed { idx, (label, icon, _) ->
                                NavigationRailItem(
                                    selected = (navTab == idx),
                                    onClick = { navTab = idx },
                                    icon = icon,
                                    label = label,
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            SmallTopAppBar(
                                title = navItems[navTab].third,
                                subtitle = headerSubtitle(versionName),
                                actions = { TopBarQuickActions() },
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clipToBounds(),
                            ) {
                                ActiveTabContent(
                                    isWide = true,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                    ) {
                        ActiveTabContent(
                            isWide = false,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = innerPadding.calculateTopPadding() + 8.dp,
                                bottom = innerPadding.calculateBottomPadding() + 18.dp,
                            ),
                        )
                    }
                }

                AllOverlays()
            }
        }
    }

    private fun headerSubtitle(versionName: String): String {
        val st = daemonStatus
        return when {
            !st.connected -> "v$versionName · 核心服务未激活"
            st.mirrorMode == 1 && st.extId > 0 -> "v$versionName · 镜像请求 Display #${st.extId}（画面待确认）"
            st.vdId > 0 -> "v$versionName · 扩展桌面请求 ${st.virtW}×${st.virtH}（画面待确认）"
            else -> "v$versionName · 服务就绪，待接入显示器"
        }
    }

    @Composable
    private fun TopBarQuickActions() {
        IconButton(onClick = { outputController?.openChooser() }) {
            Icon(imageVector = ExtVectorIcons.DisplayTuning, contentDescription = "独立外屏选择")
        }
        if (!daemonStatus.connected) {
            IconButton(
                onClick = {
                    userSkippedActivation = false
                    openActivationSheet()
                },
            ) {
                Icon(
                    imageVector = ExtVectorIcons.BoltActivate,
                    contentDescription = "激活服务",
                    tint = HyperAmber,
                )
            }
        }
        IconButton(onClick = { showDiagSheet = true }) {
            Icon(
                imageVector = ExtVectorIcons.Diagnostics,
                contentDescription = "连接诊断",
            )
        }
    }

    @Composable
    private fun ActiveTabContent(
        isWide: Boolean,
        contentPadding: PaddingValues,
    ) {
        when (navTab) {
            0 -> DashboardPage(isWide = isWide, contentPadding = contentPadding)
            1 -> DisplayAndSidebarPage(contentPadding = contentPadding)
            2 -> AppRulesPage(contentPadding = contentPadding)
            else -> SettingsPage(contentPadding = contentPadding)
        }
    }

    @Composable
    private fun DashboardPage(
        isWide: Boolean,
        contentPadding: PaddingValues,
    ) {
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clipToBounds(),
                    contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DashboardPrimaryColumn(showJumpCard = false)
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(1.08f)
                        .fillMaxHeight()
                        .clipToBounds(),
                    contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (daemonStatus.mirrorMode == LegacyUiModes.MIRROR_MODE_MIRROR) {
                                MirrorConfigSection()
                            } else {
                                DexConfigSection()
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DashboardPrimaryColumn(showJumpCard = true)
                    }
                }
            }
        }
    }

    @Composable
    private fun DashboardPrimaryColumn(showJumpCard: Boolean) {
        val st = daemonStatus
        val allPermsOk = notifGranted && overlayGranted && a11yGranted

        if (!allPermsOk) {
            Card(
                colors = CardDefaults.defaultColors(color = HyperAmber.copy(alpha = 0.14f)),
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                pressFeedbackType = PressFeedbackType.Sink,
                showIndication = true,
                onClick = { openPermDialog(isDevGate = false) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = ExtVectorIcons.ShieldCheck,
                        contentDescription = null,
                        tint = HyperAmber,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "部分核心权限尚未开启",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceContainer,
                        )
                        Text(
                            text = "点击一键核查无障碍、悬浮窗与通知权限",
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    StatusPillBadge("去处理", HyperAmber)
                }
            }
        }

        // Hero Connection Card
        val (badgeLabel, badgeColor, headline, summary) = when {
            !st.connected -> QuadHero(
                "未激活",
                HyperRed,
                "守护进程尚未运行",
                "支持本机无线调试、Shizuku 一键激活、Root 降权拉起或电脑单行 ADB 命令启动。",
            )
            st.mirrorMode == 1 && st.extId > 0 -> QuadHero(
                "镜像投屏",
                HyperPurple,
                "原生镜像 · Display #${st.extId}",
                "外接物理输出 ${st.physW}×${st.physH} @ ${st.physFps.roundToInt()}Hz · ${DisplayUiText.mirrorSideModeLabel(st.mirrorSideMode)}",
            )
            st.vdId > 0 -> QuadHero(
                "扩展在线",
                HyperGreen,
                "DeX 扩展桌面 · Display #${st.vdId}",
                "渲染 ${st.virtW}×${st.virtH} (${DisplayUiText.rotationLabel(st.virtRot)}) @ ${st.virtDpi}dpi · 物理 ${st.physW}×${st.physH}@${st.physFps.roundToInt()}Hz",
            )
            else -> QuadHero(
                "待机就绪",
                HyperBlue,
                "核心服务在线 · 待插入显示器",
                "已存预设 ${st.virtW}×${st.virtH} @ ${st.virtDpi}dpi · 接入 Type-C 外接屏自动点亮",
            )
        }

        Card(
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(18.dp),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
            onClick = {
                if (!st.connected) {
                    userSkippedActivation = false
                    openActivationSheet()
                } else {
                    showDiagSheet = true
                }
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = headline,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                StatusPillBadge(label = badgeLabel, dotColor = badgeColor)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = summary,
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )

            if (st.connected && st.injectStatus == -1) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(HyperRed.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "点击注入被拦截：请开启开发者选项「USB 调试（安全设置）」",
                        fontSize = 12.sp,
                        color = HyperRed,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            if (!st.connected) {
                TextButton(
                    text = "立即激活后台服务",
                    onClick = {
                        userSkippedActivation = false
                        openActivationSheet()
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(
                        text = "连接诊断",
                        onClick = { showDiagSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = "刷新渲染",
                        onClick = {
                            Thread {
                                client.rebuild()
                                runOnUiThread {
                                    Toast.makeText(this@MainEntry, "已重建扩展渲染管线", Toast.LENGTH_SHORT).show()
                                    refreshAllState(false)
                                }
                            }.start()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Output Mode Switcher
        SmallTitle("输出模式", insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        TabRowWithContour(
            tabs = listOf("DeX 扩展桌面", "原生镜像投屏"),
            selectedTabIndex = if (st.mirrorMode == LegacyUiModes.MIRROR_MODE_MIRROR) 1 else 0,
            onTabSelected = { idx ->
                val targetMode = if (idx == 1) LegacyUiModes.MIRROR_MODE_MIRROR else LegacyUiModes.MIRROR_MODE_DEX
                displaySubTab = idx
                switchOutputMode(targetMode)
            },
            modifier = Modifier.fillMaxWidth(),
        )

        // 2x2 HyperOS Quick Action Bento Tiles
        SmallTitle("快捷控制", insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val routeExt = st.connected && st.inputToExt == 1
            HyperBentoTile(
                title = "键鼠路由",
                subtitle = if (!st.connected) "连接后切换" else if (routeExt) "当前：外接扩展屏" else "当前：本机内屏",
                icon = ExtVectorIcons.RouteSwap,
                active = routeExt,
                onClick = {
                    Thread {
                        val next = client.toggleInput()
                        runOnUiThread {
                            if (next >= 0) {
                                Toast.makeText(
                                    this@MainEntry,
                                    if (next == 1) "键鼠已切至：扩展屏" else "键鼠已切至：本机内屏",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                            runtime.refresh(this@MainEntry)
                            refreshAllState(false)
                        }
                    }.start()
                },
                modifier = Modifier.weight(1f),
            )

            HyperBentoTile(
                title = "大触摸板",
                subtitle = "多指手势与键盘",
                icon = ExtVectorIcons.Touchpad,
                active = false,
                onClick = { launchOnDisplay0(ManifestComponents.TOUCHPAD) },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HyperBentoTile(
                title = if (screenDimmed) "恢复主屏亮屏" else "一键黑屏",
                subtitle = if (screenDimmed) "双击主屏亦可唤醒" else "主屏压至最低亮度",
                icon = ExtVectorIcons.MoonDim,
                active = screenDimmed,
                onClick = {
                    runtime.toggleBlackout(this@MainEntry)
                    handler.postDelayed({ refreshAllState(false) }, 160L)
                },
                modifier = Modifier.weight(1f),
            )

            if (st.mirrorMode == LegacyUiModes.MIRROR_MODE_MIRROR) {
                HyperBentoTile(
                    title = "副屏直控",
                    subtitle = "触控操作镜像边栏",
                    icon = ExtVectorIcons.SidePanel,
                    active = false,
                    activeColor = HyperPurple,
                    onClick = { launchOnDisplay0(ManifestComponents.SIDE_CONTROL) },
                    modifier = Modifier.weight(1f),
                )
            } else {
                HyperBentoTile(
                    title = "打开扩展桌面",
                    subtitle = "唤起外接屏启动器",
                    icon = ExtVectorIcons.MonitorDex,
                    active = false,
                    onClick = {
                        Thread { client.relaunchLauncher() }.start()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (showJumpCard) {
            val isMirror = (st.mirrorMode == LegacyUiModes.MIRROR_MODE_MIRROR)
            Card {
                ArrowPreference(
                    title = if (isMirror) "配置镜像布局与融合边栏" else "调节分辨率、DPI 与旋转方向",
                    summary = if (isMirror) {
                        "${DisplayUiText.mirrorSideModeLabel(mirrorSideMode)} · 已启用 ${mirrorPresets.size} 张信息卡"
                    } else {
                        "画布 ${selW}×${selH} · ${selDpi}dpi · ${DisplayUiText.rotationLabel(selRot)}"
                    },
                    onClick = {
                        displaySubTab = if (isMirror) 1 else 0
                        navTab = 1
                    },
                )
            }
        }
    }

    private data class QuadHero(
        val badge: String,
        val color: Color,
        val title: String,
        val summary: String,
    )

    @Composable
    private fun DisplayAndSidebarPage(contentPadding: PaddingValues) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TabRowWithContour(
                        tabs = listOf("DeX 扩展参数", "原生镜像与边栏"),
                        selectedTabIndex = displaySubTab,
                        onTabSelected = { displaySubTab = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (displaySubTab == 0) {
                        DexConfigSection()
                    } else {
                        MirrorConfigSection()
                    }
                }
            }
        }
    }

    @Composable
    private fun DexConfigSection() {
        val presetIdx = remember(selW, selH) {
            val idx = RES_PRESETS.indexOfFirst { (pw, ph) ->
                (pw == selW && ph == selH) || (pw == selH && ph == selW)
            }
            if (idx >= 0) idx else RES_DROPDOWN_LABELS.lastIndex
        }
        val minPx = minOf(selW, selH)
        val swDp = (minPx * 160f / selDpi.coerceAtLeast(80)).roundToInt()
        val isTabletSw = swDp >= 600

        SmallTitle("桌面渲染画布与缩放", insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        Card {
            OverlayDropdownPreference(
                title = "渲染分辨率预设",
                summary = "当前 ${selW} × ${selH}（4K 可超采锐化，720p/900p 降载稳帧）",
                items = RES_DROPDOWN_LABELS,
                selectedIndex = presetIdx,
                onSelectedIndexChange = { idx ->
                    if (idx in RES_PRESETS.indices) {
                        suppressDaemonSyncUntilMs = android.os.SystemClock.uptimeMillis() + 2500L
                        val (pw, ph) = RES_PRESETS[idx]
                        val portrait = (selRot and 1) == 1
                        selW = if (portrait) ph else pw
                        selH = if (portrait) pw else ph
                        selPhysModeId = -1
                    } else {
                        showCustomResDialog = true
                    }
                },
            )
            SectionLine()
            ArrowPreference(
                title = "自定义宽高与横竖对调",
                summary = "${selW} × ${selH} px",
                onClick = { showCustomResDialog = true },
            )
            SectionLine()
            OverlayDropdownPreference(
                title = "输出桌面旋转方向",
                summary = "竖置显示器选 90° 或 270°",
                items = ROT_LABELS,
                selectedIndex = selRot.coerceIn(0, 3),
                onSelectedIndexChange = { nextRot ->
                    suppressDaemonSyncUntilMs = android.os.SystemClock.uptimeMillis() + 2500L
                    selRot = nextRot
                    val wantPortrait = (nextRot and 1) == 1
                    if ((wantPortrait && selW > selH) || (!wantPortrait && selH > selW)) {
                        val tmp = selW
                        selW = selH
                        selH = tmp
                    }
                    if (client.getService() != null) {
                        applyChosenDexConfig()
                    }
                },
            )
            SectionLine()
            SliderPreference(
                title = "界面缩放密度 (DPI)",
                summary = "等效最小宽度 sw${swDp}dp · ${if (isTabletSw) "平板大屏布局 (sw≥600dp)" else "紧凑布局 (建议降低 DPI 触发大屏 UI)"}",
                value = selDpi.coerceIn(100, 320).toFloat(),
                valueRange = 100f..320f,
                valueText = "${selDpi} dpi",
                showKeyPoints = true,
                keyPoints = listOf(120f, 160f, 200f, 240f, 280f),
                onValueChange = { v ->
                    selDpi = ((v / 4f).roundToInt() * 4).coerceIn(100, 320)
                },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DPI_QUICK_PRESETS.forEach { d ->
                    val active = (selDpi == d)
                    TextButton(
                        text = "$d",
                        onClick = { selDpi = d },
                        colors = if (active) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                        insideMargin = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (physNotice.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(HyperAmber.copy(alpha = 0.14f))
                        .padding(12.dp),
                ) {
                    Text(physNotice, fontSize = 12.sp, color = HyperAmber)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = "应用显示参数",
                    onClick = { applyChosenDexConfig() },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1.25f),
                )
                TextButton(
                    text = "恢复推荐默认",
                    onClick = { applyMonitorRecommendedDefault() },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        SmallTitle("快捷预设与硬件信号", insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        Card {
            ArrowPreference(
                title = "手机外接推荐：1080p 横屏平板预设",
                summary = "一键设为 1920×1080 @ 240dpi (sw540~600dp 轻量稳帧)",
                onClick = {
                    selW = 1920
                    selH = 1080
                    selDpi = 240
                    selFps = 60f
                    selRot = 0
                    selPhysModeId = -1
                    applyChosenDexConfig()
                },
            )
            SectionLine()
            ArrowPreference(
                title = "外接物理信号与目标刷新率",
                summary = "目标 ${selFps.toInt()} Hz · 查看显示器 EDID 硬件档位",
                onClick = { showEdidSheet = true },
            )
        }
    }

    @Composable
    private fun MirrorConfigSection() {
        SmallTitle("画面对齐与融合边栏布局", insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        MirrorLayoutSelectorGrid(
            selectedMode = mirrorSideMode,
            onSelectMode = { mode ->
                suppressDaemonSyncUntilMs = android.os.SystemClock.uptimeMillis() + 1800L
                mirrorSideMode = mode
                Thread {
                    val applied = client.setMirrorSideMode(mode)
                    runOnUiThread {
                        val finalMode = if (applied >= 0) applied else mode
                        mirrorSideMode = finalMode
                        Toast.makeText(
                            this@MainEntry,
                            "镜像布局：${DisplayUiText.mirrorSideModeLabel(finalMode)}",
                            Toast.LENGTH_SHORT,
                        ).show()
                        runtime.refresh(this@MainEntry)
                        refreshAllState(false)
                    }
                }.start()
            },
        )

        SmallTitle("边栏小组件与信息卡片", insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        Card {
            ArrowPreference(
                title = "打开副屏直控面板",
                summary = "在手机/平板屏幕上实时触控操作外接边栏与小组件",
                onClick = { launchOnDisplay0(ManifestComponents.SIDE_CONTROL) },
            )
            SectionLine()
            ArrowPreference(
                title = "边栏系统小组件槽位 1",
                summary = widgetSlot0Label ?: "未绑定 · 点击嵌入系统时钟/天气/音乐小组件",
                onClick = { openWidgetSlotSheet(0) },
            )
            SectionLine()
            ArrowPreference(
                title = "边栏系统小组件槽位 2",
                summary = widgetSlot1Label ?: "未绑定 · 点击嵌入第二个系统小组件",
                onClick = { openWidgetSlotSheet(1) },
            )
            SectionLine()
            ArrowPreference(
                title = "边栏信息卡片管理",
                summary = "已启用 ${mirrorPresets.size} 张（${mirrorPresets.take(3).joinToString("、") { DisplayUiText.mirrorPresetTitle(it) }}…）",
                onClick = { showPresetMgrSheet = true },
            )
            SectionLine()
            ArrowPreference(
                title = "编辑快捷桌面便签",
                summary = mirrorMemoPreview.ifBlank { "点击填写外接屏边栏待办或备忘" },
                onClick = { showMemoDialog = true },
            )
        }

        SmallTitle("副屏主题与鼠标手感", insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
        Card {
            val themeIdx = DisplayUiText.MIRROR_THEME_KEYS.indexOf(mirrorThemeId).coerceAtLeast(0)
            OverlayDropdownPreference(
                title = "副屏背景与文字主题",
                summary = "即时切换融合边栏配色风格",
                items = DisplayUiText.MIRROR_THEME_TITLES.toList(),
                selectedIndex = themeIdx,
                onSelectedIndexChange = { idx ->
                    val key = DisplayUiText.MIRROR_THEME_KEYS[idx]
                    if (key == "custom") {
                        showCustomColorDialog = true
                    } else {
                        mirror.setMirrorThemeId(this@MainEntry, key)
                        mirrorThemeId = key
                    }
                },
            )
            SectionLine()
            OverlayDropdownPreference(
                title = "副屏跨越鼠标灵敏度",
                summary = "调节外接鼠标滑入融合边栏时的移动速度",
                items = DisplayUiText.MIRROR_SPEED_LABELS.toList(),
                selectedIndex = mirrorSpeedIdx.coerceIn(0, DisplayUiText.MIRROR_SPEED_LABELS.lastIndex),
                onSelectedIndexChange = { idx ->
                    mirror.setMirrorCursorSpeedIdx(this@MainEntry, idx)
                    mirrorSpeedIdx = idx
                },
            )
        }
    }

    @Composable
    private fun AppRulesPage(contentPadding: PaddingValues) {
        var searchQuery by remember { mutableStateOf("") }
        val modeOptions = remember {
            listOf(
                "跟随系统默认",
                "强制横屏全屏",
                "竖屏居中兼容",
            )
        }

        if (!daemonStatus.connected) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Card(insideMargin = PaddingValues(18.dp)) {
                    Text(
                        text = "需先激活 ExtBridge 核心服务",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "分应用横屏/竖屏兼容规则由守护进程实时维护并在扩展屏启动时生效。",
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(14.dp))
                    TextButton(
                        text = "立即激活服务",
                        onClick = {
                            userSkippedActivation = false
                            openActivationSheet()
                        },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            return
        }

        val customCount = appRuleItems.count { it.mode > 0 }
        val filtered = remember(appRuleItems.toList(), searchQuery) {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) appRuleItems.toList()
            else appRuleItems.filter {
                it.label.lowercase(Locale.ROOT).contains(q) ||
                    it.pkg.lowercase(Locale.ROOT).contains(q)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ExtTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "搜索应用名称或包名（如：微信 / 夸克 / 红果）",
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = ExtVectorIcons.SearchLens,
                            contentDescription = null,
                            modifier = Modifier.padding(start = 12.dp).size(18.dp),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (appRulesLoading) "正在读取已安装应用…" else "共 ${appRuleItems.size} 款应用 · 已自定义 $customCount 款",
                        fontSize = 12.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    if (customCount > 0) {
                        TextButton(
                            text = "全部重置默认",
                            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            onClick = {
                                Thread {
                                    client.resetAllAppModes()
                                    runOnUiThread {
                                        for (i in appRuleItems.indices) {
                                            val old = appRuleItems[i]
                                            if (old.mode != 0) appRuleItems[i] = old.copy(mode = 0)
                                        }
                                        runtime.refresh(this@MainEntry)
                                        Toast.makeText(this@MainEntry, "已恢复全部应用为系统默认", Toast.LENGTH_SHORT).show()
                                    }
                                }.start()
                            },
                        )
                    }
                }
            }

            items(filtered, key = { it.pkg }) { item ->
                Card {
                    OverlayDropdownPreference(
                        title = item.label,
                        summary = item.pkg,
                        items = modeOptions,
                        selectedIndex = item.mode.coerceIn(0, 2),
                        startAction = if (item.icon != null) {
                            {
                                Image(
                                    bitmap = item.icon,
                                    contentDescription = item.label,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            }
                        } else null,
                        onSelectedIndexChange = { nextMode ->
                            if (nextMode != item.mode) {
                                val idx = appRuleItems.indexOfFirst { it.pkg == item.pkg }
                                if (idx >= 0) {
                                    appRuleItems[idx] = appRuleItems[idx].copy(mode = nextMode)
                                }
                                Thread {
                                    client.setAppMode(item.pkg, nextMode, true)
                                    runOnUiThread {
                                        runtime.refresh(this@MainEntry)
                                        Toast.makeText(
                                            this@MainEntry,
                                            "${item.label}：${DisplayUiText.appModeLabel(nextMode)}",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }.start()
                            }
                        },
                    )
                }
            }
        }
    }

    @Composable
    private fun SettingsPage(contentPadding: PaddingValues) {
        val grantedCount = listOf(notifGranted, overlayGranted, a11yGranted).count { it }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SmallTitle("界面外观", insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
            Card {
                OverlayDropdownPreference(
                    title = "主题外观模式",
                    summary = "切换 Xiaomi HyperOS 浅色或深色视觉风格",
                    items = ExtThemePrefs.THEME_LABELS,
                    selectedIndex = themeModeIdx,
                    onSelectedIndexChange = { idx ->
                        themeModeIdx = idx
                        deps.theme.apply(this@MainEntry).set(idx)
                    },
                )
            }

            SmallTitle("扩展桌面行为", insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
            Card {
                SwitchPreference(
                    title = "Dock 栏自动隐藏",
                    summary = "进入应用后闲置自动收起底部 Dock，鼠标移至底边唤醒",
                    checked = dockAutoHide,
                    onCheckedChange = { next ->
                        dockAutoHide = next
                        dock.set(this@MainEntry, next)
                    },
                )
                SectionLine()
                SwitchPreference(
                    title = "DeX 默认横屏大屏策略",
                    summary = "扩展桌面默认以平板横屏满幅窗口启动应用",
                    checked = daemonStatus.fullscreenPolicy == 1,
                    enabled = daemonStatus.connected,
                    onCheckedChange = { want ->
                        Thread {
                            client.setFullscreenPolicy(if (want) 1 else 0)
                            runOnUiThread {
                                runtime.refresh(this@MainEntry)
                                refreshAllState(false)
                            }
                        }.start()
                    },
                )
            }

            SmallTitle("守护进程与权限健康", insideMargin = PaddingValues(horizontal = 6.dp, vertical = 2.dp))
            Card {
                ArrowPreference(
                    title = "激活 / 重连核心守护进程",
                    summary = if (daemonStatus.connected) "当前在线 · 点击查看无线调试 / Shizuku / Root / ADB 引导" else "当前未连接 · 点击立即激活",
                    onClick = {
                        userSkippedActivation = false
                        openActivationSheet()
                    },
                )
                SectionLine()
                SwitchPreference(
                    title = "启动时自动尝试 Shizuku 激活",
                    summary = "检测到已授权的 Shizuku 服务时静默拉起守护进程",
                    checked = autoShizukuEnabled,
                    onCheckedChange = { next ->
                        autoShizukuEnabled = next
                        activation.setAutoShizukuEnabled(this@MainEntry, next)
                    },
                )
                SectionLine()
                SwitchPreference(
                    title = "启动时自动尝试 Root 激活",
                    summary = "已授 Root 权限的设备打开软件时静默拉起守护进程",
                    checked = autoRootEnabled,
                    onCheckedChange = { next ->
                        autoRootEnabled = next
                        activation.setAutoRootEnabled(this@MainEntry, next)
                    },
                )
                SectionLine()
                SwitchPreference(
                    title = "无线激活后自动关闭无线调试",
                    summary = "守护进程就绪后自动关闭系统无线调试开关以收敛攻击面",
                    checked = autoCloseWifiAdbEnabled,
                    onCheckedChange = { next ->
                        autoCloseWifiAdbEnabled = next
                        activation.setAutoCloseWifiAdbEnabled(this@MainEntry, next)
                    },
                )
                SectionLine()
                ArrowPreference(
                    title = "运行权限健康检查",
                    summary = if (grantedCount == 3) "通知、悬浮窗、无障碍 3/3 已全部就绪" else "已就绪 $grantedCount/3 项 · 点击补齐缺失权限",
                    onClick = { openPermDialog(isDevGate = false) },
                )
                SectionLine()
                ArrowPreference(
                    title = "允许受限设置（解锁灰色无障碍开关）",
                    summary = "前往系统应用详情页右上角菜单开启受限设置",
                    onClick = { openAppDetailsForRestricted(PERM_MODE_NONE) },
                )
                SectionLine()
                ArrowPreference(
                    title = "连接与渲染诊断详情",
                    summary = "查看物理/虚拟 Display ID、BBQ 管线与输入注入状态",
                    onClick = { showDiagSheet = true },
                )
            }

            Spacer(Modifier.height(4.dp))
            TextButton(
                text = "停止后台服务并退出 ExtBridge",
                onClick = {
                    Toast.makeText(this@MainEntry, "正在停止 ExtBridge 守护进程并退出…", Toast.LENGTH_SHORT).show()
                    deps.exit.exit(this@MainEntry)
                },
                colors = ButtonDefaults.textButtonColors(
                    color = HyperRed.copy(alpha = 0.14f),
                    textColor = HyperRed,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
                }
            }
        }
    }

    @Composable
    private fun SectionLine() {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(0.6.dp)
                .background(MiuixTheme.colorScheme.dividerLine),
        )
    }

    @Composable
    private fun AllOverlays() {
        DiagnosticsSheet(
            show = showDiagSheet,
            status = daemonStatus,
            onRebuild = {
                Thread { client.rebuild() }.start()
                Toast.makeText(this, "已发送渲染重建指令", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showDiagSheet = false },
        )

        ActivationSheet(
            show = showActivationSheet,
            initialTab = activationInitTab,
            hasSuHint = hasSuHint,
            autoRootEnabled = autoRootEnabled,
            onAutoRootChange = { next ->
                autoRootEnabled = next
                activation.setAutoRootEnabled(this, next)
            },
            shizukuAlive = shizukuAlive,
            shizukuGranted = shizukuGranted,
            shizukuInstalled = shizukuInstalled,
            shizukuRationale = shizukuRationale,
            shizukuSummary = shizukuSummary,
            autoShizukuEnabled = autoShizukuEnabled,
            onAutoShizukuChange = { next ->
                autoShizukuEnabled = next
                activation.setAutoShizukuEnabled(this, next)
            },
            mdnsHint = mdnsHint,
            pairHost = pairHost,
            onPairHostChange = {
                pairHost = it
                hostEdited = true
            },
            pairPort = pairPort,
            onPairPortChange = {
                pairPort = it
                pairPortEdited = true
            },
            pairCode = pairCode,
            onPairCodeChange = { pairCode = it },
            connPort = connPort,
            onConnPortChange = {
                connPort = it
                connPortEdited = true
            },
            actStatusText = actStatusText,
            actStatusColor = actStatusColor,
            working = actWorking,
            pcAdbCommand = remember { activation.buildPcAdbCommand() },
            onSelectWirelessTab = { startMdnsDiscovery() },
            onRefreshShizuku = { refreshShizukuUiState() },
            onRunOrAuthShizuku = { triggerShizukuAuthOrRun() },
            onOpenShizukuApp = {
                if (!shizuku.openAppOrWebsite(this)) {
                    Toast.makeText(this, "已打开 Shizuku 官方网站说明页", Toast.LENGTH_SHORT).show()
                }
            },
            onRunRoot = { triggerRootActivation() },
            onOpenDevOptions = { openDeveloperOptionsWithGate() },
            onSendPairNotif = {
                if (ensureNotifPermAndShowPairNotif()) {
                    Toast.makeText(this, "已发送配对通知，可在系统弹窗上方下拉直接输入配对码", Toast.LENGTH_LONG).show()
                }
            },
            onRunWirelessPair = { triggerWirelessPair() },
            onRunWirelessConnect = { triggerWirelessConnect() },
            onCopyAdbCmd = {
                val cmd = activation.buildPcAdbCommand()
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("extbridge_adb", cmd))
                Toast.makeText(this, "已复制 ADB 激活命令到剪贴板", Toast.LENGTH_SHORT).show()
            },
            onSkip = {
                userSkippedActivation = true
                showActivationSheet = false
                activation.stopDiscovery()
            },
        )

        PermissionChecklistDialog(
            show = showPermDialog,
            isDevGate = permDialogIsDevGate,
            notifOk = notifGranted,
            overlayOk = overlayGranted,
            a11yOk = a11yGranted,
            onGrantNotif = {
                requestNotifOrOpenSettings(if (permDialogIsDevGate) REQ_NOTIF_DEV_GATE else REQ_NOTIF_STARTUP)
            },
            onGrantOverlay = {
                openOverlayPermissionSettings(if (permDialogIsDevGate) PERM_MODE_DEV_GATE else PERM_MODE_STARTUP)
            },
            onGrantA11y = {
                openAccessibilitySettings(if (permDialogIsDevGate) PERM_MODE_DEV_GATE else PERM_MODE_STARTUP)
            },
            onOpenRestricted = {
                openAppDetailsForRestricted(if (permDialogIsDevGate) PERM_MODE_DEV_GATE else PERM_MODE_STARTUP)
            },
            onSkipOrContinue = {
                if (notifGranted && overlayGranted && a11yGranted) {
                    if (permDialogIsDevGate) completeDevGateAndLaunch() else completeStartupPerms(true)
                } else if (permDialogIsDevGate) {
                    pendingPermMode = PERM_MODE_NONE
                    showPermDialog = false
                    showDevGuideOrLaunchNow(forceDirect = true)
                } else {
                    completeStartupPerms(false)
                }
            },
        )

        DevOptionsGuideDialog(
            show = showDevGuideDialog,
            onConfirm = {
                showDevGuideDialog = false
                launchDeveloperOptionsNow()
            },
            onDismiss = { showDevGuideDialog = false },
        )

        CustomResolutionDialog(
            show = showCustomResDialog,
            initialW = selW,
            initialH = selH,
            onApply = { cw, ch ->
                selW = cw
                selH = ch
                selPhysModeId = -1
                if (client.getService() != null) {
                    applyChosenDexConfig()
                }
            },
            onDismiss = { showCustomResDialog = false },
        )

        EdidAndRefreshSheet(
            show = showEdidSheet,
            selectedFps = selFps,
            modesRaw = daemonStatus.modesRaw,
            selectedPhysModeId = selPhysModeId,
            onSelectFps = { fps ->
                selFps = fps
                selPhysModeId = -1
                if (client.getService() != null) {
                    applyChosenDexConfig()
                }
            },
            onSelectPhysMode = { modeId, pw, ph, pfps ->
                selPhysModeId = modeId
                val portrait = (selRot and 1) == 1
                selW = if (portrait) ph else pw
                selH = if (portrait) pw else ph
                selFps = pfps
                applyChosenDexConfig()
            },
            onDismiss = { showEdidSheet = false },
        )

        MirrorPresetManagerSheet(
            show = showPresetMgrSheet,
            slots = mirrorPresets.toList(),
            onUpdateSlots = { next ->
                mirror.setMirrorPresetSlots(this, next)
                mirrorPresets.clear()
                mirrorPresets.addAll(mirror.getMirrorPresetSlots(this))
            },
            onEditMemo = { showMemoDialog = true },
            onResetDefault = {
                mirror.setMirrorPresetSlots(this, null)
                mirrorPresets.clear()
                mirrorPresets.addAll(mirror.getMirrorPresetSlots(this))
                Toast.makeText(this, "已恢复默认 7 张边栏卡片", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showPresetMgrSheet = false },
        )

        MirrorMemoDialog(
            show = showMemoDialog,
            initialText = mirrorMemoPreview,
            onSave = { txt ->
                mirror.setMirrorMemoText(this, txt)
                mirrorMemoPreview = mirror.getMirrorMemoText(this)
                Toast.makeText(this, "便签内容已同步至外接边栏", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showMemoDialog = false },
        )

        CustomMirrorColorDialog(
            show = showCustomColorDialog,
            initialColorInt = mirror.getMirrorCustomBg(this),
            onApplyColor = { colorInt ->
                mirror.setMirrorCustomBg(this, colorInt)
                mirrorThemeId = "custom"
                Toast.makeText(this, "已应用自定义副屏颜色", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showCustomColorDialog = false },
        )

        MirrorWidgetSlotSheet(
            show = showWidgetSheet,
            slotIndex = activeWidgetSlot,
            boundWidgetLabel = if (activeWidgetSlot == 0) widgetSlot0Label else widgetSlot1Label,
            currentRatioIdx = if (activeWidgetSlot == 0) widgetSlot0Ratio else widgetSlot1Ratio,
            candidates = widgetCandidates.toList(),
            loading = widgetLoading,
            onChangeRatio = { rIdx ->
                mirror.setMirrorWidgetRatio(this, activeWidgetSlot, rIdx)
                syncLocalPrefsToState()
            },
            onClearWidget = {
                mirror.setMirrorWidgetId(this, activeWidgetSlot, -1)
                syncLocalPrefsToState()
                Toast.makeText(this, "已清除槽位 ${activeWidgetSlot + 1} 小组件", Toast.LENGTH_SHORT).show()
            },
            onPickCandidate = { info -> bindChosenMirrorWidget(activeWidgetSlot, info) },
            onDismiss = { showWidgetSheet = false },
        )
    }

    // --- Actions & Business Logic ---

    private fun launchOnDisplay0(component: String) {
        runCatching {
            val opts = ActivityOptions.makeBasic().setLaunchDisplayId(0)
            startActivity(Intent().setClassName(this, component), opts.toBundle())
        }.onFailure {
            startActivity(Intent().setClassName(this, component))
        }
    }

    private fun switchOutputMode(mode: Int) {
        Thread {
            val applied = client.setMirrorMode(mode)
            val m = if (applied >= 0) applied else mode
            runOnUiThread {
                Toast.makeText(this, "已切换为：${DisplayUiText.mirrorModeLabel(m)}", Toast.LENGTH_SHORT).show()
                runtime.refresh(this)
                refreshAllState(false)
            }
        }.start()
    }

    private fun applyChosenDexConfig() {
        suppressDaemonSyncUntilMs = android.os.SystemClock.uptimeMillis() + 2500L
        val w = selW
        val h = selH
        val dpi = selDpi
        val fps = selFps
        val physId = selPhysModeId
        val rot = selRot
        Thread {
            val res = client.applyConfigDetailed(w, h, dpi, fps, physId, rot, LegacyApplyRecord())
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (!res.ok) {
                    physNotice = ""
                    Toast.makeText(this, "应用失败：请先激活后台核心服务", Toast.LENGTH_SHORT).show()
                } else if (res.physResult == -1 && res.physW > 0) {
                    physNotice = "画布已切为 ${w}×${h}；显示器不支持 ${fps.roundToInt()}Hz，物理输出保持 ${res.physW}×${res.physH}@${res.physFps.roundToInt()}Hz。"
                    Toast.makeText(this, physNotice, Toast.LENGTH_LONG).show()
                } else if ((res.physResult == -2 || res.physResult == -3) && res.physW > 0) {
                    physNotice = "画布已切为 ${w}×${h}；系统固件锁定物理输出 ${res.physW}×${res.physH}@${res.physFps.roundToInt()}Hz，已自动硬件缩放铺满。"
                    Toast.makeText(this, physNotice, Toast.LENGTH_LONG).show()
                } else {
                    physNotice = ""
                    val physNote = if (res.physW > 0) " · 物理 ${res.physW}×${res.physH}@${res.physFps.roundToInt()}Hz" else ""
                    Toast.makeText(
                        this,
                        "已应用：${w}×${h} · ${DisplayUiText.rotationLabel(rot)} · ${dpi}dpi$physNote",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                runtime.refresh(this)
                refreshAllState(false)
            }
        }.start()
    }

    private fun applyMonitorRecommendedDefault() {
        val rec=deps.monitor.recommend(daemonStatus.modesRaw,lastPhysW,lastPhysH,lastPhysFps)
        selW=rec.width;selH=rec.height;selDpi=rec.dpi;selFps=rec.fps;selRot=rec.rotation;selPhysModeId=rec.modeId
        applyChosenDexConfig()
    }

    private fun openActivationSheet() {
        hostEdited = false
        pairPortEdited = false
        connPortEdited = false
        pairHost = activation.getLocalIpv4()
        hasSuHint = activation.hasSuBinaryHint()
        autoShizukuEnabled = activation.isAutoShizukuEnabled(this)
        autoRootEnabled = activation.isAutoRootEnabled(this)
        refreshShizukuUiState()
        activationInitTab = when {
            shizukuAlive || autoShizukuEnabled -> 1
            hasSuHint || autoRootEnabled -> 2
            shizukuInstalled -> 1
            else -> 0
        }
        actStatusText = ""
        showActivationSheet = true
        if (activationInitTab == 0) {
            startMdnsDiscovery()
        }
    }

    private fun triggerShizukuAuthOrRun() {
        if (actWorking) return
        refreshShizukuUiState()
        if (!shizukuAlive) {
            actStatusColor = HyperRed
            actStatusText = "未检测到运行中的 Shizuku 服务，请先启动 Shizuku。"
            return
        }
        if (shizuku.preV11()) {
            actStatusColor = HyperRed
            actStatusText = "当前 Shizuku 版本过低（需 v11 及以上）。"
            return
        }
        if (shizukuGranted) {
            triggerShizukuActivation()
        } else {
            pendingShizukuAutoRun = true
            actStatusColor = HyperBlue
            actStatusText = "请在弹出的 Shizuku 窗口中点击「允许」…"
            if (!shizuku.requestPermissionIfPossible()) {
                pendingShizukuAutoRun = false
                refreshShizukuUiState()
                actStatusColor = HyperRed
                actStatusText = "无法弹出授权请求，请点击「打开 Shizuku」手动开启 ExtBridge 开关。"
            }
        }
    }

    private fun triggerShizukuActivation() {
        if (actWorking) return
        actWorking = true
        actStatusColor = HyperBlue
        actStatusText = "正在通过 Shizuku 释放并启动 ExtBridge 守护进程…"
        activation.shizukuBootstrapAsync(this, true, object : ActivationFacadeService.ProgressListener {
            override fun onStep(message: String?) {
                actStatusColor = HyperBlue
                actStatusText = message ?: ""
            }

            override fun onResult(success: Boolean, message: String?) {
                actWorking = false
                actStatusColor = if (success) HyperGreen else HyperRed
                actStatusText = message ?: ""
                if (success) {
                    autoShizukuEnabled = true
                }
                refreshShizukuUiState()
                refreshAllState(syncFromDaemon = true)
            }
        })
    }

    private fun startMdnsDiscovery() {
        activation.startDiscovery(this) { ds ->
            if (ds == null) return@startDiscovery
            val pStr = if (ds.pairingPort > 0) "${ds.pairingHost}:${ds.pairingPort}" else "待开启配对窗"
            val cStr = if (ds.connectPort > 0) "${ds.connectHost}:${ds.connectPort}" else "待检测"
            mdnsHint = "mDNS 自动发现 · 配对 [$pStr] · 连接 [$cStr]"
            if (!hostEdited) {
                val bestHost = ds.pairingHost.ifBlank { ds.connectHost }
                if (bestHost.isNotBlank()) pairHost = bestHost
            }
            if (!pairPortEdited && ds.pairingPort > 0) {
                pairPort = ds.pairingPort.toString()
            }
            if (!connPortEdited && ds.connectPort > 0) {
                connPort = ds.connectPort.toString()
            }
        }
    }

    private fun triggerRootActivation() {
        if (actWorking) return
        actWorking = true
        actStatusColor = HyperBlue
        actStatusText = "正在请求 Root 权限并注册启动服务…"
        activation.rootBootstrapAsync(this, true, object : ActivationFacadeService.ProgressListener {
            override fun onStep(message: String?) {
                actStatusColor = HyperBlue
                actStatusText = message ?: ""
            }

            override fun onResult(success: Boolean, message: String?) {
                actWorking = false
                actStatusColor = if (success) HyperGreen else HyperRed
                actStatusText = message ?: ""
                if (success) {
                    autoRootEnabled = true
                }
                refreshAllState(syncFromDaemon = true)
            }
        })
    }

    private fun triggerWirelessPair() {
        if (actWorking) return
        val host = pairHost.trim()
        val pPort = pairPort.trim().toIntOrNull() ?: 0
        val code = pairCode.trim()
        val cPort = connPort.trim().toIntOrNull() ?: 0
        actWorking = true
        actStatusColor = HyperBlue
        actStatusText = "正在执行无线调试配对并启动守护进程…"
        activation.pairAndBootstrapAsync(this, host, pPort, code, host, cPort, object : ActivationFacadeService.ProgressListener {
            override fun onStep(message: String?) {
                actStatusColor = HyperBlue
                actStatusText = message ?: ""
            }

            override fun onResult(success: Boolean, message: String?) {
                actWorking = false
                actStatusColor = if (success) HyperGreen else HyperRed
                actStatusText = message ?: ""
                refreshAllState(syncFromDaemon = true)
            }
        })
    }

    private fun triggerWirelessConnect() {
        if (actWorking) return
        val host = pairHost.trim()
        val cPort = connPort.trim().toIntOrNull() ?: 0
        actWorking = true
        actStatusColor = HyperBlue
        actStatusText = "正在直连无线调试并启动守护进程…"
        activation.connectAndBootstrapAsync(this, host, cPort, object : ActivationFacadeService.ProgressListener {
            override fun onStep(message: String?) {
                actStatusColor = HyperBlue
                actStatusText = message ?: ""
            }

            override fun onResult(success: Boolean, message: String?) {
                actWorking = false
                actStatusColor = if (success) HyperGreen else HyperRed
                actStatusText = message ?: ""
                refreshAllState(syncFromDaemon = true)
            }
        })
    }

    // --- Widget Picker & Activity Result ---

    private fun openWidgetSlotSheet(slot: Int) {
        activeWidgetSlot = slot
        syncLocalPrefsToState()
        showWidgetSheet = true
        if (widgetCandidates.isEmpty() && !widgetLoading) {
            widgetLoading = true
            Thread {
                client.ensureAppWidgetPermission()
                val list=widgets.list(this).map { item ->
                    WidgetCandidateItem(info=item.info,title=item.title,subtitle=item.subtitle,iconBitmap=drawableToImageBitmap(item.icon,96))
                }
                runOnUiThread {
                    widgetCandidates.clear()
                    widgetCandidates.addAll(list)
                    widgetLoading = false
                }
            }.start()
        }
    }

    private fun bindChosenMirrorWidget(slot: Int, info: AppWidgetProviderInfo) {
        val allocation=widgets.allocate(this,info)
        val host=allocation.host
        val id=allocation.id
        val bound=allocation.bound
        if (bound) {
            finalizeOrConfigureWidget(slot, id, info, host)
        } else {
            widgetPending.record(slot,id)
            try {
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                }
                @Suppress("DEPRECATION")
                startActivityForResult(intent, REQ_BIND_APPWIDGET)
            } catch (_: Throwable) {
                widgets.delete(host,id)
                Toast.makeText(this, "系统小组件绑定失败（请先激活守护进程）", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun finalizeOrConfigureWidget(slot: Int, widgetId: Int, info: AppWidgetProviderInfo?, host: AppWidgetHost) {
        val optional=Build.VERSION.SDK_INT>=28&&info!=null&&((info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL)!=0)
        val needConf=widgets.needsConfigure(info?.configure!=null,optional)
        if (needConf) {
            widgetPending.record(slot,widgetId)
            try {
                host.startAppWidgetConfigureActivityForResult(this, widgetId, 0, REQ_CONF_APPWIDGET, null)
                return
            } catch (_: Throwable) {}
        }
        mirror.setMirrorWidgetId(this, slot, widgetId)
        syncLocalPrefsToState()
        Toast.makeText(this, "已绑定至边栏槽位 ${slot + 1}", Toast.LENGTH_SHORT).show()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_BIND_APPWIDGET && widgetPending.active()) {
            val pending=widgetPending.take()
            val wid=pending.id
            val slot=pending.slot
            val host = widgets.host(this)
            if (resultCode == RESULT_OK && wid > 0) {
                val info = widgets.info(this,wid)
                finalizeOrConfigureWidget(slot, wid, info, host)
            } else if (wid > 0) {
                widgets.delete(host,wid)
            }
        } else if (requestCode == REQ_CONF_APPWIDGET && widgetPending.active()) {
            val pending=widgetPending.take()
            val wid=pending.id
            val slot=pending.slot
            if (resultCode == RESULT_OK && wid > 0) {
                mirror.setMirrorWidgetId(this, slot, wid)
                syncLocalPrefsToState()
            } else if (wid > 0) {
                widgets.delete(widgets.host(this),wid)
            }
        }
    }

    // --- Per-App Display Rules Loader ---

    private fun loadAppRulesAsync() {
        appRulesLoading=true
        Thread {
            val sorted=deps.rules.list(this).map { AppRuleEntry(pkg=it.pkg,label=it.label,icon=drawableToImageBitmap(it.icon,88),mode=it.mode) }
            runOnUiThread {
                appRuleItems.clear();appRuleItems.addAll(sorted);appRulesLoading=false;appRulesLoadedOnce=true
            }
        }.start()
    }

    private fun drawableToImageBitmap(d: Drawable?, maxPx: Int): ImageBitmap? {
        if (d == null) return null
        return runCatching {
            val w = d.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
            val h = d.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, w, h)
            d.draw(canvas)
            bmp.asImageBitmap()
        }.getOrNull()
    }

    // --- Permissions & Developer Options Gate ---

    private fun checkNotifPerm(): Boolean = onboarding.notif(this)
    private fun checkA11yPerm(): Boolean = onboarding.a11y(this)
    private fun hasAllCorePerms(): Boolean = onboarding.all(this)

    private fun openPermDialog(isDevGate: Boolean) {
        notifGranted = checkNotifPerm()
        overlayGranted = onboarding.overlay(this)
        a11yGranted = checkA11yPerm()
        pendingPermMode = if (isDevGate) PERM_MODE_DEV_GATE else PERM_MODE_STARTUP
        permDialogIsDevGate = isDevGate
        showPermDialog = true
    }

    private fun startFirstLaunchPermissions() {
        if (isFinishing) return
        if(onboarding.firstNotifPrompt(this)){
            requestNotifOrOpenSettings(REQ_NOTIF_STARTUP)
            return
        }
        finishOrPromptStartupPerms()
    }

    private fun finishOrPromptStartupPerms() {
        if (isFinishing) return
        if (hasAllCorePerms()) {
            completeStartupPerms(true)
        } else {
            openPermDialog(isDevGate = false)
        }
    }

    private fun completeStartupPerms(allGranted: Boolean) {
        startupPermInProgress = false
        pendingPermMode = PERM_MODE_NONE
        onboarding.completeStartup(this)
        showPermDialog = false
        if (allGranted) {
            runtime.refresh(this)
            Toast.makeText(this, "所需运行权限已全部就绪", Toast.LENGTH_SHORT).show()
        }
        refreshAllState(false)
        handler.removeCallbacks(autoPromptCheck)
        handler.postDelayed(autoPromptCheck, 200L)
    }

    private fun ensureNotifPermAndShowPairNotif(): Boolean {
        if (!checkNotifPerm()) {
            requestNotifOrOpenSettings(REQ_NOTIF_DEV_GATE)
            return false
        }
        activation.showPairingNotification(this, null)
        return true
    }

    private fun startSystemSettingsOnDisplay0(intent: Intent) {
        val opts = ActivityOptions.makeBasic().setLaunchDisplayId(0)
        startActivity(intent, opts.toBundle())
    }

    private fun requestNotifOrOpenSettings(reqCode: Int) {
        pendingPermMode = if (reqCode == REQ_NOTIF_DEV_GATE) PERM_MODE_DEV_GATE else PERM_MODE_STARTUP
        if(onboarding.requestNotifPopup(this)){
            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"),reqCode)
            return
        }
        waitingSettingsReturn = true
        Toast.makeText(this, "请在系统设置中开启通知权限后返回", Toast.LENGTH_LONG).show()
        runCatching {
            startSystemSettingsOnDisplay0(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
        }.onFailure {
            runCatching {
                startSystemSettingsOnDisplay0(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
                )
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        @Suppress("DEPRECATION")
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        runtime.refresh(this)
        refreshAllState(false)
        if (requestCode == REQ_NOTIF_STARTUP) {
            finishOrPromptStartupPerms()
        } else if (requestCode == REQ_NOTIF_DEV_GATE) {
            if (hasAllCorePerms()) {
                completeDevGateAndLaunch()
            } else {
                openPermDialog(isDevGate = true)
            }
        }
    }

    private fun openSettingsWithPermReturn(mode: Int, toastMsg: String, primaryIntent: Intent) {
        if (mode != PERM_MODE_NONE) {
            pendingPermMode = mode
            waitingSettingsReturn = true
        }
        Toast.makeText(this, toastMsg, Toast.LENGTH_LONG).show()
        runCatching { startSystemSettingsOnDisplay0(primaryIntent) }.onFailure {
            runCatching {
                startSystemSettingsOnDisplay0(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
                )
            }
        }
    }

    private fun openOverlayPermissionSettings(mode: Int) {
        openSettingsWithPermReturn(
            mode,
            "请开启「显示在其他应用上层 / 悬浮窗」权限后返回",
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
        )
    }

    private fun openAccessibilitySettings(mode: Int) {
        openSettingsWithPermReturn(
            mode,
            "请在「无障碍 → 已下载的应用」开启「ExtBridge 平板辅助手势」后返回",
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
        )
    }

    private fun openAppDetailsForRestricted(mode: Int) {
        openSettingsWithPermReturn(
            mode,
            "请点击应用详情右上角菜单「允许受限设置」后再开启无障碍",
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
        )
    }

    private fun openDeveloperOptionsWithGate() {
        if (!hasAllCorePerms()) {
            openPermDialog(isDevGate = true)
            return
        }
        showDevGuideOrLaunchNow(forceDirect = false)
    }

    private fun completeDevGateAndLaunch() {
        pendingPermMode = PERM_MODE_NONE
        showPermDialog = false
        Toast.makeText(this, "权限已齐备，正在发送无线配对通知", Toast.LENGTH_SHORT).show()
        showDevGuideOrLaunchNow(forceDirect = false)
    }

    private fun showDevGuideOrLaunchNow(forceDirect: Boolean) {
        if(onboarding.showDevGuide(this,forceDirect)) {
            showDevGuideDialog = true
            return
        }
        launchDeveloperOptionsNow()
    }

    private fun launchDeveloperOptionsNow() {
        activation.showPairingNotification(this, null)
        runCatching {
            startSystemSettingsOnDisplay0(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        }.onFailure {
            runCatching { startSystemSettingsOnDisplay0(Intent(Settings.ACTION_SETTINGS)) }
        }
    }
}
