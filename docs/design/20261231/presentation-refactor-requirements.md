# ExtBridge｜Presentation 外屏识别与四层完整重构需求设计（送审稿）

- 日期：2026-12-31（UTC+8）；负责人：子龙，需求与架构设计。
- 状态：**待所有者评审；尚未开发、编译、安装、部署或实机验证。**
- 目标仓库：`sky0458/ExtBridge`（上游 fork `duppjuzo/ExtBridge`）。
- 当前基线：`main@ee4eca4b793311d1f41e10fb0c38b0ba3155e369`，源码版本 `3.5.6` / versionCode 29。
- 参考项目：`sky0458/oppo-pad-mini/main@17c43667a5b1abd79f2ca4033b07543d73566345`，以该仓实际 [AGENTS.md][rules] 和源码调用关系为规范；不复制它的 VNC/RDP、编解码、GPU 或 Rust Native 技术栈。

## 0. 结论、评审导航

**推荐方案：**从 display registry（显示器发现/分类/身份）切入，建立主动 `DisplayListener` 生命周期与唯一活动输出会话，再按 oppo-pad-mini 的 Controller → Service → Domain → Repo 规则逐步拆分现有 Shell daemon 和 Helper；同时保留所有 v3.5.6 已有可用功能。继续一份安装 APK 内含一份 `app_process` dex JAR，不引入新远程进程、协议或强制 root。

核心发现：

1. 当前 daemon 只取 `getDisplays()` 中反射 `getType()==2` 的首个对象，不能把 `DISPLAY_CATEGORY_PRESENTATION` 类型的外部逻辑屏/无线屏/第三方 virtual screen 都识别出来。新实现必须枚举 **两种视角**：系统可见显示，以及 Presentation 候选；按身份和来源去除自有 VD、主屏和当前 Activity 所在屏，确定能力与选择规则。
2. **不要简单改成取第一个 Presentation。**ExtBridge 创建的 DeX VD 和侧栏 VD 本身可能被系统列为 Presentation 候选。若误把自己的 VD 当输出，可能递归创建、丢失真实外屏/污染输入和亮度状态。这是必须先封住的回归。
3. Presentation 可显示本 App 的内容 **不等于** 有权接管物理屏、任意启动第三方活动或跨屏注入。项目将“发现/可选择”“本 App Presentation 窗口成功”“旧 privileged DeX/镜像接管成功”“输入可用”等分开。Presentation-only 屏先提供真实窗口输出与状态，现有接管路径仅对实测可用能力开放，不能用无画面成功代替用户体验。
4. 现有两个巨型类 `ExtBridge.java`（约 6,424 行）和 `BridgeService.java`（约 6,845 行）混合显示、输入、窗口、状态、配对、任务、配置等；重构必须按职责和线程所有权拆开，不是仅分文件或引入全局总控。
5. Fork 不是官方 APK。上游文档要求独立包名/签名身份；现 daemon 还内置官方包名和证书校验，单改版本或 APK 签名就会导致激活失败。必须设计**一致且严格的 fork 身份**，不弱化信任检查。

优先审阅 §3（需求）与 §4（Presentation 能力边界）、§5（目录/依赖）、§6（状态/线程/输入）、§9（实施阶段）、§10（验收矩阵）、§11（决策清单）。本文使用「旧」表示从固定源码证实，「目标」表示待批准的实现方案，「需实机」表示无法静态断言的硬件/ROM 能力。所有链接均固定仓库 SHA；Android 官方参考是规范依据，不等于本项目所在设备实际支持。

## 1. 来源、工作边界与目标用户

### 1.1 证据范围

通过授权 GitHub 读取两仓默认分支及目录树，ExtBridge 仅一条可见 main，81 个 blob；参考项目 717 个 blob，main 含 Java app、native、JVM/Robolectric、真实设备验收和 CI。读取 ExtBridge 源码/构建/声明/用户文档的 39 个文本文件以及参考项目聚焦分层、外屏、会话、测试及工具链的文件。当前 ExtBridge 目录未见测试源码或 AGENTS.md；不能因此推断上游没有任何历史实机验证，README 图示仅作产品证据。

| 项目 | 固定证据 | 对本项目的用途 |
|---|---|---|
|ExtBridge|[README][readme]、[用户指南][userguide]、[v3.5.6说明][release]、[CHANGELOG][changelog]、[manifest][manifest]、[构建][gradle]|既有功能与可观察接口保留，源码优先于宣传。|
|oppo-pad-mini|[AGENTS][rules]、[Application][ref-app]、[ViewerActivity][ref-view]、[ExternalPresentation][ref-window]、[SessionOutputState][ref-state]、[架构门禁][ref-archtest]|分层、单状态所有者、成熟窗口生命周期/输出代际和验证方法。|
|Android|[DisplayManager Presentation 分类][android-display]、[Display.FLAG_PRESENTATION][android-flags]、[DisplayListener][android-listen]、[Presentation][android-presentation]、[VirtualDisplay][android-vd]、[活动启动约束][android-launch]、[窗口上下文][android-context]、[非 SDK 接口][android-hidden]|公开 SDK 概念、平台约束和错误路径；不能以平台 API 存在推断 OEM 接管可行。|

ExtBridge 构建当前 :helper 一个 Gradle Android 应用，`helper/src` 定制 sourceSets，AGP 9.4.1 / Kotlin Compose 插件 2.4.20、工具链 21、编译 SDK 37（配置 minor0）、target35、min30、arm64-v8a；`build_v3.ps1` 单独用 javac --release11、D8 min30 从 daemon Java 生成 dex JAR，再打入 Helper assets，当前直接编译一个 ExtBridge.java。[根构建][rootbuild]、[模块配置][settings]、[脚本][build]、[依赖][gradle]。**这是仓库声明而非本次验证的工具链已成功下载/运行。**oppo-pad-mini 使用 Java17/Gradle8.9/SDK35/min26（见 [AGENTS][rules] 与 [build.gradle][ref-gradle]）；只借鉴结构和测试，ExtBridge 不擅自降 SDK、换语言、切 UI 框架或加 native 内核。

### 1.2 场景

- OPPO Pad Mini/其他 Android 平板通过实际的 USB-C、无线投屏或系统暴露的其他 Presentation 输出进行独立外屏使用。**用户尚未提供该屏真实 dumpsys、类型/flags、OEM/OS、接入方式；不假设 OPPO 支持 Type-C DP Alt Mode 或该 Presentation 来自物理线缆。**测试必须记录。
- 在保留上游 Xiaomi/REDMI HyperOS 等已有 USB-C 扩展/增强镜像场景的同时，新增能在公开分类中发现的非 TYPE_EXTERNAL 屏幕，提供可诊断的真实输出选择，减少盲目接管。
- 设备有一个或多个外屏，用户可确定目标、切换/拔插、配置布局，用主屏触摸板/本地键鼠控制明确的目标。保持原本可用的桌面、分屏、镜像边栏和权限引导。
- 系统主屏必须始终能恢复交互；没有授权/能力时明确告知，不误注入主屏、不隐藏真实状态、不自动放宽权限。

### 1.3 范围与非目标

本轮只设计。开发目标包括完整逻辑重构、Presentation 检测及真实输出、双屏/多候选管理、安全降级、已有功能回归、独立 fork 安装/配对身份、文档/测试。默认 P0 同时只绑定**一个活动外部输出**，可识别、列表与手动切换多个目标；多屏同时独立桌面、多光标/多任务/多 Session 为后续单独评审，不承诺。

不做：绕过系统签名/权限限制、破解 DRM/受保护画面、未授权截屏/注入、强制支持所有连接协议、把普通 Presentation 宣称为全系统 DeX、擅自驱动主屏或改全局设置、复制 OPPO VNC/RDP/网络/硬编/Native 性能层、开新公开服务/远程控制接口、强行 Root、自动发布/安装。功能不删，无法在某类屏运行的功能要明确不可用并安全退出，不假模拟成功。

## 2. 候选代码的真实功能与问题清单

### 2.1 原架构及运行链

Helper (APK, Android component root) 通过无线调试配对、本机 Shizuku/Sui、电脑 ADB 或用户已有 Root（必须降到 shell UID）启 daemon；脚本将 APK asset JAR 安全校验、替换、运行；daemon 通过受校验的 Provider/Binder（及受限广播/socket 快速通知）与 APK 联络。两个进程各自观察 Android，Helper 的 UI/Overlay/Touchpad 不直接拥有 Shell server display 资源。旧代码见 [启动脚本][startup]、[AdbBootstrap][adb-jar]、[Shizuku][shizuku]、[证书/UID][verify]、[Provider][provider]、[Receiver][receiver]、[Binder][ipc]。

| 源组件/位置 | 已有责任 | 重构时的切口 |
|---|---|---|
|bridge ExtBridge.java|反射系统服务；轮询外屏、创建/释放 VD、SurfaceControl/BLAST 投影与镜像；物理/逻辑分辨率；发输入、任务/分屏、应用兼容、主屏亮度；配置/安全/IPC。大量 static volatile、多个锁/线程。|保留入口 FQCN 以兼容脚本，拆 Controller、Service、Domain、Repo manager/database；以单会话 reducer 和资源 owner 替代巨型静态类。|
|BridgeService.java|FGS 生命周期、显示监听、poll status、任务和系统遥测；Dock、游标、分屏、控制面板、侧栏/卡片/AppWidget、黑屏罩、边缘鼠标捕获，WindowManager context 与线程。|Android Service 构件是 controller，不等于业务 Service；UI 按独立 feature/view 组件和窗口 owner 拆。|
|MainActivity.kt / UI|Compose+Miuix 控制台、主题、分辨率、激活、分应用规则、挂件配置；刷新线程读多个全局状态。|Controller render immutable UiState/commands，保持界面与权限引导，避免新全局状态、业务跨 controller。|
|LauncherActivity / StageTransitionView|外屏启动器、应用列表/检索、进入任务/分屏、快照过渡、Dock host。|可重用 UI 组件；任务/窗口操作经业务 service，动画资源有 generation/关闭。|
|TouchpadActivity、SideControlActivity、SideMouseCaptureActivity、NavAssistService|触摸板/键盘、主屏侧栏直控、镜像鼠标捕获、系统无障碍窗口。|各独立 controller，仅用户明确控制、授权、焦点/会话有效时转发，不让工具间互相发业务命令。|
|BridgeClient.java|手写 Parcel 调用、状态/任务/主题/预设种类及 binder 重连；静态客户端多调用者。|wire codec、trusted transport 放 repo/manager，值类型入 common，use case 放 service/domain；旧接口 adapter。|
|AdbBootstrap、AdbPairingReceiver、ShizukuBootstrap、ControlReceiver、BridgeProvider|四模式激活、mDNS配对、通知、验证 JAR/身份、同步和广播；进程消息入口。|Android入口保留身份校验、授权身份与超时；拆 Activation service/domain 和 manager；重构不降低校验。|

源：[daemon fields][daemon-fields]、[Helper 状态合并][svc-state]、[主页面][main]、[启动器][launcher]、[输入][tap]、[侧栏控制][side]、[动画][stage]、[a11y][assist]、[客户端][client]。

### 2.2 当前外屏的具体运行

- 旧 `run()` 约每 1500ms `tick()`；`findExternalDisplay()` 取第一个反射 display type 2，异常返回 -1；没有 public Presentation 列表、候选消歧、使用者选屏或生命周期代际。`tick()` 查不到对象即 cleanup；发现/尺寸变化、force rebuild、模式切换按单全局 extId 重新附着；尺寸/FPS 变化推 Helper，并周期 reassert/输入检查。[发现][find]、[状态决策][tick]。
- DeX `attachDisplay(extId)` 会再次调用 find（可能选到另一个屏），从 supported modes 计算较优宽度/高刷；读取和尝试切换物理 mode；生成根层/背景/缩放层、BLAST Surface 或 fallback SurfaceTexture/mirror、VD，得到 vdId/uniqueId，向 WindowManager 请求旧接管，映射输入，启动 Launcher 并同步状态。旧 DeX flags 中含 Presentation 位；侧栏候选 flags 源注释明确含 PRESENTATION。自有 VD 都不是用户外屏。`reassert()` 调用反射 `replaceContent` 一类系统能力且失败可能被忽略。[旧选择/创建][attach]、[侧栏 VD][mirror-side]、[投影/重申][transform]。
- 镜像 `attachMirrorDisplay` 读取 Display 0 镜像；缺少 mirror API 时真实系统原镜像 fallback，sideVdId=-1。增强镜像使用原主屏裁剪矩形、可选侧栏 VD，以及边缘鼠标和 Widget；不能用侧栏 VD 未成功但 renderMode=某默认名当视觉成功。[镜像][mirror]、[几何][geometry]、[监听][mirror-listener]。
- daemon 的镜像 DisplayListener 只处理主屏 0 changed，add/remove 空；真正外屏变化靠轮询。Helper listener add 触发 poll、remove 根据 ext/vd/side ID 或 `getDisplays().length<=1` 清窗口和亮度，changed 空；窗口挂到 daemon 回报 vdId 或 sideVdId 的 `createDisplayContext`，分别走 accessibility overlay 或 application overlay，不负责接管物理屏。[Helper listener][svc-life]、[DeX 窗口][svc-windows]、[侧栏][svc-sidebar]。`BridgeService` poll 有 seq last-wins，但 `MainActivity.refreshAllState` 各启动线程并直接写 UI；两个进程多权威/旧结果风险。
- `BridgeClient.Status.connected=true` 现在代表 code15 Binder transaction 成功，**并不是外屏显示成功**。字段 extId、vdId、sideVdId、phys/virt 尺寸/FPS、inputToExt、光标、mirror/fullscreen/split、几何等全局一份；无 `displayList/epoch/generation/capability/statusReason`。`getStatus` 捕获异常且可能返回半旧默认字段；必须在新 DTO 里区分 transport、catalog、binding、render、input 事实。[client status][client-status]、[daemon parcel][ipc-status]。

### 2.3 既有功能保留矩阵（完整重构而非功能缩水）

