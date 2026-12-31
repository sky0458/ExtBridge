# ExtBridge Sky0458：全仓四层迁移交付、固定证据与独立验收需求

**结论：代码结构、主机回归及无签名构建门禁通过；真实 Android/OEM 功能、完整视觉和发布验收尚未通过。** 此文以最终代码候选为准，补充此前 P0 和 T5-f 文档；二者是历史快照，旧的“未归层”数不是本版本结果。本文不批准任何未授权的安装、系统权限变更、签名、发布或 main 合并。

## 1. 基线和可核验制品 manifest

- 用户授权：2026-12-31 08:37（UTC+8）「子龙听令，执行」。仅 P0 和可逆结构迁移；代码分支 `feat/presentation-refactor-v0.1`，未改 main。上游 MIT/第三方许可保留；未启动 Codex Work、未连接或安装真实设备。
- [起始 fork main ee4eca4b](https://github.com/sky0458/ExtBridge/tree/ee4eca4b793311d1f41e10fb0c38b0ba3155e369)，[参考 oppo-pad-mini 17c43667](https://github.com/sky0458/oppo-pad-mini/tree/17c43667a5b1abd79f2ca4033b07543d73566345)，[授权设计 0cffad0e](https://github.com/sky0458/ExtBridge/blob/0cffad0edaab4287c772b4e8cc15ed78b9c6c030/docs/design/20261231/presentation-refactor-requirements.md)。
- [P0 验收文档](https://github.com/sky0458/ExtBridge/blob/ce07be2ede2baa30034ac47579bff92295430b7f/docs/feat/presentation-refactor/20261231/acceptance-and-remaining-work.md)、[T5-f 进度及 B04 修正](https://github.com/sky0458/ExtBridge/blob/888152fdd03679f9c05949344272501a6497d68f/docs/feat/presentation-refactor/20261231/architecture-migration-progress.md)均保持原样；原 83 个独立验收编号沿用。
- **冻结代码 SHA：`762cb071f99096f97dc566aba704014e9bf2e721`**，Git tree `fb15d8a7bc718a231243596df39f9dbc51f4ec7b`（远端与本地源树逐字节一致），[代码](https://github.com/sky0458/ExtBridge/tree/762cb071f99096f97dc566aba704014e9bf2e721)；此报告之后的纯文档提交不改变代码制品证据。
- **远端 CI：[52900774557](https://github.com/sky0458/ExtBridge/actions/runs/52900774557)，job [163774749624](https://github.com/sky0458/ExtBridge/actions/runs/52900774557/job/163774749624)**，completed / success（2026-12-31 04:26:36 UTC，步骤5–9全部 success）。CI 的 `SOURCE_SHA` 与 `GITHUB_SHA` 均等于上述代码 SHA；无签名构建，精确 hash 来源为远端 job 日志（不是本机另一次非确定性构建）；最终 T5z 归层 [067ae52f](https://github.com/sky0458/ExtBridge/commit/067ae52f4dc4ca78054d35e7c34659b15199b617)，再追加 5 文件 deferred focus fence，本文冻结最终代码，不混用中间制品：

|输出文件（均为验证制品）|字节长度|SHA-256|
|---|---:|---|
|helper/build/outputs/apk/release/helper-release-unsigned.apk|5,928,817|`f87cea660d99c41c7d2f777478ad4ea5d0b6c5dc2ef2a50251111304804ec5f6`|
|build/presentation-fixture/fixture-unsigned.apk|7,038|`373129bf1e4c3b948f7c8bfb52d010e2998ef8443756ac0c4b43b1623c1b0412`|
|helper/assets/extbridge.jar|144,865|`729aecc295a11ac0cf96d463347bb3fbd7af17fc9df59f5e6522effae761860b`|

工具链与身份：Temurin JDK 21.0.13.1+2 / javac 21.0.13.1，官方 Android platform android-37.0 revision 2、build-tools 37.0.0、Gradle 9.7.1。daemon/common Java11 `javac --release 11`，D8 min-api30；Helper AGP9.4.1 / Kotlin Compose2.4.20 / Gradle9.7.1，API30+，compileSdk37.0。原 Helper 仍一份 APK + 内嵌 daemon dex JAR；fixture 是独立测试 App。不将 Gradle 的相同版本号解释为可复现签名字节。
- AAPT badging：Helper `com.extbridge.helper.sky0458`，versionCode29 / versionName `3.5.6-fork.sky0458.1`，launcher `com.extbridge.helper.sky0458.MainActivity` 与 `com.extbridge.helper.sky0458.app.PresentationActivity`；fixture `com.sky0458.extbridge.fixture`，versionCode1 / versionName `0.1-test`，launcher `com.sky0458.extbridge.fixture.ProducerActivity`。原官方 App 未改。
- `EMBEDDED_JAR_BYTE_IDENTICAL=yes`；从 APK 解压的 JAR 与当次 D8 结果逐字节相同。两个 APK 均被 apksigner 判定为 unsigned；CI 不读取 signing secret。**这些不是面向发布或设备的签名安装包，不能只给 CI APK 补签就声称可激活。** 后续需所有者批准证书公钥指纹，按同一身份重新构建成对 APK+JAR，私下交付及记录另套 hash。没有公开上传 unsigned APK/JAR，没有 GitHub Release。
- 阻断门禁：CI 步骤 `Blocking strict source and compiled architecture (B04)` 执行两项 `--require-full`，无 continue-on-error；任一非零中断。证据脚本不是豁免，仍严格复验并非零失败。本候选实际 `STRICT_SOURCE_EXIT=0`、`STRICT_COMPILED_EXIT=0`、`B04_STRICT_STATUS=PASS`；481 个 shipped Java/Kotlin 源，0 未归层 / 0 缺业务 owner / 0 静态识别非法边；实际 classfiles 691 个（daemon 268、Helper Java 367、Helper Kotlin 56），0 未归层 outer class / 0 缺 owner / 0 禁止边。匿名/Compose 生成类包含在 classfile 计数内。

## 2. 真正迁移的职责及分层证据

采用 Controller→Service→Domain→Repo contract，manager 与 database 为不同适配器，同层仅同业务 owner 内协作，app 组合根注入。详细组件 owner 见固定 [architecture-owners.json](https://github.com/sky0458/ExtBridge/blob/762cb071f99096f97dc566aba704014e9bf2e721/scripts/architecture-owners.json)。无旧存量永久白名单。通过源与实际编译检查；不把静态类型检查等同反射或设备运行证明。五项源及真实 javac 负例（manager→database、domain→concrete manager、跨独立 domain、跨独立 manager、具体类伪装契约）和四正例（domain→contract、manager 实现所属契约、同 owner domain/manager 协作）保留。唯一 CLI 按实际启动脚本辨认而非文件任意放行：实际 classfile 的 fields/interfaces/方法数/构造器/main 指令、目标应用入口签名均检查。实际 Manifest 组件薄入口也做 classfile 验证。

|迁移块|真实 owner 与行为|
|---|---|
|T1 激活/连接|Activation、ADB discovery/pairing、Shizuku/root 启动、prefs/可靠 IO、证书/UID、PeerDeliveryDomain；旧入口保留，凭据留原私有 namespace。|
|T2/T5a–e 投影/资源|DisplayLeaseDomain、LegacyProjectionDomain、ProjectionConfigDomain；Android Surface 适配器、VirtualDisplay manager、resource owner 统一 19 资源与释放顺序；Android projection creation/transform/WM reassert，保留 78 Surface call-site 与三反射体 source golden。|
|T3/T5x Binder|DaemonBinderEntry 实际 trust→descriptor→route；LegacyInput/Output/Task/System/Graphics wire 与 domain/service 实际调用，旧 10–44 +99 36 opcode；Helper 39 raw wire 操作下移、42 typed routes，verified peer death/channel/throttle、socket actor trust、root→shell guard。|
|T4/T5i–q Helper legacy UI|manifest component 薄别名；Launcher、Navigation/SideMouse/Touchpad 实际 controller/input state、watchdog、worker generation、preferences/Widget catalog/effects、local audio；Dock AutoHide、Overlay lifecycle、RightClick/Settings/Blackout 等真实 service/domain；MirrorSidebarViews（1095 行）、DesktopTransitionViews（721 行）、MirrorWidgetHostOwner、StageTransitionView 负责实际 View/Canvas/AppWidget/动画效果。|
|T5s 系统与恢复|SystemRuntimeDomain、ScreenDimDomain、MirrorTelemetryDomain；media/radio/calendar/battery/system action/Widget permission 与 Android 实际 adapter；先 journal 再 dim，选中 target 合法才触发，恢复失败保留、外部设置冲突不覆盖。|
|T5t 任务/分屏|TaskWindowDomain、TaskAuthorityDomain、SplitDesktopDomain，Android ATM/WCT/Window/snapshot adapter；两 slot 事务、权限、layout/启动/验证/退出所有权。|
|T5u 输入|PointerMotionDomain、InputRoutingDomain 和 Android external devices/event adapter；edge capture、drag/side mapping、physical polling、association lease；晚到调度有 session fence。|
|T5v–w 光标/兼容/显示配置|MirrorCursorTimingDomain、AppCompatDomain、ProjectionConfigDomain、NativeModeDomain；渲染/auto-hide、owned app override/恢复、每屏 WM/IME、逻辑配置/observed mode、报告刷新率与几何区分（不冒称真实面板）。|
|T5y 任务操作/键盘|TaskActionDomain + AndroidTaskActionPlatform：launch/switch/remove/minimize/fullscreen/side rescue/selected Home sanitize；KeyboardDomain + AndroidKeyboardEvents：旧合法键盘行为、须 stamp 非默认 display、失败关闭。|
|T5z daemon runtime|ProjectionRuntimeDomain：选中 Screen、generation、accept/suspend、资源分辨率/VD ID、镜像模式、side attempts、immutable geometry、attach/tick/liveResize/fallback/release；AndroidProjectionAttachmentPlatform、AndroidSelectedLegacyDisplay、AndroidMirrorGeometryListener 持有真实平台调用，InputStatusDomain 持有注入结果。旧 display0 监听即时及延迟两次 callback 均检查注册实例和 session lease；最后 120ms deferred launch focus 也统一用 postForLease，保留当前 lease 合法焦点、拒绝同 ID 新 generation。|

原 `SkyBridgeDaemon.java` 在 P0 后 6264 行，本版 **6 行**，仅 private ctor + 原 main 转 `app/DaemonApplication.main(args)`；不是改类名转包。新 `DaemonApplication` 1033 行，持有 process shutdown、cleanup、统一 lock/Handler/executors、服务图及 typed callback 接线；其 composition guard 拒绝反射、raw socket、直接构造输入/VD、old projection/accounting state；实际 runtime 规则已进入上述 domain/manager。原 `BridgeService.java` 在 P0 后约 6400 行，最终 **3 行空 Android manifest 别名**，实际 Window/Dock/overlay/菜单 UI 仍由 `controller/BridgeOverlayEntry.java`（4151 行）负责，业务状态与平台效果已由相应依赖注入。该 controller 仍然偏大，存在 UI 组件化/视觉回归、Android 侧 View 构造与 WindowManager 编排的维护工作；不能仅以薄壳行数或 strict gate 声称 UI 所有渲染组件已经微粒化。仍需检查 app 组装根内 callback 编排的复杂性；静态审计不保证所有反射目标的运行行为。

## 3. F01–F10 逐项完成度（不混淆代码与实际验收）

|特性|代码与主机证据|剩余 / 真机关闭条件|
|---|---|---|
|F01 激活与进程连接|**分层代码完成**：独立身份、四个旧激活入口、typed activation/transport/UID/descriptor；源和 JVM fixture 通过。|ADB/mDNS、Shizuku/Sui、PC、root 降 shell 四路径真实合法签名/密码/取消/超时/撤权、并存及重连未实测。|
|F02 发现/选屏/变化|**P0 代码完成**：公共 CATEGORY_PRESENTATION + old type2 候选，own/pending/retired/quarantine，默认/本 Activity 排除，不排全部 external virtual；实时列表、明确能力、单 active selection 和代际。|D02 非 type2 独立 producer 真正跨 App 可见及目标外屏真实图像、双候选、拔插、同 ID、OEM 权限；持久化偏好尚不等于完整安全偏好模型。|
|F03 DeX/分辨率/输出|**分层代码完成、能力实机待验**：固定 selected legacy target，native mode 与 logical config、Surface/VD/legacy adapter、失败不误报、stock fallback 不接受 privileged input；普通 Presentation 是独立 App 窗。|旧实体 type2 DeX/BLAST/SurfaceControl 请求接受≠实际画面；外部 presentation-only 不承诺完整系统桌面。旋转、真实 mode、接管与恢复须实测。|
|F04 镜像/边栏/主题|**主要逻辑结构完成**：4 个 side mode、14 preset、AppWidget/telemetry/audio/geometry、镜像 UI owner；真实 Android 编译过。|实体镜像、侧控、14 卡片/主题/Widget/日历媒体权限、布局、时序与状态释放。剩余大型 BridgeOverlayEntry 界面职责微拆与独立视觉回归。|
|F05 工作台/任务/分屏/Dock|**主要逻辑结构完成**：TaskList/authority/window/action/split、app mode、launcher、Dock、snapshot 生命周期，旧 36 wire。|实际第三方 task launch/move/exit/分屏、Dock/动画/IME、同屏/不同屏任务边界；冷启动旧 stale-config sanitize 的安全审阅（见§5）。|
|F06 输入/触控/光标|**主要逻辑结构完成，协议增强部分**：纯域生成事件、stamp fail-close、selected generation、release/side/cursor/keyboard host 测过。|真人实体输入与权限失败、跨边界拖拽/丢事件/解绑；旧 v1 wire 不携 client generation：无法从 payload 完全识别跨新会话才收到的老输入。v2 全 mutation envelope 未实现。|
|F07 主屏保护与系统权限|**主要逻辑结构完成**：journal、恢复与冲突路径、actor gate、own association / app override。|实际屏亮/黑罩、锁屏、权限撤销、进程死/恢复、冲突与失败清理；可见 setting readback 不是实际面板亮度，不能声称所有系统副作用均已恢复。|
|F08 设置/迁移/诊断|**部分**：旧 CSV/SharedPreferences/preset、widget rules、同 fork namespace、atomic write；主机 parser/规则通过。|完整 schema version/可验证 export-import、全局结构化脱敏诊断、同签升级/损坏/未知版本和 rollback 尚需实现或审计，不跨包读私密数据。|
|F09 生命周期与错误|**主要代码完成**：runtime lease、owned registry、监听身份、同实例 D14 metrics update、失败/代际不抢屏。|Android add/remove/change/rebind/权限/后台真实顺序、真实新 frame、30 次热插拔/10 次故障/长时运行；更完整 v2 operation-id 幂等未实现。|
|F10 完整重构/构建|**全仓静态 B04 与 unsigned 构建完成**：严格源/691 class gate、实际旧 wire、实际薄入口、无签名制品 & 证据。|真实 Android Binder Parcel/wire 与权限差异、旧视觉视频、完整 v2 功能、实机性能、合法签名/升级/release 未关闭；不应直接合并为生产版。|

## 4. S0–S5 六阶段验收状态

|阶段|已完成|部分/未完成与实机门禁|
|---|---|---|
|S0 基线冻结|两个源 SHA、license、tools、原 36 code/旧 config 几何 source golden、host fixture。|旧整机录像、真实 Android Parcel 及旧同设备性能基线未取得。|
|S1 纯值/端口/身份|独立 fork identity、strict trust、activation、daemon/Helper composition、当前 full source/compiled gate。|实际签名测试对、两 fork 共存和授权升级未测。|
|S2 Catalog/Public Presentation|公共发现、真实 window code、独立外部 virtual producer APK 编译、own registry、D14 同实例逻辑。|D02/W02/W07 真实新应用跨 app 输出与权限、双屏、热插拔；不能以 APK 编译完成 S2 产品验收。|
|S3 legacy projection/状态|T2/T5 实际 platform/resources/config/RuntimeDomain 分离；选中 lease、所有 owner 回收路径。|实际实体 mode/SurfaceControl/BLAST、显示 accepted 对比真实画面、legacy 功能。|
|S4 Input/task/UI/恢复|input/keyboard、split/task/ownership、overlay lifecycle/sidebar/transition、brightness journal、实际四层适配器。|大型纯 controller UI 微拆/视觉，真实按键/鼠标/一切系统权限和 crash recovery；v2 新输入 envelope 尚无。|
|S5 全功能硬化|全仓静态严格阻断、APK/JAR/fixture manifest、全部 shipped source 归层，反射/入口 source 辅助检查。|完整设计的设备、签名、协议、配置与长测仍开放；**正式 S5 发布验收未完成**。|

## 5. 必须单独审阅的边界、差异与下一步

- **P0 是一台 active 输出，枚举多个候选。** Public category 与物理 HDMI/USB-C/DP、DeX、全局输入能力无蕴含；公开 Presentation-only 只是 App 自身窗口，不启动 daemon、不给任意应用注入、改亮度或接管。含 PRESENTATION flag 的 own VD 必须排除，外部合法 virtual 不排除。名称只是 quarantine 辅助，不是 owner/transport 实证。
- v2 当前只实际实现 `CATALOG=100`、`SELECT_LEGACY=101`、`SUSPEND_LEGACY=102`，version2/catalog cap128。**没有**完整方案 §7 的 negotiate/订阅、config、input、cancel、task、release 操作 envelope/idempotency receipt。后续独立实现前先冻结 wire 与 payload limits/相同身份旧客户端；禁止把 v1 到新会话的迟到事件当成已能全部拒绝，也不能以旧协议回退绕过安全检查。
- 本次遵循原设计 fail-close，用户已批准 nondefault displayId 无法 stamp 时拒绝而不向 display0 回退（[决策记录](https://github.com/sky0458/ExtBridge/blob/762cb071f99096f97dc566aba704014e9bf2e721/.agents/notes/implemented/feature/2026-12-31-input-target-stamping-fail-closed.md)）。真实旧 binder 缺 stamp 路径错误差异须按 I07 记录。其他变更沿原授权安全边界，不将审批自动扩大至任意 OEM workaround。
- **旧 startup stale-config 清理例外**：`TaskActionDomain.sanitize(startup)` 保留候选冷启动 stale 分支可能涉及非当前目标、非默认屏的旧 task flag（非 owned 且 did>0 != selected 一类）。独立验收必须先以合成 task inventory 检查，真实设备使用非敏感测试任务，双屏／第三方外屏都记录“是否有关联、哪个 task、何种 UI 后果”；若确实修改无关第三方任务，视为 P0 安全阻断并请求用户决定修复，而不是声称已批准扩大清理。普通运行路径不擅清其它屏。未在真实设备执行。
- 已实现文件 namespace 独立，不读官方私有 prefs，不自动继承官方证书、ADB 配对数据或 Widget id。正式配置版本/迁移/恢复与结构化去敏输出仍有代码设计任务。未获得签名证书、目标 OPPO ROM/真实屏幕接入方式与旧 type2 fixture。
- 后续纯代码工作可以同一分支单独构建验证：①将较大 Overlay UI 的 Dock/Flyout、window host/notification、不断变化的 view 状态拆成小 controller 组件并记录视觉 golden；②冻结缺少的 v2 操作 schema、统一 config/geometry/target epoch 及 input sequence/receipt，避免改旧 v1 shape；③补 versioned config/安全导出与结构化日志测试。这三项不把真机作为所有架构迁移的前置阻碍，但签名、真实窗口、权限、注入实际目标/恢复则必须单独授权和验证。以上不是增加可接管的设备能力批准。

## 6. 独立测试执行方法

### 6.1 主机、编译与磁盘制品

在独立 checkout 固定代码 SHA 后按实际工具链运行（先检查当前 HEAD=冻结 SHA、git diff 为空；只使用合成夹具），逐个保留命令、退出码与原始日志：

```sh
bash scripts/test-policy.sh
bash scripts/build-unsigned.sh
bash scripts/build-presentation-fixture.sh
python3 scripts/audit-full-architecture.py --require-full
python3 scripts/audit-compiled-architecture.py --require-full
bash scripts/emit-build-evidence.sh
```

本地有网络限制时使用已经核对的官方 Gradle9.7.1 缓存/解压发行包和官方 API37.0 SDK，禁止为了离线放松版本或 strict。已经实际运行 daemon/common JDK21 --release11、D8、完整 Helper release，包括 lint，独立 fixture build；CI 下载稳定 SDK CLI19.0 校验 SHA1，平台 android-37.0、build-tools 37.0.0。Host 日志有 685 条行首 PASS 输出（含汇总与源断言，**不是不重复测试数**），新 T5z 22 个 lifecycle 独立 case、T5y 11 keyboard +19 task（含最后两条同代际焦点正/负例）、T5x 12 Binder/peer、T5w 15 config、T5v 15 app compat/cursor、T5u 21 pointer+15 routing、T5t 19 split/task、T5s 27 system/telemetry/brightness。既有 36 legacy branch 与 39 client raw wire source goldens、42 route 断言、78 Surface call-site 与三 reflection bodies、19 resource handles 持续保留。源/host mock 或 fake port 均不称实际 Android 测试。

### 6.2 真正 Presentation-only 独立 fixture / D14 同代际新帧

**待用户授权且仅在测试设备执行；禁止把 unsigned 制品安装、签名或提交 release。** 使用另行批准的合法签名 APK/JAR pair 和独立 fixture。
1. 记录设备/Android API/ROM/补丁、设备及真实接入方式（人工证实，不从 category 推断）、用户批准的权限、实际 `getDisplays(CATEGORY_PRESENTATION)` 与 type/flags 可读范围。先仅默认屏启动，检查无候选。启动独立 producer（另一个 package）创建公共 Presentation virtual display；如平台拒绝或跨 app 不可见，记录 DENIED/BLOCKED，绝对不能判 D02 PASS。若可见，记录 id、非 type2、实际 category、producer 属于外部应用且非 ExtBridge owned。
2. 正常打开独立/原控制台 chooser，选真实 fixture。实际 ProducerActivity 的 ImageReader preview 显示目标 Presentation 彩条/文本，不以 show() 已调用或非空 Bitmap 为准。确认本地屏未被替代，不启动 daemon，不开启系统输入/黑罩。
3. D14：记录当前 fixture display id、窗口 generation、当前 generation frame、实际图像宽高、metrics；执行 producer resize 到新尺寸。新 reader generation 会立即清除旧 preview bitmap，状态 `WAITING NEW FRAME gN expected WxH`；旧 token/尺寸/迟到 UI 回调全部丢弃。只有 ImageReader 新 token 且实际 Image 宽高匹配、UI 切换到 `NEW FRAME gN actual WxH` 后目视新内容才进入 PASS 候选；回退 resize 有独立新 generation 并显示 D14 未通过。以旧非空帧、黑帧、未改变尺寸、只改变状态文字、重新开了另一个 display id 代替新帧均失败。比较实际窗口 generation 未变、chooser 同 Adapter 更新、同实例 logical dimensions，独立记录 FPS-only 改变不触发几何重建，不冒充实测面板刷新率。无新 frame 即 FAIL/BLOCKED。
4. 重复插拔、OFF/DOZE、A/B 同名候选、移除和 ID reuse。制造自己的合法 DeX/side VD 时 public category 与 registry 同时观察；必须排自有/pending/retired，独立 external virtual 正例仍存在。不可为形成正例而越权，找不到实际合法 fixture 即 BLOCKED。
5. 独立测试旧 type2 真机、两候选切换、输入设置、黑罩恢复（已批准激活方式）；记录请求 accepted 与真实画面、主屏交互、task/association release、own VD count；任何不相关屏误接管/错误输入或恢复失败是 P0 blocker。

### 6.3 安全与回滚

合成先于实机，测试只读内容不应导出日历/媒体正文、SSID、设备 descriptor、配对凭据、屏幕内容或真实私有文件。实际报告保留最小脱敏信息、固定代码 SHA、签名产物 hash、事件顺序、唯一 lease、预期与观测。必须把纯 JVM、真实 Android 进程窗口与 Binder、安全授权、物理屏分别标记。性能测试旧/新同设备、同分辨率/刷新率；至少30次热插拔、10次异常、30分钟闲置和持续输入对照，检查 Window/Surface/VD/thread/association 无新增残留，比较 attach time/首次可见帧、PSS/CPU 和 input latency，不预填收益。Stop→验证恢复全部 owned 对象及主屏交互→再考察同 fork 旧合法 APK+JAR 对回滚；需要用户批准。没有真实恢复证据不删除 journal。

## 7. 83 条原设计用例：完整独立验收矩阵

以下逐项继承原设计编号、预期和操作，H=已有部分主机/源证据；B=实际无签名构建证据；P=仍需真实/独立验证。**所有真机行均未勾选、未安装/连接。** 阶段历史状态可参阅原 P0 文档；本次 B04 静态严格门禁和 B01/B02 构建结果有新证据，反射/真实进程/签名仍分别待验。每一行由独立验收人填结果 PASS/FAIL/BLOCKED/N/A，保留命令及脱敏观察，而不是直接复制开发者自测状态。

|测试ID|状态|前提/操作|预期/覆盖|
|---|---|---|---|
|D00|P 待做|旧 type2 + 当前候选 trace|旧 `findExternalDisplay` 首屏、status字段/行为冻结（非猜测）；F02/S0|
|D01|H 部分；真实验收待做|仅本地默认 display，启动/等待|列表空、LOCAL_IDLE、Binder online≠外屏在线；F02|
|D02|H 部分；真实验收待做|公开 Presentation=True、type!=2 的独立真实 test producer/屏|列表出现，可选、成功 showing 自有面板；真实 visual 无主屏替代；F02/F03 硬件正例|
|D03|H 部分；真实验收待做|type2、Presentation=false 或未知|legacy eligibility 保留，无默认 window 能力假设；F02/F03|
|D04|H 部分；真实验收待做|type2 且 category 同时出现|去重同实例，只一行/一次 attach；F02|
|D05|H 部分；真实验收待做|反射 type/hidden getter 全失败|公共 Presentation 仍列出，legacy type UNKNOWN；F02|
|D06|H 部分；真实验收待做|ExtBridge 自己 DeX VD 带 Presentation Flag 与实际外屏同时在；先 callback 再 own ID 登记|pending barrier+registry 排除，绝不递归创建/选自己；F02|
|D07|H 部分；真实验收待做|ExtBridge 侧栏 VD 创建/失败/切镜像，另有真实第三方 virtual|只排自有；失败清资源，第三方 eligible 保留；F02/F04|
|D08|H 部分；真实验收待做|Provider/IPC owned snapshot 延迟、daemon死亡、重启同名 id|暂 quarantine，不信名称或旧 ID；核实后重分类，有误拒/误接管即失败；F02/F09|
|D09|H 部分；真实验收待做|A/B 同名同尺寸，选择 A 后插 B、数组重排|列表2、A仍 active、B 不抢；F02|
|D10|H 部分；真实验收待做|A 拔除仍有 B|冻结 A input，恢复主屏/等待另选，禁止自动把旧输入给 B；F02/F09|
|D11|H 部分；真实验收待做|同 displayId 移除立即加入；迟到 A 的 Remove/AttachReady|new generation，旧回调释放自己、不关 B；F02/F09|
|D12|H 部分；真实验收待做|活动 Activity 已在非默认本地 display；另一个 Present|own/default 排除，不误选本 App 现窗口；F02|
|D13|H 部分；真实验收待做|private display/flag 无权/不在 category 或 show 拒绝|拒绝/诊断，不暗自权限升级、主屏仍可用；F02|
|D14|H 部分；真实验收待做|onDisplayChanged 尺寸、旋转、density、FPS；重复 event 或不回调|最新 snapshot、一套 geometry；start/watchdog补扫；F02/F09|
|D15|H 部分；真实验收待做|display OFF/DOZE/resume，stop/resume 快速串扰|暂停输入/可见性状态，stop 后旧 listener 不复活；F02|
|D16|H 部分；真实验收待做|旧 type2 与 presentation-only 同时连接/选择切换|active target/proof/后端正确，不假物理接管；F03/F09|
|W01|P 待做|普通 Presentation 使用目标 context/实际窗口 bounds、不同 density|另一屏正确布局/内容，当前主屏仍有退出；F02|
|W02|H 部分；真实验收待做|切换窗口 A→B，B show 成功|只接受后替换 A；旧 A dismiss 回调不可清新；F02/F09|
|W03|H 部分；真实验收待做|B show 抛 InvalidDisplay/Security/runtime；A 仍有效|保留 A 或安全回主屏，UI准确失败，禁新输入；F02|
|W04|H 部分；真实验收待做|已显示窗口被 OS 自动 dismiss/屏移除|onStop/dismiss 与 generation 审核、恢复 UI；F09|
|W05|P 待做|Activity recreation/screen lock/background|注销/重绑 owner，无旧漏窗、不偷焦点；F09|
|W06|H 部分；真实验收待做|不支持 activity secondary launch 或用户授权被拒|普通窗可用但 launch/deX 功能不可用；不得默认到主屏；F03|
|W07|H 部分；真实验收待做|普通 Presentation 选屏，不启动 daemon/不授注入/黑屏权限|真实输出自家面板，主屏和全局输入保持不变；F01/F03|
|L00|P 待做|候选原已支持设备，旧 DeX/镜像/launcher trace|先冻结真实功能/错误与性能；F03/F04/S0|
|L01|P 待做|Legacy attach VD/BLAST 成功 + 目视外屏任务；旧 mode 切换|画面真可辨认，分离观察/请求；不把对象创建当画面；F03|
|L02|P 待做|BLAST失败、合法备选 mirror 路径/皆失败|可用有证据才 fallback；全失败不显示ACTIVE，资源归还；F03|
|L03|P 待做|申请 physical mode 被设备锁定、请求与实际不一致|如实报告 physResult、render resolution separate；F03|
|L04|H 部分；真实验收待做|虚拟尺寸/DPI/fps非法、过大、0/NaN/错误 rotation|域校验拒绝/旧有效值保留、安全预算；F03|
|L05|P 待做|0/90/180/270＋4:3/16:10/21:9；重建时插拔|无错误拉伸，帧与输入 geometry一致，旧 VD释放；F03|
|L06|P 待做|`replaceContent`/隐式 API里无结果或权限拒绝|明确未证实/失败，不开启系统注入或全功能；F03|
|L07|H 部分；真实验收待做|A physical→B presentation，B不可接管|旧 A 清理恢复，B基础输出只有对应能力；F03/F09|
|L08|P 待做|多次 config rebuild，重复 op id、stale reply|只建一份合法 resource，旧回包无覆盖；F03/F09|
|G01|H 部分；真实验收待做|1920×1200→2560×1440 letterbox 样例、边界像素|§6.4投影/逆变换一致，中心点正确；F06|
|G02|P 待做|四旋转及目标非等比例，physical→virtual 与 relative source|逆变换仅对目标坐标执行一次，四角与中心误差按像素取整；F06|
|G03|H 部分；真实验收待做|mirror 0/1/2/3，横/竖边带，无可用边带|旧常量/几何/裁剪与源一致，黑边不误注入；F04|
|G04|H 部分；真实验收待做|DPI变/窗口insets变/不同刷新率|只影响相应 metrics 与 revision，位置不跳错屏；F06|
|G05|H 部分；真实验收待做|非法 width/height/NaN/∞/超范围坐标|受控错误或合法 clamp，不能除0/任意 target；F06|
|G06|H 部分；真实验收待做|按下后旋转/重启布局，同旧 geometry 的 move/up|完成/取消旧 gesture 并停止旧输入，不投新 screen；F06|
|I01|H 部分；真实验收待做|实体键鼠接入/移除、设备描述符同名/重排|只有原允许外设关联当前 lease；停止后恢复 owned associations；F06|
|I02|P 待做|相对移动、绝对、五速度、docking|光标真实位置与生效事件一致；不把 dp 当 px；F06|
|I03|P 待做|单指/双指、上下滚轮、右键 context/Back|原 touchpad 操作响应；不能在本地菜单/输入框偷偷转发；F06|
|I04|H 部分；真实验收待做|左键拖锁跨 mirror 主区/side边界|target 在 gesture 内稳定、原策略；UP/CANCEL 不跑另一屏；F06|
|I05|H 部分；真实验收待做|按住/多键，切屏/失焦/遮挡/断开|paired release；无法发时本地 clear，未来无粘滞；F06|
|I06|P 待做|键盘 ASCII/回车/退格/文本/粘贴及不可转换字符|保持实际旧语义，失败明确；不承诺所有IME，不采集正文；F06|
|I07|H 部分；真实验收待做|权限不足、OEM注入拒绝，display id 设定不支持|不向默认屏注入，显示错误/降级；F06|
|I08|H 部分；真实验收待做|普通 Presentation-only route|本 App 合法控件可用，系统级键鼠无授权禁用；F06|
|I09|P 待做|队列超载/延迟/收到过期事件|move允许有界合并，按键顺序保持，stale reject；F06|
|I10|P 待做|实体边缘捕获+sideMouseControl，在正常镜像场景|正确进入/离开，不弹无关主界面；F06|
|I11|H 部分；真实验收待做|紧急 stop/daemon死/外屏拔除同时|禁止新的注入、已发的 release仅同lease，主屏恢复；F06/F09|
|I12|P 待做|无障碍未授权或撤权、App 非前台/密码输入|回本地，不做隐式远端/任意应用输入；F06|
|M01|P 待做|旧 Dock/任务列表/启动器、自动隐藏/唤醒|原交互，目标任务可辨，不误关其他屏；F05|
|M02|H 部分；真实验收待做|3档应用规则、全屏与恢复|只对指定 App/拥有对象，原规则与合法异常等价；F05|
|M03|H 部分；真实验收待做|横竖分屏、25–75%拖条/预设、互换/退出|状态真实，任务布局/点击、动画/快照释放；F05|
|M04|P 待做|任务/分屏请求过程中切屏/删任务|不把旧tid写入新会话，错误可回退；F05|
|M05|H 部分；真实验收待做|4种 mirror side layouts，纯 stock fallback|镜像矩形/边栏实际画面吻合，原输出版式；F04|
|M06|H 部分；真实验收待做|14预设信息卡/主题/Widget比率、授权取消/数据为空|所有原可用 UI 可用，权限不足空态；F04|
|M07|P 待做|多次 Widget mount/unmount、重排、locale、侧控交互|有界 host 句柄、同一显示配置、无重复卡资源；F04|
|M08|P 待做|真实 snapshot/transition，失败/解除旧 target|资源 close、无旧帧覆盖或敏感日志；F05|
|R01|P 待做|正常 attach→用户主动 dim→双击/exit|原亮度/罩与设置恢复；F07|
|R02|H 部分；真实验收待做|有 owned dim，目标拔除/锁屏/daemon死|主屏尽快可交互、journal保留至确认；F07/F09|
|R03|H 部分；真实验收待做|写备份失败/损坏、崩溃重启 orphan journal|不降低到不可见/恢复先于 attach；不可恢复报告，不删证据；F07|
|R04|H 部分；真实验收待做|他人更改系统设置/绑定，之后本会话 release|只恢复自己持有且匹配的项，冲突不覆盖；F07|
|R05|H 部分；真实验收待做|重复 STOP、迟到广播/force rebuild|幂等/已停止无复活，无残留 VD/surface；F09|
|R06|P 待做|至少30次热插拔、10次异常、切分辨率/后台|零遗留输入/屏罩/owned VD/window/thread；日志时序可重现；F09|
|R07|H 部分；真实验收待做|模拟资源释放失败/进程被杀后恢复|RESTORE_REQUIRED，用户有主屏安全退出，审阅恢复动作；F07/F09|
|R08|H 部分；真实验收待做|普通 Presentation 基础模式/另一屏活跃时请求主屏黑屏|不擅自改亮度/主屏，不触发旧系统副作用；F07|
|P00|H 部分；真实验收待做|冻结候选 Binder 10–44、99 所有 36 code|验证所有 number/字段/旧 flags/错误语义；F01/F10|
|P01|P 待做|同授权身份旧 client→兼容 daemon/new client→legacy 匹配对|v1 shape保持，无新的必须字段；不识别 v2 时安全降级；F01/F10|
|P02|H 部分；真实验收待做|v2 握手/unsupported/旧版本/截断/畸形/超限|稳定错误，不误认默认状态/禁未授权副作用；F01|
|P03|H 部分；真实验收待做|Binder死亡、过期回调、异参重复 op/旧 generation|重连新 epoch，幂等且不改状态；F01/F09|
|P04|H 部分；真实验收待做|错误 uid、签名、provider owner、descriptor、socket peer|拒绝，零投影/输入/文件副作用；F01/F10|
|P05|P 待做|旧 raw bytes/task snapshot/optional尾字段/one-way|字节类型/初始值正确，资源正确关闭；F01/F10|
|A01|P 待做|无线发现→配对授权/错误码/取消/超时|旧流程可用，错误及时，凭据不日志；F01|
|A02|P 待做|Shizuku/Sui授权→启动、授权撤回|合法启动/撤权安全；F01|
|A03|P 待做|PC ADB 明确授权启动/配对身份 hash 错|同 fork 合法，错误 fail-close；F01|
|A04|P 待做|已有 root 模式自愿触发，降 shell 失败，及无 root 设备|仅授权会话，失败不启动 root daemon；F01|
|A05|P 待做|两个激活并发、手动停止后旧配对回调|只一实例，stop是 terminal，重试受控；F01|
|A06|H 部分；真实验收待做|官方/fork 并存、签名/包名/authority/socket/文件身份跨错|不会启动/停止/读写对方，不放宽校验；F01/F10|
|B01|B，签名/实机待验|构建全 daemon+common源码→DEX JAR→helper assets APK|真实生成一致哈希/identity/protocol，同版本验证；F10|
|B02|B，签名/实机待验|无合法 release签名、fork CI release尝试|仅 unsigned 构建验证或拒绝发布，无 official签名/命名伪装；F10|
|B03|H 部分；真实验收待做|旧同 fork 配置升级/corrupt/missing/new version / 重装|旧字段/合法值保留，未知/历史备份可回退，不跨包读取 secrets；F08/F10|
|B04|B 静态严格 PASS；反射/真机待做|跨层/同层、反射/Android types/构造依赖及旧静态 facade违规 fixture|门禁实际拒绝并 CI失败，源码+bytecode；F10|

**83 个独立设计用例，未假填任何真实设备通过状态。**

## 8. T5 最终追加验收（独立 agent 应逐项提交结果）
- [ ] T5-Z01 独立 CI run/job 源 tree、JAR/APK/fixture SHA256 和 badging 与 §1 实际证据一致；如构建环境造成 hash 不同另记录，不将不同制品混合。
- [ ] T5-Z02 真实增/减 manager→database、domain→concrete manager、同层跨 owner、伪契约等 5 负、4 正验证 source+compiled 严格不降级；引入非法边 run 非零，不以 evidence script 绿放行。
- [ ] T5-Z03 CLI 真薄 classfile 验证；stateful/wrong target javac 负例；旧 manifest alias 不带实际业务/字段，实际启动 App composition 在 Provider 前注入。
- [ ] T5-Z04 真实 app_process 原启动名不变、同签名合法 pin/UID/descriptor 工作、错签/无 pin/root 降 shell 失败拒绝；不得运行旧官方 daemon 的控制命令。
- [ ] T5-Z05 观察同 target generation 延迟 callback，detach 后的旧注册 listener 即刻/120ms 几何回调与 120ms 延迟 launch focus 在 display ID 重用后不触达新 owner；同实例变更新 frame 验证按 §6.2。
- [ ] T5-Z06 资源 teardown 所有 19 句柄及失败 fallback 释放；accepted=False/stock fallback不执行 privileged input，旧 target removed/pending 不被新 ID 换走，重复 STOP 不复活。
- [ ] T5-Z07 非默认目标 stamp 故障拒绝（touch/mouse/key/Back/ASCII），合法 display0 对照；记录真实物理屏实际收到事件，拒绝后无错误屏副作用。
- [ ] T5-Z08 task action 含相同 taskId 跨目标、另屏第三方 app、分屏和快照、旧 Home startup stale-config 例外；未授权其它目标修改判 FAIL、待用户决策。
- [ ] T5-Z09 原旧 36 Binder 黄金实际合法 Android pair（状态可选尾字段、oneway、畸形/超限、拒绝、快照句柄 close）；P0 v2 三事务回落拒绝与 stale selection；未实现的后续 v2 request 不伪装成功。
- [ ] T5-Z10 原 Helper 界面逐页真实屏幕录像/截图对照：四 activation、主控制台、Launcher、Dock/flyout、14 widget/preset、四镜像模式、Split/transition、Touchpad/SideControl、Blackout；权限失败/旋转/locale/可访问性/后台退回均观察。
- [ ] T5-Z11 恢复主屏、只释放 owned associations、亮度与 per-target Wm/IME、app compatibility 变更一致；故障时保留诊断与 journal，外部配置冲突不覆盖。
- [ ] T5-Z12 签名测试对须重新构建并记录 hash，验证官方+fork 同时安装但不同时启动两个特权控制器；同 fork 升级/停止/回滚保留有效 prefs/config，不迁移 secrets。
- [ ] T5-Z13 分别记录 F01–F10、S0–S5 实际状态；若任何 D02/W07/L01/I07/R02 等关键缺失，标 BLOCKED，不得合并/发布。旧 v1/新 v2 完整性及 UI/config 未完成项须单列后续验收。

## 9. 发布门禁（本次未批准合并、发布或设备操作）

只有独立验收证据齐全且所有者批准才进入签名与设备测试，再做发布决策。关键要求：目标 presentation-only 实际可发现且产生自己窗口真实画面；旧实体 DeX/镜像、所有原界面与合法输入行为实测，无 own VD 自循环，所有资源/主屏恢复验证通过；跨屏权限/输入/任务错误没有残留；完整安全签名对和配置/协议升级回退；文档所列结构余项及 v2/诊断迁移未完成内容单独评审，不以工作量、时间或假测试替代完成证据。**此交付是严格架构门禁通过的开发候选，不是对 OPPO 或其它设备全面功能支持/发布的承诺。**