| 功能簇 | 原始行为/证据 | 目标不变量 |
|---|---|---|
|F01 激活与权限|四路激活、进程绑定/重连、通知/本地 socket、Provider/广播／严格证书+UID、Root 可选但降 shell。[main-activation] [adb] [pair] [shizuku] [verify]|不能依赖官方签名的 fork “假激活”；所有 route 保持用户授权、失效与停止行为。|
|F02 外屏发现/选择（新增）|只 type2 首屏与轮询。[find] [tick]|合并 Public Presentation+经验证物理候选，排自有与本地屏；多屏列表、显式选中及稳定 hotplug。|
|F03 DeX 扩展桌面|VD/BLAST/MIRROR、渲染宽高 DPI FPS、0/90/180/270、EDID mode 尝试、主屏独立。[attach] [physical-mode]|旧支持设备有画面，实际 physical vs virtual 区别；Presentation-only 无法接管时降级明确。|
|F04 增强镜像|原镜像与0–3侧栏布局，比例与裁剪、主题/14卡/Widget/遥测；原系统镜像 fallback。[mirror] [geometry] [client-side] [svc-sidebar] [svc-prefs]|保留旧 ID/主题/布局/交互；明确 side 不可用则安全 stock，不改变主屏或伪造镜像。|
|F05 桌面/Dock/任务与分屏|启动器、任务、Dock auto-hide、系统快捷面板、分屏上下/左右、25%–75%比例、切换、单应用模式、兼容全屏恢复、快照动画。[launcher-app] [svc-dock] [svc-split] [split] [stage]|有效任务在当前输出；失败保留状态；不擅改其他 app/任务；无法权限的按钮明确不可用。|
|F06 输入|外接物理键鼠关联到 VD、触摸板点击/滚动/拖锁/键盘/文本/粘贴；主屏镜像区与侧栏按区域映射、边缘捕获。[input] [keys] [mouse] [map] [tap-gestures] [side] [capture]|本地普通输入不做全局注入；有效 session/route 才发，抬键/拖拽释放；禁止错误目标。|
|F07 系统和主屏保护|权限及遮罩、黑屏/最低亮度、双击回退、拔插/停止恢复，备份；音量/媒体/系统快捷控制。[svc-blackout] [dim] [cleanup]|确证旧设置才改、恢复失效要报；未经用户操作不得黑屏/改系统；不信无授权失败。|
|F08 设置和诊断|extbridge.conf、extbridge_apps.conf、ext_prefs、配对数据、诊断和日志、版本及主题。[config] [svc-prefs] [client-config]|兼容已有字段/默认，原镜像不作为启动持久默认；迁移可重放/可回退；最小权限日志。|
|F09 屏幕/会话生命周期|单 sExtId、sVdId 等，poll/seq、退出清理和 binder death。[cleanup] [svc-life] [client]|状态机单 owner + generation、会话释放还原、错误/撤权/并发明确，主屏永远有退出控制。|
|F10 完整结构/构建安全|helper Gradle、shell jar 脚本、硬编码官方 cert/包名、签名/CI。[build] [sign] [readme-fork] [ci]|四层可强制验证，构建同一对 APK/JAR，独立 fork 身份与并存，不混旧官方运行时。|

本表 F01–F10 是待实现/回归大簇；下文逐项可执行需求、规则和验收，不意味着候选源码在任何设备均通过。



## 3. 用户需求与行为验收（Feature 规格）

默认交互：先选择/连接目标，再由系统能力决定可用模式。UI 首次运行可不激活 daemon 就列出 Helper public Presentation 候选；旧物理 type2 在授权 daemon 可读时补入清单。已激活且仅一个可信旧物理目标时允许保留旧自动接入习惯；首次新的 Presentation-only/多个候选必须选择并显示名称、逻辑 ID（当前连接有效）、尺寸、能力和错误原因。没有目标时显示“已启用服务，等待屏幕”，而非把 Binder 在线当输出在线。用户可始终从主屏控制台停止并恢复。

### F01 激活与进程连接

| ID | 需求 | 验收 |
|---|---|---|
|F01.1|保留本机无线调试（mDNS 发现、配对码通知、连接）、Shizuku/Sui（权限/服务活跃）、电脑 ADB、已有 Root 自愿且严格降 shell 四种旧方式，不增加必装 root。|各模式的启动/用户取消/超时/密钥不配/daemon死亡可观测；用户不配对时普通 Presentation 模式仍可在授权公开屏显示本 App 内容。|
|F01.2|配对状态（IDLE、DISCOVERING、AWAITING_CODE、PAIRING、STARTING、VERIFYING、CONNECTED、FAILED、CANCELLED）与输出状态独立；旧 UI 不重复弹配对码；手动停止 fence 掉旧回调。|两次并发激活只产生一次 owned daemon；提交错误/超时/新尝试不会使旧会话显示已连；重启校验旧凭据仍真实有效。|
|F01.3|Binder 握手/版本、进程死亡、断线后以受验证身份重连，检查 JAR 与 APK 确实是一对；分开普通 app 模式和 shell 模式的授权。|旧 v1 client/server fixture、签名错/UID错/descriptor错、意外死后输入恢复而非转向 Display0；接口版本不兼容提示升级/停止。|

主要依赖：`ActivationService`、`ConnectionSessionService`（Helper）、daemon trusted ingress、`ActivationRepository` 内的 ADB/Shizuku/用户显式授权实现。具体 Android 权限不得在 service/domain 中直接访问。

### F02 候选发现、选择与变化（本轮核心）

| ID | 需求 | 验收 |
|---|---|---|
|F02.1|Helper 注册 DisplayListener（add/changed/remove）并在注册后完整枚举 `getDisplays()` 和公共 `getDisplays(DISPLAY_CATEGORY_PRESENTATION)`，daemon 有权运行时提供自己的可见集合与受守卫 `getType` 证据；分开记录 availableByApp/Daemon。|无需 daemon，虚拟/无线/可见 presentation-only 显示器进入列表且能选；旧 type2 即使不在公开 category 仍可由 daemon 有依据报告；反射失败不阻止公共方式。|
|F02.2|显式 owned VD registry（DeX/Side/test/内部输出），创建与释放使用 barrier/代际；在 app、daemon 的目录快照中都排除；主屏/default、当前 UI 所在席位、失效/权限不可见/禁止类别不可作为接管目标。|启动/重建时生成的带 PRESENTATION 自有 VD 从未显示为新外屏，不递归；第三方真实 presentation virtual 不因 virtual 字样被过滤；不误选现有主屏。|
|F02.3|每个候选展现逻辑 id、display name、可观察 dimensions/density/rotation/refresh/state、Presentation flag/category、visibility、乐观或已证实 capability、原因；不得猜测连接 transport、EDID、面板真实性。|0/1/2+候选、同名同型号、id变化、隐藏/私有屏、OFF/UNKNOWN 情况；多候选不会静默抢另一个；状态更新不丢当前选中项。|
|F02.4|用户选择目标，可信旧物理唯一时可兼容自动选；两屏或非旧类首次提示确认。可保存用户“上次偏好”（非直接保存 ID/名称盲选），epoch 内 id + generation 标识设备实例。|选 A 接 B，不自动切；拔A 保留 B 候选、恢复主屏等用户选择；同 ID 重新连接视作新 instance，不恢复旧事件或敏感设置；同名不误合并。|
|F02.5|事件串行合并＋复扫；listener 注册/注销严格成对，start/resume/reconnect 强制复扫。旧 1500ms poll 作为兼容 watchdog 而非唯一发现；只有事件可证明的状态才发布。|先注册再快照无竞态；add-change-remove/add、快速插拔/睡眠/旋转；旧 copy 不覆盖新目录，停止后不重新 attach。|
|F02.6|对所选目标提供真实可视 `Presentation` 基础输出：独立 app 内容/测试卡与控制面板（名称/屏幕几何、可确认显示测试、退出）；用选中 Display 的 context 渲染，主屏控制保留。|真实可见的外部 virtual/presentation-only 屏看到选中屏专属标记而不是主屏镜像；A/B分别选屏，WindowManager 拒绝时不宣称成功、不夺走旧工作屏。|

### F03 DeX 扩展、分辨率与输出策略

- F03.1：旧类可继续现有独立虚拟桌面、后台任务及 launcher；选中目标相同实例、经验证具备现有 privileged attach 时，使用 `LegacyProjectionBackend`。所有外屏操作以 explicit target handle 为输入，不在中途重新寻找第一个 display；旧的渲染 fallback 只在该会话能力允许且真实输出验证后可用。
- F03.2：配置 model 分开 `requestedVirtualConfig`（宽、高、DPI、目标 FPS、0/90/180/270）、`observedLogicalMetrics`、`observedSinkMode`（如系统报告 mode），另 `requestedSinkMode` 和结果。保留候选尺寸合法 max(long edge):640..7680、short:480..4320、dpi80..640；旧 clampFps 对非有限值或小于15Hz回退，最高360Hz（见 [config]）及可配置安全预算，不宣称外部 OSD 与渲染等分辨率；物理档位不上报“切换成功”除非重新读回证实。
- F03.3：对于 Presentation-only，用户看到 `Presentation 基础输出`，不是“DeX 已运行”；可以展示本 App 功能/安全的外屏桌面式面板。若目标允许 Activity launch，经明确用户选择与 `isActivityStartAllowedOnDisplay` 等实际支持，作为可独立评审的附加能力；不把普通 Activity/Presentation 等价于任意第三方应用、DeX VD、完整剪裁/系统输入。
- F03.4：轮转/分辨率变化由同一 session 控制，只有真正需要重建才 new VD；新请求确认→旧资源有序释放→新结果发布，失败保留旧有效窗口或安全回主屏（旧与新 backend 无法同时安全存在时不盲建两份）。没有受确认权限/能力不得接管非旧类别或占用已有第三方窗口。

验收：旧已支持 type2 fixture（含已有 DeX 和 21:9/旋转选择），首次 Presentation-only 实机仅基础模式；纵横变化、物理 mode 被 OEM 锁定/反射异常、创建 VD 失败、reassert失败、快速切模式均检查真实画面与状态；没有匹配物理模式的显示设备仍可用它本来支持的窗口，不重试强制物理档位。

### F04 镜像、边栏与主题/组件

- F04.1：保持旧 “native stock / enhanced mirror” 区分；源代码 `mirrorSideMode 0=纯黑居中,1=主画面靠左/上（右/下宽栏）,2=靠右/下（左/上宽栏）,3=居中双边栏`（见 [client-side][client-side] [geometry][geometry]；README 对1/2表述与实际常量相反，以实测旧数值/布局为准，保留用户存储值）。无合适边带、无授权侧栏或捕捉失败，明确 original system mirror/side unavailable，不用一张自画的截图冒充镜像。
- F04.2：保留 14 预设卡、主题/自定义色、备忘/番茄钟、Widget host ID、比例设置、控制台调节及侧控页面；组件层只负责渲染，数据 model 通过 Telemetry/Widget service；用户撤权、AppWidget 不可绑定、无音频/媒体/日历数据时正常空态，不泄露隐私。
- F04.3：旧镜像以实际 D0 可见区域、外输出尺寸按 fit scale、裁剪/居中或对齐，输入区域同使用 `MirrorViewport`；wing 触摸、鼠标、占比、侧边卡仍有效。没有系统合法镜像能力的 Presentation-only 不伪造屏幕采集；只可呈现自己内容，用户明确要求的新增屏幕共享产品另审。
- F04.4：切换旧 DeX↔增强镜像、移除侧栏、Widget 生命周期、外屏尺寸变化、退出后的主屏 layout 与窗口恢复。新目标屏不应复用旧屏的 live widgets/surface。

### F05 工作台任务、启动器、分屏与 Dock

- F05.1：保留 Launcher 任务/应用列表、应用查询/检索/图标、已运行任务切换、最小化、退出、Dock 及 auto-hide、控制浮窗；业务任务必须属于 active output 实例/当前用户，不能按包名错误修改主屏任务。
- F05.2：保留旧 `FOLLOW_SYSTEM / LAND_FULL / PORTRAIT_COMPAT`（0/1/2）及全屏容器策略/恢复，不新增强制全局设置；修改时取得 owner token、记录以前值；删除任务、重开、compat restart 仅由用户当前指令。
- F05.3：横屏左右/竖屏上下、25–75% split、拖条/预设、互换、退出。状态由 daemon task/split domain 管理，动画读取确认的状态；窗口快照和 StageTransitionView 绑定资源 generation、取消时释放 HardwareBuffer/bitmap，不保留敏感图像或旧 session 快照，不新增无授权截屏。
- F05.4：Presentation 基础输出可显示 App 自有面板；下游 launch/任务/分屏是否在该目标合法分别验证。无授权显示为 `UNSUPPORTED/NOT_ALLOWED`，不能发到 default display 作为回避。

### F06 输入、触控板与光标

保持旧实体键鼠、触摸板单指/双指、左右键/Back 语义、滚轮、拖拽、绝对/相对、主屏软键盘和文本/粘贴；无障碍和通知入口继续由用户启用。输入路由由当前 session owner 和 `TargetId`/`Viewport` 决定，跟实际画面共用同一 revision；Controller 不自算另一套坐标。旧注入遇 `SecurityException` 要明确无权限，若平台不支持目标绑定就禁用全局注入。按键/按钮、drag、focus 和 `CANCEL/UP` 生命周期详 §6。

### F07 主屏保护、系统快捷和辅助权限

黑屏遮罩/最低亮度、双击解锁、停止/拔插/系统屏幕事件恢复、主屏原亮度备份。只有用户明确开启且 active supported DeX 才允许改设置；没有确认 durable backup 不能降低亮度。没有有效输出则不能在主屏保持黑罩，应用恢复后必须先处理 orphan backup。Presentation-only 基础模式不主动请求系统亮度/全屏/Widget/注入特权；数字媒体/系统快捷仅合法/用户明确操作。`NavAssistService` 不变成通用跨 app 控制器。

### F08 设置、迁移与诊断

保留现有配置和默认值，新增 settings schema version、手动/自动选择策略、后端 capability preference；不把物理 ID 或正在运行的句柄落盘。daemon 配置、Helper UI prefs 两边 owner 独立，用户变更经 service 走 revision，拒绝或部分成功不覆盖 actual state。日志只结构化原因、id/generation、时序、capability 和耗时，不日志化配对码、文本、按键、凭证、私有配置/SSID、媒体内容；详细导出默认脱敏、用户确认。持久化策略 §8。

### F09 生命周期/多候选/错误处理

只允许一个 active session，所有回调必须验证 daemonInstance、session id、target instance、outputGeneration；过期结果释放自己的资源但不能覆盖新状态。start/stop/recreate/切换/拔插/撤权/服务死/崩溃恢复要可预测。目标无屏时恢复主屏，等候用户选择；不能默默对另一屏继续注入。

### F10 完整重构、构建和 fork 安全

沿真实 oppo-pad-mini 四层约定，完整拆 daemon + helper；保持 APK/embedded JAR、旧调用入口和原功能，生成 build-time 一致身份与 fork 独立签名，不复制官方标识或宽松验签。分阶段到 §9，禁止只写新的 display detection 而保留大量跨层总控不验收。



## 4. 关键技术：显示发现、选择、能力与后端隔离

### 4.1 Android 已公开承诺的边界

| 事实 | 设计影响 |
|---|---|
|`DisplayManager.getDisplays(DISPLAY_CATEGORY_PRESENTATION)` 返回适合 Presentation 的显示列表，可能外接或无线；`getDisplays()` 取调用者可见显示；`FLAG_PRESENTATION` 是逻辑能力标志，不是传输类型。|用公共分类发现；type/名称/refreshRate/尺寸只能作为观察证据，不能从 category 推断 USB-C/HDMI/DP、是否物理面板或背后 owner。|
|`Display.isValid()`、`getDisplay(id)` 与回调描述的是当前逻辑显示；显示添加/移除、属性改变都可能发生。|ID 只在当前会话有效，snapshot/epoch、复扫、属性/在场性分开；不能将“可访问”当永久连接。|
|`Presentation` 是特定 Display 上由 App 管理的 Dialog；上下文有目标显示配置。屏移除或任务/允许条件变化可被系统 dismiss，`show()` 可拒绝。|Controller 主线程建窗口并捕获失败，确认可见/绘制；回调与 session generation 对齐，不能尝试无穷次或假成功。|
|Android 对活动启动显示有限制（设备 feature、display 可见/私有权限及允许启动判断），普通 `setLaunchDisplayId` 不赋予权限。|若 v1 范围包含直接在所选屏启动活动，必须用 public API 预检与实机确认；不能凭 Presentation 可用就自动启动任意 app。|
|`VirtualDisplay` 可有 Presentation flag；它是由所有者、Surface 与生命周期构造的逻辑屏。非 SDK/隐藏接口受 SDK、权限、ROM 变化影响。|ExtBridge 自有 VD 必须排除；第三方 virtual presentation 不能一律排除。现有 Shell adapter 作为可选、严格 capability-gated 实现，非 SDK 不替代公开发现。|
|`createDisplayContext` 为目标显示资源上下文，WindowManager 窗口应使用合适的 window context 或 Presentation 自身 context。|针对 API/ROM 使用验证过的 context 适配器，防止原设备 density/rotation 泄到另一屏；配置变化刷新布局与输入。|

依据 [DisplayManager][android-display]、[Display][android-flags]、[DisplayListener][android-listen]、[Presentation][android-presentation]、[VirtualDisplay][android-vd]、[ActivityOptions][android-launch]、[Context][android-context]、[非 SDK 限制][android-hidden]。这些官方参考不保证 OPPO/HyperOS 上 WMS replaceContent、InputManager 内部方法、特定 API 的反射或有权访问私有屏。

### 4.2 候选/身份决定（目标数据字典）

`DisplayDescriptor` 由每个 process 的 manager 采样成为纯值 DTO。不得泄露 Android Display/Context/Surface/IBinder 到 common/domain/service。不要依赖 display name 或固定数字 ID 作身份。

| 字段 | 类型/单位 | 内容/约束 |
|---|---|---|
|`displayId`|int（当前逻辑 id）|非负；无目标用 Optional，不用虚造0；不作跨连接永久 ID。|
|`instanceKey`|`DisplayKey{catalogEpoch, displayId, appearanceGeneration}`|每发现一个新 arrival 递增；remove 后同 id 重新出现为新实例。daemon/app 目录的 epoch 独立，跨进程绑定通过已验证的 attach handle/同一逻辑观察复查，不从字符串猜对方实例。|
|`name`|string nullable|显示名仅用于 UI；同名允许；长度/格式受限，日志脱敏。|
|`presentationAdvertised` / `presentationFlag`|enum YES/NO/UNKNOWN|分别来自 category 是否出现及 visible flags；不能单独授予接管能力。|
|`legacyTypeEvidence`|enum EXTERNAL/OTHER/UNAVAILABLE + optional raw int|只在旧 daemon 已有反射路径可合法读时记录来源。未知不假装物理，也不丢 Presentation。|
|`visibleByApp` / `visibleByDaemon`|YES/NO/UNKNOWN|不同权限/时刻的独立证据；合并时区分 revision/采样时间及当前 Android 用户。|
|`valid`,`powerState`|bool / enum ON/OFF/DOZE/UNKNOWN|仅当前采样；无效、remove 列出断开状态而非可选；OFF 等保留已发现但暂停尝试或显示不可用，不忙重建。|
|`role`|enum LOCAL/OWNED_INTERNAL/ELIGIBLE_LEGACY/ELIGIBLE_PRESENTATION/UNAVAILABLE/QUARANTINED|default、当前 Activity 所在输出及 owned VD 不可外部接管；quarantine 拦不确定自有实例，原因可诊断。|
|`logicalSizePx`, `densityDpi`, `rotationQuarterTurns`, `currentRefreshHz`|宽高整数px、正 dpi、0..3、有限 float Hz 或未知|窗口实际可用尺寸来自其 layout/window context；不把逻辑 size 当面板 OSD。|
|`modeInfo`|List of `{modeId,w,h,hz}`，current?，observedAt|系统报告的 supported modes，必需 validity；未知/失败可空，mode id 仅当前 instance 有效。|
|`capabilities`|map 见 §4.4|逐能力状态、证据、错误；默认 UNKNOWN；用户不同意时 DENIED；不适用 UNSUPPORTED。|
|`observedAt`, `catalogRevision`|monotonic ms / long|跨进程时间只用于各自排序，先比较 generation/revision，禁止按 wall clock 覆盖；每个权威递增。|

**合并算法（伪代码，实施约束而非 Android 生产代码）：**

1. 在每个进程的权威 observer 环境先注册 listener；收到 add/remove/changed 只提交 refresh/reconcile 事件，不在 Binder callback/UI callback 内创建/释放 VD。
2. 刷新：公共 `all` 和 `presentation` 两列表各自完整扫描，以 id 聚合（只在同一 snapshot/当前系统用户）；重复候选去重，记录证据，不直接用数组下标作为 selection。daemon 可补充合法 type2 观察和 owned snapshot，不能让来自客户端的 id/flag 直接指挥 privileged 操作。
3. 先排 `!valid`、当前 app 活动本地屏、default display、owned generation、创建/释放未确认项。`Display.DEFAULT_DISPLAY` 明确表示系统默认；如果 App 在另一 display 上，用户当前 Activity 所在屏也要排除，不能固定所有屏0。`FLAG_PRIVATE` 等不作为万能排除/允许，依据 App 实际可访问与 Presentation.show/明确能力；私有第三方未授权、protected content 无合法显示路径时标不可用，不探测敏感内容。
4. Presentation 候选用 category+有效性；旧 type2 非 category 仍可保留 `ELIGIBLE_LEGACY`（仅 daemon proof/旧路径能力）；非上述且未有 owner 决策不直接列为可接管；未知/不可见显示可只诊断。
5. 每个 remove 都先退休当前 generation（即使再扫描发现同 id），清除绑定；snapshot 漏失也调和。在创建/释放 Owned VD 的 pending 阶段，看到新陌生 id 暂存、不做自动选择；只有在完成 registry 注册/发布后才重新决策。模式变化只更新同实例数据。
6. 主屏清单、daemon 状态、UI 选中三者之间不直接加“优先第一项”回退。首次唯一可信旧物理目标可恢复 legacy 自动选（用户可关闭），普通 Presentation-only/多个候选明确选择；当前有效 target 不因另一屏 added 或数组重排切换。

### 4.3 自有 VD 排除：必须同时覆盖竞态和进程重启

创建资源时 `ResourceOwner` 先序列化 `createPending(kind, operationId, session)`，将 catalog reconcile / user selection 暂时冻结；取得 VirtualDisplay 对象及 `getDisplay().getDisplayId()` 后立即在**同一 owner 的命令顺序**注册 `OwnedDisplay(instance, kind=DESKTOP_RENDER|SIDEBAR_RENDER|INTERNAL_TEST, session, token)`，然后发布快照/解除 pending. Helper 收到 daemon owned snapshot 前对本轮候选保持未知，不允许 auto select；其自创测试 VD 同样登记。释放前标 RETIRING，停止新输入与选择，释放完成及系统大致消失确认后从 active 排除表移除，保留本 epoch retired generation，迟到 add/remove 不新激活。

daemon 重启/掉线：若不能证明仍存在的 id 是否 owned，暂时展示 quarantined 并要求 reconcile；已知内部命名模式（如旧桌面/侧栏名）仅作为**不自动接管**的低可信提示，不作为永久身份或把所有 `TYPE_VIRTUAL` 一律拒绝。只有可核实 owner/当前实例或由任务/测试明确构造的资源先排除；同名真实第三方输出可在确认它不是自身资源后恢复普通候选资格。不得把假定的 owner package/uid 字段当 Public SDK 一定可用。测试中模拟 registry 跨进程延迟、创建回调抢先、daemon 死亡后仍可看见旧名字、重复逻辑 id，与其他 app 发来的 presentation VD 同时出现。

### 4.4 后端能力矩阵

`CapabilityStatus = UNKNOWN | ADVERTISED | VERIFIED_AVAILABLE | NOT_SUPPORTED | DENIED | TRANSIENT_FAILURE`。记录 `evidenceKind=PUBLIC_CATEGORY|PUBLIC_WINDOW_SHOWN|OBSERVED_MODE|LEGACY_ADAPTER_RESULT|USER_VISUAL_CONFIRMATION|...`、targetInstance、generation、time、reason，不持久化隐私。公开 category 只是 ADVERTISED；`window.show` 成功+laid-out/first-frame 回调确认才 binding 可用，真实外屏画面还须实机目视/受控测试；旧接管 API 调用返回不等于帧已显示。能力要按**目标/ROM/会话**分别探测、撤权后重新失效，不对所有屏广播“已验证”。

| 能力 | 普通 PresentationBackend（不需 Shell 才发现） | LegacyProjectionBackend（现路径） | 不可用策略 |
|---|---|---|---|
|discover / choose|公共分类/valid；目标 App 可见|公共+现有合法 type2 证据|无对象→等待、不注入|
|present_app_content|在当前可用 Display 上新建本 App 窗口/控制面板；真实 show/visible|有可证明的 Helper/VD窗口|窗口拒绝时保留旧工作输出或回主屏|
|launch_activity|只有设备支持且合规 Activity launch，显式选择且实机证明；普通 app 内容默认不承诺全应用|保留旧 launcher/授权目标任务接口|DENIED/UNSUPPORTED；不用默认屏变相启动|
|independent_desktop / surface_takeover|默认 NOT_SUPPORTED（不能从 category 推出）|旧 Surface/VD/系统接管经 adapter/权限确认；若 Presentation-only 目标也经真实设备验证可在明确批准后启用该 backend|显示“基础 Presentation，当前不支持独立桌面”，不假成功|
|system_mirror / sidebar|普通 App 窗口不抓系统画面，不声称镜像|旧 mirror surface + side VD / stock fallback，具体 ROM 实测|未有镜像支持保持原系统状态|
|physical_mode / virtual_resolution|展示系统报告 mode，只能调本 App布局（不叫物理控制）|旧模式尝试及 VD resize/rebuild 区分|报告锁定/不支持/请求/实际，不能假成功|
|injected_input / device_association|App 自有控件的本地事件/触摸；无全局输入默认|确认授权与目标匹配才允许既有路径，安全撤销|主屏保持本地，旧按键状态补偿；禁用不注入|
|dim / overlay / widgets / system_actions|只用户启用的、合法本 App UI，默认不改主屏|旧明确授权功能，需现用后端与回退|不可用按钮显示原因；原系统不受干扰|

**推荐 P0 的基础 Presentation 真实交付不是仅“列出设备”**：用户在主屏选中有效目标后，外屏看到属于 ExtBridge 的独立全屏可辨认工作台/屏幕测试 UI，可显示明确屏幕名称及基础可操作的信息面板，主屏仍可控制关闭；不承诺第三方 app 和全局镜像/键鼠。已有物理 old backend 则全功能回归。目标设备若 presentation-only 仍期望完整独立桌面，必须开单独实证任务核实 Android/ROM 允许的现有接管及 activity/输入/资源语义；未获合法能力就标阻断，不做隐藏权限绕过。如果用户只接受完整 DeX 且设备权限不足，该目标的后端扩展不可验收通过。

### 4.5 参考 oppo 的可复用模式（只借鉴，不直接粘贴）

oppo 首次启动注册 display listener，`refreshDisplays()` 使用 category、valid 和 own display 排除；下拉 spinner 可在平板与每个外屏选择。`selectOutput()` 在 `next.show()` 被 Android 接受后才关闭旧窗口，`outputGeneration` 与 `OnDismissListener` 防迟到回调；显示 removed 回本机，changed 更新 output，destroy 注销/清输入/窗口。[ref-init][ref-init]、[ref-view][ref-view]、[ref-listener][ref-listener]。`ExternalPresentation` 是本应用渲染窗口，FLAG_NOT_FOCUSABLE，主 Activity 管输入。[ref-window][ref-window]；`SessionOutputState` 与 `DesktopOutput` 用 revision/退役时序隔离渲染与生命周期。[ref-state][ref-state] [ref-output][ref-output]。这能解决真实 Presentation window，但 oppo 是远端画面 VNC 客户端，不提供 ExtBridge 需要的全系统 Shell 投影；**不能把 oppo 的 window show 成功直接推断 ExtBridge DeX 能力**。



## 5. 重构目标架构（参考 oppo-pad-mini 严格四层）

### 5.1 实际参考与裁剪原则

[oppo-pad-mini AGENTS][rules] 强制 Controller → Service → Domain → Repo；Repo 契约与 `database/http/manager` 实现，Service/Domain/common 纯 Java，`app/` 组合根创建依赖，协议、存储、Android 窗口和底层类型不跨界；禁止同层独立业务组件相互调用。参考仓 [VncApplication][ref-app] 直接创建 domain、repo实现并装配 service（唯一组合根例外），[ArchitectureRulesTest][ref-archtest] 实际用 ArchUnit 约束跨层及 Android 类型；View/Presentation 位于 controller，输出状态单独管理。ExtBridge 保持 Kotlin Compose/Java 混合，纯领域和契约优先 Java11 兼容（daemon 当前编译 `--release11`）；不为迁移而升级到 Java17 record 或引入 JNI/网络/Rust。若未来需要统一工具链单独批准。

本项目两份执行产物分别有自己的组合根；共同、稳定、**无 Android 依赖**的值与协议版本常量共用源码/测试夹具，编译进 APK 和 shell dex JAR。两 process 不可持有对方对象、用静态全局单例充当 IPC。跨进程 Binder 是边界 adapter：Helper controller→service→domain→Repo manager 编码请求→daemon Binder Controller→daemon service→domain→Repo manager；状态以值异步回传。不是 service A 直接调用 service B 或一个全局控制器。

### 5.2 目录提案（保留现有可执行身份，按职责组而非每方法建文件）

~~~text
ExtBridge/
├── common/src/com/extbridge/common/
│   ├── display/       DisplayKey, DisplayDescriptor, CatalogSnapshot, OutputSelection,
│   │                  DisplayCapabilities, TargetMetrics, BindingState, OutputSnapshot
│   ├── protocol/      WireVersion, LegacyCommandId, OperationId, ErrorCode, typed request/result
│   ├── input/         InputEventValue, PointerPosition, Viewport, GeometryRevision
│   └── settings/      DesiredDisplayConfig, SettingsRevision (纯数据)
├── helper/
│   ├── AndroidManifest.xml              原 Android 入口/组件身份迁移阶段保留
│   ├── src/com/extbridge/helper/
│   │   ├── app/                         HelperGraph（Application/组合根、生命周期协调）
│   │   ├── MainActivity.kt              先保留原 FQCN 的薄 Android 组件，后可改 manifest
│   │   ├── BridgeService.java           先保留原前台服务 FQCN，薄 controller facade
│   │   ├── [LauncherActivity / ControlReceiver / BridgeProvider / ...] 原入口的薄适配
│   │   ├── controller/
│   │   │   ├── console/    ConsoleController, UiState render, Compose 页面/Sheet/Nav
│   │   │   ├── activation/ ActivationActivityAdapter, PairingReceiver adapter, 权限引导
│   │   │   ├── display/    OutputController, PresentationWindow, per-display WindowHost
│   │   │   ├── desktop/    DesktopLauncherView, DockOverlay, QuickPanel, SplitOverlay, StageTransition
│   │   │   ├── mirror/     MirrorSidebarView, PresetCards, WidgetHostView, SideControl
│   │   │   └── input/      TouchpadController, GestureRecognizer, MouseCapture, NavAssistAdapter
│   │   ├── service/       ActivationService, ConnectionService, OutputService, DesktopService,
│   │   │                  MirrorService, InputService, SettingsService, SystemService, DiagnosticService
│   │   ├── domain/        ActivationPolicy, OutputSelectionPolicy, CapabilityPolicy, SessionReducer,
│   │   │                  TaskCommands, InputRouting/InteractionPolicy, Preferences, RecoveryPolicy
│   │   └── repo/
│   │       ├── *Repository.java             纯契约（不返回 Android 对象）
│   │       ├── database/                    Prefs/activation identity metadata/settings stores
│   │       └── manager/
│   │           ├── display/                 public Display observation
│   │           ├── ipc/                     BridgeTransport, BinderCodec, provider/broadcast adapter
│   │           ├── activation/              AdbManager, ShizukuManager, InstallIdentityManager
│   │           └── system/                  permission/widget/telemetry 等外部数据端口
│   └── test / androidTest                   纯 JVM、Robolectric/FakeBinder、instrumentation
├── bridge/src/com/extbridge/daemon/
│   ├── ExtBridge.java                         原 main/--verify-helper/--stop 薄入口
│   ├── app/                                   DaemonGraph, process lifecycle
│   ├── controller/                            BridgeBinderController, SocketCommandController,
│   │                                          ObserverEventController, ShutdownController
│   ├── service/                               DaemonSessionService, ProjectionService, MirrorService,
│   │                                          DesktopTaskService, InputService, SystemRestoreService,
│   │                                          ConfigService, StateQueryService
│   ├── domain/                                TargetRegistry, OwnedDisplayRegistry, SessionState,
│   │                                          ProjectionPolicy, Geometry, TaskSplitPolicy,
│   │                                          InputLeaseState, BrightnessRestorePolicy, ConfigRules
│   └── repo/
│       ├── *Repository.java                   纯契约
│       ├── database/                          SafeConfigStore, AppRulesStore, RestorationJournal
│       └── manager/
│           ├── display/                       DisplayInventoryManager, LegacyModeAdapter
│           ├── render/                        VirtualDisplay/Surface/LegacyProjectionAdapter, resource owner
│           ├── task/                          Activity/Task/Window policy adapter
│           ├── input/                         InputDevice/Injection adapter
│           ├── system/                        Brightness/settings/compat/telemetry adapter
│           └── ipc/                           VerifiedCaller/ForkIdentity, StatePublisher
├── tests/                                     共享 fixture/daemon host JVM +架构验收
├── build logic / scripts/                    同一来源的完整 daemon 编译、JAR+APK身份产物和CI
└── docs/                                      用户指南、设计、单独实机验收、决策记录
~~~

目录是职责提案，不是要求所有类一一创建。UI 复用原 Compose/Miuix、Hybrid native view；按独立功能拆现有巨类。旧 FQCN 的 `BridgeService` 是 Android FGS controller 而不是纯 Service 层，`ExtBridge.main` 启动组装后委托 controller；Android 组件保留过渡薄壳、最终只负责系统生命周期/协议。不能加 Domain/Repo 调用躲在薄壳下；分层门禁要把这些 Android 入口视为 Controller（app bootstrap 独立限制）。建议 `repo/http` 仅真有 HTTP 时建立；当前用 manager，无需空网络层。

### 5.3 分层契约与用例调度

| 用例 | Controller → Service → Domain → Repo | 状态/资源结果 |
|---|---|---|
|激活|ActivationController → ActivationService → ActivationPolicy → ActivationPort（Repo 注册的 manager）|纯 `ActivationState` + allowed mode。Android 权限对话框事件仍在 Controller 发起，完成/取消回馈 Service。|
|Catalog / 选择|DisplayEvent/Console/Window controller → OutputService → CatalogDomain/TargetSelectionDomain → InventoryPort|合并 immutable catalog，已授可信 daemon capability，按 generation 输出 `OutputPlan`。Repo 只提供采样，不替用户 选择 目标。|
|普通 Presentation|OutputController 观察 `WindowPlan` 后主线程用最新 Display 创建窗口，将 `WindowReady`/`WindowDismissed`/`WindowFailed` 重新调用 OutputService；Service→OutputPolicy→必要值 repo|Android UI 窗口 owner 执行 view 级 effect，不是 domain 回调具体 Controller；业务选择/模式/成功判定都由 Service/Domain 完成。Owner 保存 window/context，仅上送 token/几何/绘制事件。|
|旧 Shell 投影|BridgeBinderController → DaemonSessionService（完整用例）→ AuthorizationDomain, TargetRegistryDomain, ProjectionDomain, InputDomain, RestoreDomain → 各自 repo ports|创建/确认/回滚 resources、发布同一个 revision。Service 编排多个独立 Domain，不让 Domain 调 Domain 或 repo manager 互调。|
|配置/转向/模式|ConsoleController → OutputService → DisplayPolicy/ConfigDomain → ConfigPort/BridgePort；daemon binder → DaemonSessionService编排|desired config、ApplyResult actual metrics，失败可保留 desired 待重试但不伪造 actual；更新后随 revision。|
|任务/分屏|Launcher/DockController → DesktopService → TaskPolicy → BridgePort；daemon 同身份目标→TaskService 用例→TaskDomain、SessionDomain→TaskPort|Task ids 属当前 session，明确动作、结果；动画只读 snapshot，不出业务命令。|
|输入|Touchpad/Side/Mouse/A11y 接受系统输入 → InputService → InputPolicy, ViewportDomain → InputPort（本 App UI 输入 effect / authorized IPC）|route lease+geometry revision，事件合并/释放；daemon Input Domain 复核 source/target 与当前 lease。|
|黑屏与恢复|UI Controller → SystemService → RestorePolicy → SystemPort，daemon 同一事务/恢复日志|用户批准、owned modification journal、确认恢复才完成，drop session/权限失败优先保护。|
|遥测/Widget/设置|UI Controller → Mirror/SettingsService → Settings/WidgetPolicy → database/Telemetry manager ports|无 Android 资源直接进入纯状态；WidgetHost/View 只在 Controller 持有正当 token；配置、隐私和 actual 分开。|

Repo契约用 typed DTO（例如 `InventoryPort.snapshot(): CatalogObservation`、`ProjectionPort.prepare(target,config,operation): ProjectionReceipt`、`InputPort.release(lease)`、`ConfigPort.load/save(expectedRevision)`），**纯接口**。Port 对 platform operation 的真实 capability/事实和错误编码，不做“选哪个显示”“什么时候允许注入”等决策。Service 用 coroutine/executor 的窄调度抽象或纯 JVM executor；不返回 Context, Surface, Binder, SharedPreferences。Repo `manager` 实现保存资源 ownership token→底层对象内部表。`manager/render` 和 `manager/input` 不互调，Service 经 projection/input domain 协调；资源释放同理。

### 5.4 严格门禁

除 reference [ArchitectureRulesTest][ref-archtest] 的 common/domain/service no Android、controller 不直达 domain/repo、repo database/manager/http 平级规则，还要针对 ExtBridge JNI/反射/Shell 权限加门禁：

- dependency graph + bytecode/source 扫描两套编译产物（Java 与 Kotlin）；fixture 证明 controller→repo/domain、service→repo implementation、domain→Android/other domain、repo manager↔database、helper 静态互调、composition root 执行业务、直接调用 binder/反射/全局设置绕过 adapter 均失败。接口/事件也遵循相邻层；View 内部组件同 feature 可组合，不能借事件总线换层。
- common 仅稳定值/版本常量/错误；repo interface 包含纯契约，编码实现不在 common；daemon 仅 controller IPC ingress 读取 Parcel 和身份，window/input/hidden API 调用只在相应 repo manager；普通 UI Controller 使用 public window lifecycle 同 Android view 规则，不在它里面写选屏、DisplayManager 发现和 capability 决策。
- 组合根明确创建每个依赖并关闭 executor；禁止 service locator、静态“万能 Context/BridgeClient”、ControlDomain/巨型 Service 代替旧巨类。过渡阶段已有违规文档化为明确待迁组、按阶段删除，不在最终 gate 留白名单。先给 gate 本身写负向测试。
- 参考仓 CI 是 Java17 工具链，不拷其任务命令。ExtBridge 在其实际 Gradle+Java11 daemon 构建中运行 JVM tests、Android Gradle test、资源检查与架构 gates；UI/协议和实机各有真实证明。未执行步骤不写通过。



## 6. 状态、线程、几何、输入与资源所有权

### 6.1 不把四种“在线”合并成一个 bool

Helper view 只观察 snapshot，不把任意成功信号推断为已完成；有两个 process 时明确 owner：

| 对象 | 唯一 owner / revision | 不能由谁修改/假定 |
|---|---|---|
|本机发现 Catalog|Helper inventory manager 发布 observation → OutputService/CatalogDomain 决策；daemon 自有 inventory 单独发布签名/版本可信观察|Compose、FGS、触摸板各自遍历后决定不同 ext；名称/旧 id 不是授权。|
|输出选择与 supported mode|Helper `OutputSessionService` 按 serial executor 保持 user desired selection/plan，输出 binding generation；ordinary Presentation 时 Helper Controller 自己持有 window|Daemon不能因周期 tick 遇其他屏 silently 接管；UI不能改 daemon observed state。|
|Shell active lease & acquired resources|daemon `DaemonSessionService` 单写 actual session/resource registry，session token/daemonInstance+generation。所有 render/input/task/system modification 同 scope|Helper只提动作不能直接设置；普通 Presentation 与 daemon 投影不得同时占用同一目标。旧进程未确认 release 不予新 privileged attach。|
|实际显示内容|PresentationWindow UI Owner 或 LegacyProjection resource registry；资源 handle 不跨 DTO|`connected=true`、创建VD对象、反射没抛异常不是已显示；分别记录 API accepted、window ready、视觉确认。|
|输入按下/拖拽/设备关联|每 active Session 的 InputService/InputDomain 单 owner；本地 Controller 提交事件并见结果，daemon owns actual dispatch 与想要恢复的设备关联|切换/失焦/退出时旧按键不得延续新 target；UI自画 cursor 不等于事件送达。|
|亮度/全局兼容/原屏恢复|daemon RestorationJournal 对它实际改动的原值与 lease 负责；Helper 窗口 owner 持有黑罩，按恢复事件和 local emergency exit|UI/worker 不能在失败时仍遮住主屏；只恢复自身拥有且仍匹配的项，避免破坏用户同时改的设置。|
|用户配置/主题及历史|各自 SettingsRepository owner （daemon config、Helper prefs），版本与 desired/actual 分开|窗口重新创建不能覆盖最近用户请求；不保存活跃 id。|

### 6.2 生命周期状态机（目标）

状态不止一条轴，分别有：

- `Transport`: NOT_REQUIRED（普通窗）, IDLE, CONNECTING, VERIFIED, DISCONNECTED, ERROR。Binder v1 成功仅 VERIFIED_V1 legacy；视图不直接写 ACTIVE。
- `Catalog`: SCANNING, WAITING_FOR_DISPLAY, AVAILABLE, NO_PERMISSION, DEGRADED。多个候选可同时 AVAILABLE。
- `Binding`: LOCAL_IDLE, TARGET_SELECTED, PREPARING, WINDOW_ACCEPTED, VERIFYING_OUTPUT, ACTIVE, SUSPENDING, RECONFIGURING, SWITCHING, RELEASING, FAILED, STOPPED。
- `Input`: LOCAL_ONLY, DISARMED, ACTIVE(lease + target), RELEASE_PENDING, DENIED。`ACTIVE` output 不能自动开启 input；显式 user toggle + permission+actual state。

|事件|从→到/ 动作|可见结果与失败处理|
|---|---|---|
|进入 App、服务启动|LOCAL_IDLE→catalog scan；先 listener 后 snapshot；daemon 未连则普通窗可发现公共候选|没有屏显示等待，有屏显示候选/能力；不调物理接管。|
|选择目标/模式|TARGET_SELECTED→PREPARING；读取当前 instance+capability，建立 op/generation，先 DISARM input；ordinary owner准备窗口或 daemon已验证 backend准备资源|非法/无权立即 typed error；没有默默退回 default 去启动/注入。|
|Window show/VD setup|WINDOW_ACCEPTED→VERIFYING_OUTPUT→ACTIVE；验证目标仍有效、旧 lease 没冲突；普通窗口首次 layout/frame，旧 projection 回报可用状态；真正 visual evidence 分开记录|成功 UI显示所选模式/observed resolution；无外屏画面/拒绝/window auto-dismiss 则 FAILED+清资源。|
|切换 A→B|SWITCHING/generation+1；禁输入、释放 A按下；若普通 Presentation 且允许并行临时窗口，先验证 B、再 release A；若旧 privileged resources 不可同时安全持有，先完整释放/恢复 A 后 attach B|B失败仅在 A旧窗口/lease确实仍合法时保留；否则回主屏，explicit failure，不把 A 带到 B。|
|当前屏尺寸/旋转/density/FPS变化|RECONFIGURING；同实例 rebuild geometry revision；先禁新 drag 或完成原 drag；有必要才重持窗口/VD|latest metrics 续显，已有窗口跨 configuration resize valid；如果无法重接标失败，不用默认尺寸合成“真画面”。|
|非当前外屏 added/changed/removed|refresh catalog only|活动目标、输入、主屏亮度、任务不变；不因 count<=1 清除另一目标。|
|当前目标 removed/invalid、当前 window 被系统 dismiss|先立即退役 instance/generation；固定停止 input/blackout，release owned resources；进入 LOCAL_IDLE+WAITING 或其他候选待选择|输入 release 仅仍持有旧 target token 可发，否则本地清状态；不对新同 ID 发送旧键。重新接入同名不自动续旧敏感控制。|
|屏 OFF/DOZE/暂时不可权限|SUSPENDING（禁止 input）；实际 valid/active 条件复查|不忙循环；回 on 后由同实例确认/用户选择；不擅自唤醒屏。|
|daemon/Binder死亡、权限撤销、失去焦点/task|generation fence，invalidate privileged leases；Helper 恢复黑罩，attempt restore owned journal，普通输出独立；重连需新会话/证明资源已清|旧 pending callback 只释放自身资源；不得突然恢复旧投影/注入或显示“connected=成功”。|
|手动停止、退出、configuration change|手动停止记录 terminal fence，取消配对/调度/输入，可靠释放全部当前资源与恢复；配置变化仅重绑 controller window，按实际 policy 保留逻辑 session|destroy 注销 listener；手动停之后旧广播不能自动启动；当不能证明恢复，显示 pending repair 与明确安全退出方案。|

### 6.3 线程/排序与幂等

- App UI 主线程只做不可变 UiState 渲染、当前窗口 show/dismiss/update 和用户事件；IPC、配对、文件、资源与旧 shell adapter 在有界 executor；不在主线程 poll binder 或 sleep。daemon session 由单 serial command executor 处理 add/remove/config/switch/read snapshot claim；底层 reflection/IO 慢操作通过 operationId + cancel token 在工作线程返回，不持一把全局 displayLock 等待所有外部 IO。IN/OUT 帧/游标高频更新可自独立队列，但须携 session/generation。
- 事件携 `(daemonEpoch, catalogRevision, sessionId, targetInstance, outputGeneration, operationId, geometryRevision)`；接收端复核所需字段、丢 stale（释放其临时资源）并只接受同会话递增 snapshot。同一次 enable/disable 请求具有幂等操作 ID，重试不会多创建 VD/重复加黑罩、重复启动 app 或重复注入关键键事件。普通移动可合并最新值，不能合并/丢弃 press/release/cancel/key、任务切换。
- Watchdog：现 daemon 1.5s poll 是真实基线。新 listener 触发合并快速 reconcile，注册失败/恢复时可使用该级别的有限轮询兜底；stop 无活动订阅/目标退出后注销或降低监视（需要后台等待外屏的明确模式才保留最小 listener）。电量与 idle CPU 不预称百分比；实机记录 no display、活动输出、两屏 attach/remove 下事件延迟和唤醒频率。提案目标：对可控 fake event，在一个 observer 回合内冻结输入、下一主线程 turn 更新候选；对实际设备目标检测耗时 P95≤1.5s（无系统长延迟），验证普通窗 attach≤2s、detach UI≤1s/所有可控资源释放≤2s。仅作为验收设计目标，发现 OEM 固定延迟先测量、说明差距并由 owner 决策，不无界重试。
- 明确锁顺序/线程约束：写 session 仅 command owner、输入队列只消费当前 lease、UI resources 仅 UI thread、外部 adapter 资源内部锁不得调业务回入；异步返值经 reducer。保留旧 `sInputLock/sCursorLock/sSplitLock` 的必要行为但逐步消除共享静态写。

### 6.4 一份坐标真值（不混输出、渲染、输入和眼见的屏幕）

源证据：旧 DeX [transform][transform] 在虚拟 canvas 上旋转/fit/crop；镜像 [geometry][geometry] 根据外屏和 D0 实尺寸计算 letterbox，输入 [map][map] 用该矩形把主镜像点映射回 D0；旧 [mouse][mouse] drag 时保持原目标，模式不同 cursor 使用不同空间。oppo [DesktopViewport][ref-common] 与 [SessionInput][ref-input] 划清 output geometry 和输入；参考其“共用视口，代际更新”而非复制 VNC 座标。

目标 `ViewportSnapshot` 为纯值，明确 coordinate space/source/unit/revision：
- `sinkLogicalPx` = Display reported visible pixel bounds；普通 Presentation `actualWindowRectPx` 由 window/layout 实测（status bars/insets/rotation/DPI不混）；`renderCanvasPx` = old VD buffer 或 App 自有 layout，`requestedSinkMode` 仅 UI 提案。`sourcePrimaryPx` 是合法镜像用主屏逻辑可见区。
- 对 legacy DeX 构建唯一 `CanvasToTargetTransform`：旋转矩阵 R（0/90/180/270，旋后画布 W',H'），比例 k=min(targetW/W', targetH/H')，依实际 crop/offset 平移适配。用于渲染之外，只有来自物理输出坐标的绝对触控时才将 p 用同一矩阵逆变换到 virtual canvas；已经来自 virtual coordinates/relative touchpad 的事件保持源空间，禁止重复旋转缩放。限制有限值、可见边界（0..width-1/height-1）、无零宽高/NaN。点击黑边只进入已明确的侧栏或不注入。
- 镜像由同一 `MirrorViewport{mainRect, sourceD0W,H, sideRects, sourceId, generation}` 决定绘制/命中：在 main rect 内按比例回 D0 坐标并 clamp；在已允许 sideRect 中映射到真正 sideVd/控件；其余不产生未授权事件。旧无侧栏 fallback 到 D0 的行为必须保持在明确的有效 legacy mirror 权限条件内或逐个批准，**不能把“没有外屏/侧栏”当通用默认 id0注入**。drag down 时固化 target、transform revision 与 gesture id；中途跨区域、旋转/切屏先完成/取消旧 gesture 再新建，不让 up 送到另屏。
- 例：镜像主屏 1920×1200，目标 2560×1440，fit=1.2，画面 2304×1440，居中矩形 x=128..2431；目标中心 (1280,720) 映射源 (960,600)，左右边带非主画面。90/270旋转、纵向、同比分辨率、单侧合并、DPI只变、边界像素等用黄金坐标 fixture。显示比例从实测 Window bounds，不把 dp 当 px。
- 沿旧触摸板相对移动、0.6–2.4 倍速及镜像5档 cursor（按原配置）；pointer acceleration/scroll/drag threshold、右键/back、文字、粘贴的行为保留 legacy golden，不凭宣传承诺国际输入法/系统保留快捷键全部可用。文本仅按用户当前主动输入发送，记录长度/成功/错误不记录正文或按键序列。

### 6.5 资源、亮度、全局系统副作用的安全释放

每次绑定用 `ResourceSet` 唯一登记：presentation/window/overlay/widget, VirtualDisplay(s), allocated surface/texture/SurfaceControl/transaction/HardwareBuffer, input association, projection binding, task/split policy, compatibility override & brightness restore snapshot, callback/job/receiver, operation lease。所有分配和写入都要具备 `finally` 或 compensation；已释放重复调用 no-op。**释放次序：**

1. 退休 generation、disarm input、阻止新的手势/自动恢复；尽力在仍是同一 old target 发送释放已按键/按钮及 CANCEL，清本地状态；禁止向新屏/Display0 背锅。若 daemon 已死或目标消失，只记录无实际送达、恢复本地控制。
2. 优先解除主屏黑罩，若有 owned brightness journal 恢复此前确证值；旧 daemon 已按 [cleanup][cleanup] 先恢复亮度、再解绑输入；独立确认失效不能删 backup，显式 `RESTORE_REQUIRED`，禁止自动再黑屏。
3. 停止 listener/cursor poll/timer、动画和未来任务；解绑**本会话实际设置**的输入 association / focus ownership，而不清空全局所有外键鼠规则。旧 `unbindInput` 包括所有 external descriptors，非目标设备误清除是需 golden/owner 审的安全差异。
4. 关闭 Presentation/Overlay/WidgetHost view（同 owner/主线程）；仅解除当前自己仍拥有的旧 projection content 绑定，停止 callback，再释 VD 和 Surface/BLAST/纹理/层/快照。旧 `cleanupDisplay(false)` 与 shutdown 的差异和窗口隐状态要测试，不能无条件替其他 app 把 display content 清空。切目标必须对应旧 prevExtId，不能根据“当前 findExternalDisplay”决定亮度/恢复。
5. 恢复本会话变更的 split/global fullscreen/app compatibility/system 设置，拒绝覆盖他人后来修改；保留必要的 restoration journal 字段，成功读回再清。有失败恢复待确认时禁止更进一步危险写，报告用户可行退出路径。
6. publish terminal snapshot（release result含 partial restore 信息），释放 owner token；stale callbacks no-op。durable restore journal 对应用/daemon 崩溃后恢复为 single recovery flow，恢复完成前不自动 attach/注入。



## 7. 兼容契约、激活身份与安全

### 7.1 原 Binder wire 与升级策略

不是新建网络 API。现有 `BINDER_DESC`、手写 Parcel、helper 与 daemon 的双方 UID/签名 guard 见 [BridgeClient][client]、[daemon onTransact][ipc]；必须先冻结 v1（方法号/字节顺序/类型/int enum/optional尾字段/flags/true false、one-way、null默认/错误)，尤其旧 `Status.connected` 含义不能重新解释进旧字段。开发阶段以旧 Helper→新 daemon、新 Helper→旧 daemon 的 wire 金样测合法身份和不支持结果；不同 fork 身份的组合必须明确拒绝，不能让官方 APK 去连接私有 fork daemon。全新协议以 fork v2 成对运行，老协议 adapter 仅针对同一授权身份，旧 JAR 未升级只能在原有证据范围工作；支持新 presentation 需新协议或无 daemon 普通窗。

| 旧 transaction | 功能与保留边界 |
|---|---|
|10 / 14 / 19|input toggle / read input mode / set mode(int)。0/1返回行为。|
|11 / 12 / 13|Back / relaunch-or-minimize-home / Home；旧无参和 one-way 行为。|
|15|Status 完整旧快照：extId,vdId,physW,H,fps×100 int,virtW,H,Dpi,Fps×100,inputMode,cursorX,Y,extInputCnt,modesRaw/renderMode string；可选尾 mirrorMode,fullscreenPolicy,virtRot,injectStatus,splitActive,ratio,slot0/1 string,mirrorSideMode,sideVdId,d0W,H,mirX,Y,W,H。无字段重命名、重排、插入中间字段。|
|16|applyConfig(w,h,dpi,fps×100,physModeId, optional rotation) → ok 与可选 physResult/width/height/rate。区分请求 accepted 与物理读回。|
|17|鼠标 action type + float a1/a2，返回 int x/y/injectStatus；保留 relative/absolute、click/back/drag/scroll 及单位。|
|18|key/text/paste sub,arg1,arg2,txt string；原分支语义与发送 one-way 兼容；不能用返回1证明真正下游显示/收到事件。|
|20 / 21|launch pkg+class / rebuild（无参）。|
|22 / 23|壁纸(force) / tasks；字节或结构化任务 list（原标志与序列化必须 fixture）。|
|24 / 25 / 37|switchToTask(tid,pkg) / removeTask(tid) / minimizeToExtHome(tid,pkg)；返回 bool-int。|
|26 / 27|sysStatus / sysAction(act,arg,str)，旧字段顺序；敏感 action 必须授权。|
|28 / 29 / 34|镜像 mode（切换或设定）/ 固定全屏策略 / 旋转，旧 int mode/结果。|
|30 / 31 / 32 / 33|prepareAppMode(pkg) / 规则列表 / setAppMode(pkg,mode,restart) / reset all；原返回与副作用。|
|35 / 36|splitAction(action,arg,pkg,cls)（完整 split result）/ live window mode(tid,pkg,mode)。|
|38 / 39 / 40|mirrorSideMode(0..3) / telemetry / Widget 授权；旧结构化遥测和状态。|
|41 / 42 / 43|side touch(action,sx,sy) / captured mirror mouse(action,a1,a2,a3) / mirror edge hover(px,py)，旧坐标/捕获反馈；不能越 lease。|
|44|task snapshot(tid,pkg,mode) → legacy HardwareBuffer/parcel metadata；owner/资源释放和真实权限。|
|99|STOP，恢复/清理后停止；老命令不得变成新 daemon 的“强制直接 kill”。|

旧事务代码 10–44 连续+99，共36个；上述为完整编号分组。详细每个 request/reply 字段从 [daemon L3936–4358][ipc]、[客户端状态][client-status]、[配置][client-config]、[客户端模式/侧栏][client-modes] [client-side] 自动提取/金样，不把文字表当可运行 AIDL。v1 facet `ExtBridge/BridgeClient` 对原 request/response 单独 codec fixtures：成功、包含/缺少 optional tail、malformed/truncated/超长字符串、enum unknown、invalid id、permission denied、Binder death、oneway、HardwareBuffer 释放。v1 原接口为何返回“成功但无效果”的现象必须记录；新 v2 结果严格区分，若修 v1 可观察错误行为必须列差异审批。

**v2 建议（编号具体分配开发前冻结；只用未占用的受 guard 范围，不复用 v1)：**

| 操作 | 入参 | 最小返回 |
|---|---|---|
|`NEGOTIATE`|客户端 protocol min/max、fork build ID/会话 nonce（不是授权凭据）|支持的 versions/features、daemonInstance、server generation/身份证明状态、max payload；未支持返回明确 legacy capability，不调用 v2。|
|`GET_CATALOG` / `OBSERVE_STATE`|lastRevision? 及 scope；callback binder 可选，关联调用身份|有界 `CatalogSnapshot` + owned registry digest/entries、`OutputSnapshot`、state revision；订阅注销/死亡清理。|
|`SELECT_AND_PREPARE`|可信应用选择的 current id+observation epoch/rev、mode/backend、config、idempotencyKey|operationReceipt(PENDING/ACCEPTED 或错误)、verified target token/eligible modes；daemon重新核 active user 与实例，不信 client flags。|
|`APPLY_CONFIG` / `SWITCH_MODE`|sessionId,targetToken,expectedGeneration/configRevision、typed request、idempotency|accepted desired / observed actual config、effectState/capabilities，失败原因与 retryability。|
|`INPUT_EVENT` / `CANCEL_INPUT`|session/target/lease、geometryRevision、input sequence、kind/source/坐标/值/事件时间|REJECTED / queued / delivered-or-unknown；不能用响应模拟送达，鼠标位置回报实际。|
|`RELEASE` / `STOP`|owner session/target token、reason、op key|`RestoreSummary` 及是否 release 完毕；已执行重复回执，再次调用不会重复系统副作用。|
|`TASK/OVERLAY/SETTING`|保持旧动作语义，新增 expected target/revision 与 scoped typed params|结构化状态/错误，按操作需要明确确认；不能允许 unrestricted system command。|

v2 消息 Envelope 具 protocolVersion、bounded payloadVersion、requestId、operationId/generation、typed data/err，不携 Android 实现对象；对已有需要硬件 buffer 的 legacy 专用 Payload 仍在同身份 Binder 以受限句柄传输，校验容量/ownership、使用完释放。不允许任意 Shell 字符串/Pkg/路径/反射方法自报；Activity/component/尺寸/query 字符串/有限坐标/数组长度限制从原业务规则和资源预算确定。v2 推荐 catalog≤128条、单显示描述名≤256 chars、普通小消息≤64KiB（大壁纸/快照沿已有专用受限传输与显式配额，不塞目录），限制不是 Android 宣称最大显示数量，截断/容量异常要报告而非静默丢当前/owned。

### 7.2 身份、升级与 fork 分发（必须通过）

上游是 MIT，明确 fork 独立标识；官方 APK 签名校验、拒绝 debug fallback 与 CI 上游发版保护见 [readme-fork][readme-fork]、[sign][sign]、[ci][ci]、[deps][deps]。`ExtBridge.getVerifiedHelperUid()` 还固定 `com.extbridge.helper`、`EXPECTED_HELPER_CERT_SHA256`、Provider authority、验证当前签名及 UID；`LauncherActivity` 目标、脚本和广播/本地 socket 多处使用旧标识。把 `applicationId` 改了但 daemon 仍找官方 App 会使激活/Provider/Binder 全断，甚至操作另一安装；绝不靠 `allowCustomReleaseCert` 或删除验签来掩盖。

推荐 fork 身份契约（需所有者批准具体包名/命名）：

- 例如新增独立 fork `applicationId=com.extbridge.helper.sky0458` / `versionName=3.5.6-fork.sky0458.<revision>`，源 package 可先保留 FQCN 以少改业务，但 runtime package、显式组件/authority、Task affinity/通知 action/PendingIntent、receiver/provider、socket 命名、daemon process control/tag/文件命名空间必须从统一 build identity 派生；不能仅改 UI。最终用户安装标明 unofficial，不能冒用上游正式版本/证书。
- 同一构建由明确 fork signing key 派生公开 cert fingerprint/identity/version，并绑定打包 daemon JAR 及 Helper 校验，验证所安装 APK 单签名身份及 UID/Provider owner。密钥材料只在授权密钥设施注入，不进源码、日志或文档；release 无合法签名 fail-close。测试用独立虚构 identity/key；unsigned artifact 仅可复现 build 验证，不能伪称可安装/激活。不要为了兼容旧包而信任任意签名、仅凭 descriptor、名称、PID 或“来自本机”。校验链保持/加强原 trustworthy privileged caller guards。
- 原 `ControlReceiver` 边界有 Manifest INJECT_EVENTS/UID 检查，内部通知 receiver 不导出，Provider 校验 caller UID，daemon Binder 检查可信 caller/descriptor、socket peer credentials（见 [manifest][manifest]、[provider][provider]、[receiver][receiver]、[ipc][ipc]）。所有旧权限门禁继续，建议审查目前 exported BridgeService/Launcher 是否必须对 shell开放；无必要便收紧；必要的明示授权路径只接 verified identity/operation，旧功能安全差异先审批。不擅加通用 exported service / 任意 shell action。无障碍仅限授权前台已选控制场景、隐藏输入区域保留本地控件；用户可独立停用。
- 官方与 fork 可并存于安装层但**不能同时接管同一物理目标/系统设置/全局输入**。fork 运行前确认同目标没有其他占用或让用户退出旧服务；命名隔离文件/命令/sockets，停止仅自己的 daemon 实例，禁止旧泛化 process-name kill 误停官方或其它实例。若现有系统本身不支持同时安全占用，则提示冲突、不强行清除。升级回滚只作用于自己签名和身份的安装、不能覆盖官方 app 的数据。
- 四路激活保留：无线调试只有用户明确配对，配对凭据本机受保护、不日志/外传、不用现存第三方 adb 权限自动接设备；Shizuku/Sui permission 真实检测；PC ADB 提供新版文档（实际授权后），已有 root 方式必须继续降 shell 且校验失败中止。再升级 JAR 用 staging/hash/verify/stop/atomic swap/verified handshake，旧 daemon 的清理未确认时不得启用新 privileged 输出；停服/权限撤销有恢复记录。新 v2 只允许同 fork 成对互认，不新增开放网络端口。

### 7.3 安全异常与 UI

沿 [oppo AGENTS][rules] 的稳定 `BusinessException`/typed async outcome＋统一日志设计。目标稳定原因码（不是旧 Java 已声明的常量）：

| Code | 含义 | 默认反馈/恢复 |
|---|---|---|
|NO_DISPLAY / DISPLAY_GONE / STALE_TARGET|无屏、已移除、过期 generation|恢复本地，刷新列表；用户选择有效屏。|
|OWN_DISPLAY_REJECTED / TARGET_QUARANTINED / TARGET_BUSY|自有/不确定/他会话占用|禁止 attach/input；等待 registry 证据或用户关闭冲突，不能强抢。|
|PRESENTATION_NOT_ALLOWED / WINDOW_SHOW_FAILED|系统拒绝窗口/布局|保留旧合法输出或回主屏，显示原因；没有“已扩展”假成功。|
|CAPABILITY_UNSUPPORTED / TAKEOVER_NOT_VERIFIED / MODE_LOCKED|此屏无合法系统接管、能力未证实或物理 mode 未应用|仅明确选择普通窗/stock，实际尺寸显示；不隐式 probe/试图绕过。|
|AUTH_DENIED / DAEMON_IDENTITY_MISMATCH / PROTOCOL_UNSUPPORTED|权限/签名/协议不兼容|fail-closed、提示正确配对/版本；不能退到无校验。|
|BINDER_DEAD / OPERATION_CANCELLED / BACKEND_TIMEOUT|断线/取消/超时|只释放本次资源，dirty journal/确认恢复；重新绑定新 generation。|
|INPUT_NOT_ALLOWED / INPUT_TARGET_CHANGED|焦点、权限或 route 已变|安全释放 lease、不向其他屏 fallback。|
|RESTORE_REQUIRED / RESOURCE_RELEASE_FAILED|尚不能确认亮度/关联/窗口恢复|恢复主屏遮罩优先；保留受控恢复信息、提示人工安全处理并阻断再接管。|
|CONFIG_INVALID / CONFIG_CONFLICT / INTERNAL|参数/版本不合法或未知异常|可读资源化文案；原配置与 actual 独立，保留必要 cause，日志脱敏。|

错误映射旧 v1 仍提供 legacy result adapter，不擅把所有旧错误改成成功。UI 中文与原 UI 风格，新增可本地化字符串、诊断时展示 capability proof 而非隐藏异常。统一日志一处负责记录错误 code/phase/target id、显示尺寸、ROM/API、permission outcome、耗时；只保留必要字段并遵守用户导出同意。不要采集/输出截图、通知内容、日历文本、SSID/设备 descriptor/配对码或凭据；实机报告 ID/型号以合成或脱敏为主。



## 8. 设置数据、兼容迁移与版本管理（非 DB 重写）

| 现有数据 | 旧格式/行为（候选） | 目标策略 |
|---|---|---|
|daemon `extbridge.conf`|CSV 单行 virtW,H,DPI,FPS,fullscreenPolicy,rotation,mode,mirrorSideMode；读取前4格，后可选，合法边界；旧持久 mode 读入强制 DeX0，避免开机镜像锁。见 [config][config]。|v1 parser 保留顺序/默认/兼容缺列；所有 parse/范围校验完成才写目标原子配置；记录 schema/revision，保留备份，不把 stale runtime IDs、active input、blackout、mirror mode 当下次自动激活。|
|`extbridge_apps.conf`|包名到三档 app mode；旧 override/reset 有主动语义；具体值以源 parser 为准。|保持正常用户配置，不默认重启第三方 app，应用规则迁移与实际系统修改区分；导入只读校验，未知包保留诊断，不自动扩大。|
|亮度 `extbridge_dim.bak`|mode/brightness int/float 写入临时并 rename，恢复 orphan backup；失败不应失去主屏。|fork独立 journal（buildIdentity,settingName,before,after,ownerToken,status,checkedAt）；迁移不自动动官方备份，用户可先用原版本恢复系统状态，再导入明确授权数据。保护性恢复先于 attach。|
|Helper SharedPreferences `ext_prefs` 等|auto-hide、Theme、mirror 0–3配置、preset slots、memo、widget ids/比例、cursor速度等；onboarding/配对通知/凭据/主题分开。|同 fork 同签名升级尽量复用已生效 keys/值；新增 `displayPreferencePolicy`, settingsVersion, selected backend preference/用户已确认的非身份 hint；明确码1/2旧解释。跨签名/跨包应用沙盒不可直接读，不读取官方其他 App 私有 prefs/数据、不能移植 Widget id/Keystore/ADB 凭据；若确需迁配置，只做用户主动导出的非秘密配置/校验映射，Widget 重新授权。|
|wire/resources|Binder status与配置属于 transient；旧 package/activity/receiver/Provider/Action/socket/file names；CI版本与 jar。|fork 统一身份生成，v1 adapter 和 v2 negotiation；各版本记录实际 SHA、声明与使用指南；升级前将 staged JAR 与当前 APK hash/identity 匹配，可靠停止旧实例、检查系统恢复。|

目标配置建议：纯键值小配置用版本化文件与 SharedPreferences，禁止为结构重构新增重型数据库。daemon store 负责安全路径、文件属主校验、symlink/replacement/最小权限、备份与 atomic write，Helper 只经契约读取；域只做校验和迁移策略，未知版本不截断。迁移步骤：读旧→完整 parse, validate→只生成新命名空间备份/回执→写新 schema→读回校验→用户确认再启用。保留 rollback 文件；导出不含密钥/配对码/私有文本，显示偏好以 safe fields 不自动锁定旧物理 id。新 fork 不默认读取/覆盖旧上游 `/data/local/tmp` 文件；在同 fork schema migration 时逐个检查 namespace。

回退：停止新 fork 并确认所有 own resources/亮度/输入/系统设置恢复，保留当前配置和诊断。仍为同签名可用已批准备份恢复，v1/v2协议组合按验证版本换回原 JAR+Helper 一致对；不同包/签名不能覆盖原官方 APK，只允许用户选择保留/卸载自己的 fork，不擅删旧 App 或旧 daemon/data。无真实恢复证据不得说回滚完成。

## 9. 可执行分阶段重构路线（每阶段独立评审、先 Red 后 Green）

从固定 main 开 `feat/refactor-presentation` 等独立开发分支（名称待用户决定）；当前本文件只有 docs，不派开发。每阶段更新相同需求 ID、单独 git commit/PR、验证结果和未决项。守恒原则：先有真实黄金夹具，再解耦；仅切已验证 slice；不先重写 UI、改签名、换构建工具链、加性能层。最终阶段全量四层门禁，不能用长期“迁移中”逃避。

|阶段|任务/范围|必须交付的出场证据（测试按§10 IDs）|不进入下一阶段的条件|
|---|---|---|---|
|S0 基线冻结与风险登记|可复现下载/读取合法 upstream 源，固定 Android/JDK/Gradle依赖，记录 fork身份、安全清单、baseline APK/JAR/wire 36 code、prefs/config、截图原流程；写最小 host JUnit+fake Android ports 和架构门禁雏形。向用户核真实目标设备 software/连接，不连接或启设备除明确授权。|同仓库源码构建测试产物（keyless unsigned仅编译）和旧行为录像/合成 traces；D00, P00, L00 fixture，标哪些硬件未可测。|构建/协议/设备基线不可复查→只能提供开发候选，不删旧行为。|
|S1 公共领域/端口与目录骨架＋fork一致身份|common纯数据、helper/daemon composition roots、pure repo interface/values、thin Android 与 daemon ingress；建立统一签名身份/namespace、compile all daemon sources, artifact manifest/hash，不弱化旧 guard；先迁 activation/codec包，保留 wire v1。|A01–A06、P01–P05、B01–B04；两个编译单元验证，旧 v1合法身份可用/不同身份拒绝。|无法打包成对授权 APK/JAR、策略冲突、实际签名待批准→不要发布安装包；可继续纯JVM开发。|
|S2 新 Catalog/过滤/输出选择与 public Presentation|按 F02，显示候选/标签、owned registry和事件/revision；基本 Presentation 控制台/test content，Handler/UI owner，单 active session；普通无 Shell 路径；旧 type2 兼容选择仍由原 adapter。|D01–D15、W01–W07 fixture；至少真实一个外部 virtual/presentation-only 屏，独立目标可视输出、多候选/移除/权限失败，旧 type2仍检出。|候选自环、误选默认屏、旧 source碰撞、show异常报成功、没有真正 presentation-only fixture→新能力未验收。|
|S3 Daemon 投影/配置/session owner 重构|拆 daemon projection/mirror/legacy mode/display policy/resources 与 config store。通过新 target handle 驱动已有 DeX/MIRROR 逻辑，旧方法逐个迁；状态 v2、capability、可控回退、多屏切换。|D16, L01–L08, G01–G06、F01–F04 链路；Physical old backend fixture 与普通 Presentation-only分别跑；模式/转向/重建，无剩余层/VD。|出现无输出却ACTIVE、私有/unknown target被接管、旧光标/兼容设置遗留→停止。|
|S4 Input、task/split、Dock/镜像 UI、恢复|迁 F05/F06/F07；BridgeService 拆 overlay/window 控制面板与 widget；端到端 geometry snapshot、input release/lease、快照动画 owner、主屏保护/恢复 journal。|I01–I12、M01–M08、R01–R08；legacy真实实体键鼠、触摸板、输入权限拒绝，两个屏与快速切换，崩溃亮度可恢复。|任一错误目标、sticky key、主屏锁死、后台无权限注入、资源持有泄漏均 P0 blocker。|
|S5 全功能迁移/清理/硬化|F08/F09/F10：摒弃旧全局静态 facade 内业务，原 FQCN 薄入口、合并机制、setup/docs/迁移回退，所有架构 gate，无放宽。旧 v1合法入口兼容+v2状态/权限验证，性能基线。|完整回归 §10；CI 构建与签名/资源检查、本地+实机+故障恢复/长时循环；原 UI 有设备录像/截图，无未经批准差异。|实际 OEM/两代 Android 设备/连接模式测试缺失则对应能力标 BLOCKED，不能用 emulator 或 fake 宣称支持；最终发布需用户审。|

最先投产的功能切片为 S2：**真实 Presentation-only 网状输出识别/选屏/可视**与已有 type2 发现不互相破坏。S1、S2 可在保留旧 daemon adapter 和 UI 薄壳阶段交评审；完整重构必须做完 S3–S5，不能交付“已完成”的只是改 findExternalDisplay。用户授权后以最新需求文档和实际源SHA冻结测试需求/计划，各阶段精确工作量由实施团队根据设备测试定；首阶段 M、全部重构 L–XL（反射/设备兼容性与安全远大于文件搬移），不编造天数或性能提升。

## 10. 测试与验收矩阵（待执行）

### 10.1 测试层级、可复现记录与硬件前提

1. **纯 JVM**：common/domain/service、display catalog/owned registry reducer、geometry/selection/session/lease/idempotency、legacy config parser/codec typed values、错误映射、negative architecture tests；使用 fake clock/manager 与 synthetic descriptors，不依赖设备/硬编码品牌。daemon 用 Java11-compatible host unit tests；helper Kotlin/Java 都由 CI 编译。
2. **契约/Android instrumentation/Robolectric**：用 fake transport 与真实合法测试 Binder pair 验证 36 个旧 code、v1/v2协商、失效/截断/unknown、取消/权限；Android 窗口 show/dismiss、listener 注册生命周期、布局 size/density/insets、权限拒绝。可创建**独立测试 App**的非 ExtBridge owned Presentation virtual display test fixture（`VirtualDisplay` 公共 Presentation flag + 受系统允许的 Surface，显示内容能在合成 sink/屏上实际验证），配合 ExtBridge 自有 VD fixture；不要使用绕过平台权限的测试。若测试屏是 PRIVATE、跨 app 不可见，则记录该 case 的 DENIED，不能当正例；专门准备一个由系统公开给目标 app、真实 `getDisplays(CATEGORY_PRESENTATION)` 可见且 **不是 type2** 的外部 fixture（例如权限允许的公共虚拟/真实外屏），实机保存 observed category/type/proof 和外屏实际画面；仅 mock category 不能完成。
3. **物理/真实设备**：在用户授权的 OPPO Pad Mini 实际接入方式上测试，记录设备型号、系统/安全补丁、Android API、adb/激活方式、屏型号/连接方式（人工确认）、是否出现在 app / daemon category/all、支持的 mode/rotation/state、显示/输入结果；另找候选旧 USB-C/type2 支持设备复现 legacy path（上游宣称的 HyperOS 示例需实测，不当保证）、无线/或其他 presentation-only；至少测试一个双候选情形。外屏无真实连接或 ROM 没有可用授权时如实 BLOCKED；不能以模拟屏宣称硬件视频/HDMI/USB-C 输出成功。
4. **构建**：保留现有 :helper Gradle 与 `build_v3.ps1` 验证流程（[build][build] [ci][ci]），实施时改为所有 daemon/common 源编译+D8+JAR 配对 hash + :helper testDebugUnitTest/assembleDebug/unsigned可复现 build、arch gate 与安全规则串联。无签名 secret 仅报告编译/unsigned，不圆称真实 install/activation；批准 fork 签名后单独安装测试证书/同版本身份校验。实际执行命令写测试记录（当前只交 Markdown）。不要照抄参考项目 *gradle :app* 命令到 ExtBridge。
5. **性能/长时**：监控 attach/detach/选择 time-to-candidate/first-visible、binder RTT/丢事件、CPU/memory/PSS/线程、活跃 Window/Surface/VD count、input latency 分布、释放后的恢复结果，旧 baseline 同设备/相同分辨率/刷新率。提议 30次热插拔/切模式循环、10次错误恢复、持续30分钟低频闲置与持续输入各一轮，零新增残留句柄/线程/错误目标，UI 线程不阻塞；性能阈值按同机基线和真实测量审定，不预称收益。
6. 按 ref 项目“真实设备结果与替身结果分开”的规范 [rules][rules]、[ref-validation][ref-validation]，记录测试编号、固定代码SHA、APK/JAR配对hash、设备/OS、预期/观察、结果 PASS/FAIL/BLOCKED/N/A、日志脱敏。纯文档阶段只检查引用/路径/表/事实，以下全是待实施标准。

### 10.2 全部用例清单

|测试ID|前提/操作（均为合成或授权测试设备）|预期 / 功能覆盖|
|---|---|---|
|D00|旧 type2 + 当前候选 trace|旧 `findExternalDisplay` 首屏、status字段/行为冻结（非猜测）；F02/S0|
|D01|仅本地默认 display，启动/等待|列表空、LOCAL_IDLE、Binder online≠外屏在线；F02|
|D02|公开 Presentation=True、type!=2 的独立真实 test producer/屏|列表出现，可选、成功 showing 自有面板；真实 visual 无主屏替代；F02/F03 硬件正例|
|D03|type2、Presentation=false 或未知|legacy eligibility 保留，无默认 window 能力假设；F02/F03|
|D04|type2 且 category 同时出现|去重同实例，只一行/一次 attach；F02|
|D05|反射 type/hidden getter 全失败|公共 Presentation 仍列出，legacy type UNKNOWN；F02|
|D06|ExtBridge 自己 DeX VD 带 Presentation Flag 与实际外屏同时在；先 callback 再 own ID 登记|pending barrier+registry 排除，绝不递归创建/选自己；F02|
|D07|ExtBridge 侧栏 VD 创建/失败/切镜像，另有真实第三方 virtual|只排自有；失败清资源，第三方 eligible 保留；F02/F04|
|D08|Provider/IPC owned snapshot 延迟、daemon死亡、重启同名 id|暂 quarantine，不信名称或旧 ID；核实后重分类，有误拒/误接管即失败；F02/F09|
|D09|A/B 同名同尺寸，选择 A 后插 B、数组重排|列表2、A仍 active、B 不抢；F02|
|D10|A 拔除仍有 B|冻结 A input，恢复主屏/等待另选，禁止自动把旧输入给 B；F02/F09|
|D11|同 displayId 移除立即加入；迟到 A 的 Remove/AttachReady|new generation，旧回调释放自己、不关 B；F02/F09|
|D12|活动 Activity 已在非默认本地 display；另一个 Present|own/default 排除，不误选本 App 现窗口；F02|
|D13|private display/flag 无权/不在 category 或 show 拒绝|拒绝/诊断，不暗自权限升级、主屏仍可用；F02|
|D14|onDisplayChanged 尺寸、旋转、density、FPS；重复 event 或不回调|最新 snapshot、一套 geometry；start/watchdog补扫；F02/F09|
|D15|display OFF/DOZE/resume，stop/resume 快速串扰|暂停输入/可见性状态，stop 后旧 listener 不复活；F02|
|D16|旧 type2 与 presentation-only 同时连接/选择切换|active target/proof/后端正确，不假物理接管；F03/F09|
|W01|普通 Presentation 使用目标 context/实际窗口 bounds、不同 density|另一屏正确布局/内容，当前主屏仍有退出；F02|
|W02|切换窗口 A→B，B show 成功|只接受后替换 A；旧 A dismiss 回调不可清新；F02/F09|
|W03|B show 抛 InvalidDisplay/Security/runtime；A 仍有效|保留 A 或安全回主屏，UI准确失败，禁新输入；F02|
|W04|已显示窗口被 OS 自动 dismiss/屏移除|onStop/dismiss 与 generation 审核、恢复 UI；F09|
|W05|Activity recreation/screen lock/background|注销/重绑 owner，无旧漏窗、不偷焦点；F09|
|W06|不支持 activity secondary launch 或用户授权被拒|普通窗可用但 launch/deX 功能不可用；不得默认到主屏；F03|
|W07|普通 Presentation 选屏，不启动 daemon/不授注入/黑屏权限|真实输出自家面板，主屏和全局输入保持不变；F01/F03|
|L00|候选原已支持设备，旧 DeX/镜像/launcher trace|先冻结真实功能/错误与性能；F03/F04/S0|
|L01|Legacy attach VD/BLAST 成功 + 目视外屏任务；旧 mode 切换|画面真可辨认，分离观察/请求；不把对象创建当画面；F03|
|L02|BLAST失败、合法备选 mirror 路径/皆失败|可用有证据才 fallback；全失败不显示ACTIVE，资源归还；F03|
|L03|申请 physical mode 被设备锁定、请求与实际不一致|如实报告 physResult、render resolution separate；F03|
|L04|虚拟尺寸/DPI/fps非法、过大、0/NaN/错误 rotation|域校验拒绝/旧有效值保留、安全预算；F03|
|L05|0/90/180/270＋4:3/16:10/21:9；重建时插拔|无错误拉伸，帧与输入 geometry一致，旧 VD释放；F03|
|L06|`replaceContent`/隐式 API里无结果或权限拒绝|明确未证实/失败，不开启系统注入或全功能；F03|
|L07|A physical→B presentation，B不可接管|旧 A 清理恢复，B基础输出只有对应能力；F03/F09|
|L08|多次 config rebuild，重复 op id、stale reply|只建一份合法 resource，旧回包无覆盖；F03/F09|
|G01|1920×1200→2560×1440 letterbox 样例、边界像素|§6.4投影/逆变换一致，中心点正确；F06|
|G02|四旋转及目标非等比例，physical→virtual 与 relative source|逆变换仅对目标坐标执行一次，四角与中心误差按像素取整；F06|
|G03|mirror 0/1/2/3，横/竖边带，无可用边带|旧常量/几何/裁剪与源一致，黑边不误注入；F04|
|G04|DPI变/窗口insets变/不同刷新率|只影响相应 metrics 与 revision，位置不跳错屏；F06|
|G05|非法 width/height/NaN/∞/超范围坐标|受控错误或合法 clamp，不能除0/任意 target；F06|
|G06|按下后旋转/重启布局，同旧 geometry 的 move/up|完成/取消旧 gesture 并停止旧输入，不投新 screen；F06|
|I01|实体键鼠接入/移除、设备描述符同名/重排|只有原允许外设关联当前 lease；停止后恢复 owned associations；F06|
|I02|相对移动、绝对、五速度、docking|光标真实位置与生效事件一致；不把 dp 当 px；F06|
|I03|单指/双指、上下滚轮、右键 context/Back|原 touchpad 操作响应；不能在本地菜单/输入框偷偷转发；F06|
|I04|左键拖锁跨 mirror 主区/side边界|target 在 gesture 内稳定、原策略；UP/CANCEL 不跑另一屏；F06|
|I05|按住/多键，切屏/失焦/遮挡/断开|paired release；无法发时本地 clear，未来无粘滞；F06|
|I06|键盘 ASCII/回车/退格/文本/粘贴及不可转换字符|保持实际旧语义，失败明确；不承诺所有IME，不采集正文；F06|
|I07|权限不足、OEM注入拒绝，display id 设定不支持|不向默认屏注入，显示错误/降级；F06|
|I08|普通 Presentation-only route|本 App 合法控件可用，系统级键鼠无授权禁用；F06|
|I09|队列超载/延迟/收到过期事件|move允许有界合并，按键顺序保持，stale reject；F06|
|I10|实体边缘捕获+sideMouseControl，在正常镜像场景|正确进入/离开，不弹无关主界面；F06|
|I11|紧急 stop/daemon死/外屏拔除同时|禁止新的注入、已发的 release仅同lease，主屏恢复；F06/F09|
|I12|无障碍未授权或撤权、App 非前台/密码输入|回本地，不做隐式远端/任意应用输入；F06|
|M01|旧 Dock/任务列表/启动器、自动隐藏/唤醒|原交互，目标任务可辨，不误关其他屏；F05|
|M02|3档应用规则、全屏与恢复|只对指定 App/拥有对象，原规则与合法异常等价；F05|
|M03|横竖分屏、25–75%拖条/预设、互换/退出|状态真实，任务布局/点击、动画/快照释放；F05|
|M04|任务/分屏请求过程中切屏/删任务|不把旧tid写入新会话，错误可回退；F05|
|M05|4种 mirror side layouts，纯 stock fallback|镜像矩形/边栏实际画面吻合，原输出版式；F04|
|M06|14预设信息卡/主题/Widget比率、授权取消/数据为空|所有原可用 UI 可用，权限不足空态；F04|
|M07|多次 Widget mount/unmount、重排、locale、侧控交互|有界 host 句柄、同一显示配置、无重复卡资源；F04|
|M08|真实 snapshot/transition，失败/解除旧 target|资源 close、无旧帧覆盖或敏感日志；F05|
|R01|正常 attach→用户主动 dim→双击/exit|原亮度/罩与设置恢复；F07|
|R02|有 owned dim，目标拔除/锁屏/daemon死|主屏尽快可交互、journal保留至确认；F07/F09|
|R03|写备份失败/损坏、崩溃重启 orphan journal|不降低到不可见/恢复先于 attach；不可恢复报告，不删证据；F07|
|R04|他人更改系统设置/绑定，之后本会话 release|只恢复自己持有且匹配的项，冲突不覆盖；F07|
|R05|重复 STOP、迟到广播/force rebuild|幂等/已停止无复活，无残留 VD/surface；F09|
|R06|至少30次热插拔、10次异常、切分辨率/后台|零遗留输入/屏罩/owned VD/window/thread；日志时序可重现；F09|
|R07|模拟资源释放失败/进程被杀后恢复|RESTORE_REQUIRED，用户有主屏安全退出，审阅恢复动作；F07/F09|
|R08|普通 Presentation 基础模式/另一屏活跃时请求主屏黑屏|不擅自改亮度/主屏，不触发旧系统副作用；F07|
|P00|冻结候选 Binder 10–44、99 所有 36 code|验证所有 number/字段/旧 flags/错误语义；F01/F10|
|P01|同授权身份旧 client→兼容 daemon/new client→legacy 匹配对|v1 shape保持，无新的必须字段；不识别 v2 时安全降级；F01/F10|
|P02|v2 握手/unsupported/旧版本/截断/畸形/超限|稳定错误，不误认默认状态/禁未授权副作用；F01|
|P03|Binder死亡、过期回调、异参重复 op/旧 generation|重连新 epoch，幂等且不改状态；F01/F09|
|P04|错误 uid、签名、provider owner、descriptor、socket peer|拒绝，零投影/输入/文件副作用；F01/F10|
|P05|旧 raw bytes/task snapshot/optional尾字段/one-way|字节类型/初始值正确，资源正确关闭；F01/F10|
|A01|无线发现→配对授权/错误码/取消/超时|旧流程可用，错误及时，凭据不日志；F01|
|A02|Shizuku/Sui授权→启动、授权撤回|合法启动/撤权安全；F01|
|A03|PC ADB 明确授权启动/配对身份 hash 错|同 fork 合法，错误 fail-close；F01|
|A04|已有 root 模式自愿触发，降 shell 失败，及无 root 设备|仅授权会话，失败不启动 root daemon；F01|
|A05|两个激活并发、手动停止后旧配对回调|只一实例，stop是 terminal，重试受控；F01|
|A06|官方/fork 并存、签名/包名/authority/socket/文件身份跨错|不会启动/停止/读写对方，不放宽校验；F01/F10|
|B01|构建全 daemon+common源码→DEX JAR→helper assets APK|真实生成一致哈希/identity/protocol，同版本验证；F10|
|B02|无合法 release签名、fork CI release尝试|仅 unsigned 构建验证或拒绝发布，无 official签名/命名伪装；F10|
|B03|旧同 fork 配置升级/corrupt/missing/new version / 重装|旧字段/合法值保留，未知/历史备份可回退，不跨包读取 secrets；F08/F10|
|B04|跨层/同层、反射/Android types/构造依赖及旧静态 facade违规 fixture|门禁实际拒绝并 CI失败，源码+bytecode；F10|

实际用户验收必须至少满足：**目标 presentation-only 真实入口存在、真实显示了 ExtBridge 自家画面、旧已支持 USB-C DeX/镜像流程无回归、所有自有 virtual display 不可被误选、错误与撤权不误路由输入、停止后主屏可正常交互**。多屏同时渲染不在 P0 正式范围但双候选切换必须验证。未经验证的 ROM full desktop 明示不支持或待确定，不能把纯 mock 测试当成验收。



## 11. 决策清单（所有者审阅，均未批准；未验证不能当成 implemented）

| 决策 | 推荐方案 / 可选取舍 | 需要的证据/关闭条件 |
|---|---|---|
|D-R1 「Presentation 接入的屏幕」准确场景|推荐先按公共 category 识别并真正显示 App 自家窗口，合法 old backend 能力独立选择。若用户特指 OPPO 某种 Presentation 虚拟输出及完整独立桌面，提供设备/连接方式后专项实测；若旧接管合法不可用，基础模式是降级而不是 DeX 验收。|目标设备实际 catalog/category/type/flags（可获取值）和视觉标记/交互；合法 adapter 能力，不能用上游图示/反射名称证明。|
|D-R2 多屏策略|推荐枚举全部合规候选，单 active 输出与手动切换；可信唯一旧 type2 可保持自动 attach。相比多独立桌面并行，避免全局输入/亮度/任务资源冲突；同时多屏等用户确认后设计。|真实双外屏/第三方 virtual 与 own VD 同时存在，P0单 output、切换安全、无自环。|
|D-R3 普通 Presentation 与 privileged 适配|不授新系统特权，旧路径只在当前设备/权限/选中屏已验证时开放；新 presentation-only wildcard 不直接调用系统接管。保留普通 App UI 与明确不支持/不改主屏。|旧 physical/目标 presentation-only 两组实机结果、错误和模式标签。|
|D-R4 fork 身份、签名和并存|建议独立包名/versionName及自己的签名、公钥指纹编译入成对 JAR；全身份 namespace 一致，不移植官方私有配置/凭据。保留原包 ID 会与官方证书/更新冲突；关闭验签不可接受。|用户确定 fork 包名、命名/签名与仅自己部署范围；同签名/错签名/越权及并存验证。|
|D-R5 旧协议、设置和修复差异|v1行为保持、v2 强代际/能力, 默认不添加破坏性的强制接口；对于旧误输入、过时异常、无权假成功、全局 association 清理等安全缺陷，推荐 fail-close 并明列差异。|冻结实际旧 golden，逐个审阅旧 observable 错误和改进；没有证据便不宣称兼容。|
|D-R6 结构与性能取舍|按 oppo 真实四层和纯值/组合根门禁；保持 Java+Kotlin/Compose、原 :helper+daemon dex，不引入 Rust/native 以及第二应用/网络接口。不要为结构而更换构建版本。|逐阶段依赖门禁、完整行为测试、同机性能基线；如果 SDK/厂商差异阻挡，另决策而非随意降级。|
|D-R7 发布与实机|独立开发/验收后再由用户批准安装、配对、启动后台/系统设置变更和分发；硬件能力缺证据标 BLOCKED，不承诺通用支持。|正式签名、配对授权、真实 presentation/物理/双输出/权限恢复用例与文档，原控制台和恢复可操作。|

建议当前先批准 D-R1/D-R2/D-R3 的范围和 D-R4 fork 识别方案，再开始 S0/S1/S2。用户可补充实际 Presentation 接入方式（系统/设备/屏幕、是否希望同时完整 DeX、是否需外屏本地触控）；无需先擅自注册/连接真实设备。开发相关的架构选择、安全行为差异和实测记录可借鉴 oppo AGENTS 约束并在后续 PR 留独立决策记录；本报告只提交待审需求，不把提案当已决议，也不预先改仓库 AGENTS。

## 12. 文档交付与来源

本稿基于两仓固定 SHA 全部 relevant 源码静态核对。已验证现有 findExternalDisplay、两组自有 VD/create、listener、IPC、构建/信任标识和 oppo 实际 Presentation 生命周期及门禁的源位置，官方 Android 公开 API 的描述用于解释边界。本文没有设备、截图或实际 display inventory，未运行 Android 构建、未发 ADB、未执行配对、未安装 APK、未使用 Codex Work 开发、未提交任何应用代码。实现后独立验收者单独记录命令、实际结果及 BLOCKED。

以下固定链接为引用索引；用户依据源码行可逐项复核，外部官方文档为规范参考。

[rules]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/AGENTS.md
[readme]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/README.md#L1-L172
[userguide]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/docs/USER_GUIDE.md
[release]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/docs/RELEASE_v3.5.6.md
[changelog]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/CHANGELOG.md
[manifest]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/AndroidManifest.xml
[gradle]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/build.gradle.kts#L18-L58
[ref-app]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/app/src/main/java/io/github/externalvnc/app/VncApplication.java#L36-L113
[ref-view]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/app/src/main/java/io/github/externalvnc/controller/ViewerActivity.java#L644-L727
[ref-window]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/app/src/main/java/io/github/externalvnc/controller/ExternalPresentation.java#L12-L42
[ref-state]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/app/src/main/java/io/github/externalvnc/service/SessionOutputState.java#L1-L55
[ref-archtest]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/app/src/test/java/io/github/externalvnc/ArchitectureRulesTest.java#L13-L136
[android-display]: https://developer.android.com/reference/android/hardware/display/DisplayManager#DISPLAY_CATEGORY_PRESENTATION
[android-flags]: https://developer.android.com/reference/android/view/Display#FLAG_PRESENTATION
[android-listen]: https://developer.android.com/reference/android/hardware/display/DisplayManager.DisplayListener
[android-presentation]: https://developer.android.com/reference/android/app/Presentation
[android-vd]: https://developer.android.com/reference/android/hardware/display/VirtualDisplay
[android-launch]: https://developer.android.com/reference/android/app/ActivityOptions#setLaunchDisplayId(int)
[android-context]: https://developer.android.com/reference/android/content/Context#createDisplayContext(android.view.Display)
[android-hidden]: https://developer.android.com/guide/app-compatibility/restrictions-non-sdk-interfaces
[rootbuild]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/build.gradle.kts
[settings]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/settings.gradle.kts
[build]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/build_v3.ps1#L28-L105
[ref-gradle]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/app/build.gradle
[startup]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/start_extbridge.sh
[adb-jar]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/AdbBootstrap.java#L921-L1040
[shizuku]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/ShizukuBootstrap.java
[verify]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L3670-L3750
[provider]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeProvider.java#L19-L63
[receiver]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/ControlReceiver.java#L22-L150
[ipc]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L3936-L4358
[daemon-fields]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L95-L240
[svc-state]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeService.java#L937-L1042
[main]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/MainActivity.kt#L328-L555
[launcher]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/LauncherActivity.java#L137-L276
[tap]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/TouchpadActivity.kt#L131-L310
[side]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/SideControlActivity.java#L374-L482
[stage]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/StageTransitionView.java
[assist]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/NavAssistService.java
[client]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeClient.java#L17-L140
[find]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L931-L961
[tick]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L985-L1097
[attach]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L1154-L1317
[mirror-side]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L1428-L1503
[transform]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L1996-L2049
[mirror]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L1366-L1528
[geometry]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L1855-L1994
[mirror-listener]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L1335-L1364
[svc-life]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeService.java#L434-L476
[svc-windows]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeService.java#L1082-L1147
[svc-sidebar]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeService.java#L5055-L5140
[client-status]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeClient.java#L189-L259
[ipc-status]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L3991-L4040
[main-activation]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/MainActivity.kt#L1979-L2142
[adb]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/AdbBootstrap.java#L407-L710
[pair]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/AdbPairingReceiver.java
[physical-mode]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L2187-L2340
[client-side]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeClient.java#L942-L1230
[svc-prefs]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeService.java#L4895-L5042
[launcher-app]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/LauncherActivity.java#L666-L810
[svc-dock]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeService.java#L1474-L2009
[svc-split]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeService.java#L2055-L2591
[split]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L5240-L5590
[input]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L2466-L2607
[keys]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L2625-L2664
[mouse]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L2733-L2885
[map]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L2666-L2732
[tap-gestures]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/TouchpadActivity.kt#L812-L996
[capture]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/SideMouseCaptureActivity.java
[svc-blackout]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeService.java#L4259-L4430
[dim]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L5959-L6196
[cleanup]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L2051-L2185
[config]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/bridge/src/com/extbridge/daemon/ExtBridge.java#L755-L929
[client-config]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeClient.java#L287-L332
[sign]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/build.gradle.kts#L59-L197
[readme-fork]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/README.md#L154-L172
[ci]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/.github/workflows/build.yml
[ref-init]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/app/src/main/java/io/github/externalvnc/controller/ViewerActivity.java#L145-L164
[ref-listener]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/app/src/main/java/io/github/externalvnc/controller/ViewerActivity.java#L1587-L1611
[ref-output]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/app/src/main/java/io/github/externalvnc/controller/DesktopOutput.java
[ref-common]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/app/src/main/java/io/github/externalvnc/common/DesktopViewport.java
[ref-input]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/app/src/main/java/io/github/externalvnc/service/SessionInput.java
[client-modes]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/helper/src/com/extbridge/helper/BridgeClient.java#L595-L813
[deps]: https://github.com/sky0458/ExtBridge/blob/ee4eca4b793311d1f41e10fb0c38b0ba3155e369/THIRD_PARTY_NOTICES.md
[ref-validation]: https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/docs/selective-validation.md
