
# ExtBridge Sky0458：Presentation 重构阶段交付与独立验收清单

**状态：可评审开发分支；不代表整仓四层完成、真实屏幕验收通过或可分发。**

## 1. 可追溯交付基线

- 原 fork main `ee4eca4b793311d1f41e10fb0c38b0ba3155e369`，上游 MIT。OPPO Pad Mini 结构参考 `17c43667a5b1abd79f2ca4033b07543d73566345`；[批准设计](https://github.com/sky0458/ExtBridge/blob/0cffad0edaab4287c772b4e8cc15ed78b9c6c030/docs/design/20261231/presentation-refactor-requirements.md)。
- 所有者 2026-12-31 08:37（UTC+8）：「子龙听令，执行」，按设计 P0 实施，不授权真实设备配对、安装、启动特权、签名发布或部署。main 未修改；只推 `feat/presentation-refactor-v0.1`。
- [最终代码审阅基线 fb05cc011028e5d49178b1fd72b6b4648dd4a44d](https://github.com/sky0458/ExtBridge/commit/fb05cc011028e5d49178b1fd72b6b4648dd4a44d)，Git tree `cc4e5df08fced54813b55baa5d77b1ad3009a5c8`。逐次远端与本地 Git tree SHA 一致：614ebef3 初版发现/独立身份，7244f3fe 设置/亮度/VD/v2/fixture，a30c1580 旧任务/渲染元件/偏好，441e58b7 修 CI 安装工具，fb05cc01 D14 实时 metrics/chooser/同 ID resize。
- 保留上游版权、MIT、第三方声明。未使用 Codex Work；未读取签名 secret、真实设备或个人账户资料。没有运行 adb install、设备连接、权限变更或发布。主机用合成数据。

## 2. F01–F10 完成度：代码、主机、实机分别判断

|大特性|已落地及当前证据|未完成及真机门禁|
|---|---|---|
|F01 激活/连接|部分完成：独立 fork AppId/authority/action/socket/daemon 文件，四条原激活入口保留，替换前 pin 与 JAR 验证；v2 100–102 与旧 v1 分离，空/错误/官方 pin 不激活。|mDNS、Shizuku/Sui、PC、root 降 shell 四种真机未测；ActivationService/ConnectionSessionService/配对状态机及取消 ownership 尚未完整拆分；同签升级/错签实测。|
|F02 候选发现/选择/变化|P0 主链代码：公共 category 与 legacy type2 合并去重，反射失败仍能用公共方法；排 default/UI display、own/pending/retired 和名称 quarantine（不排全部 virtual）；epoch/generation、多候选显式选择、拔除不抢他屏；独立普通 PresentationActivity 和原控制台 chooser。UI 展示 id/name/logical size/density/rotation/Hz/state/flags；实时列表、彩条/选中特征。|真实非 type2 跨 App 公开 fixture/目标屏画面未观察；实际 listener/OEM/晚到事件/权限/own-id竞态、OFF/DOZE、双屏切换和系统窗口自动 dismiss；完整持久偏好/拒绝原因模型未完成。|
|F03 DeX/分辨率/输出策略|部分：legacy 只选观察到的 type2，固定 target/generation；VD create/release adapter、旧尺寸/FPS/旋转规则，失败不继续注入；普通基础窗非 DeX，stock fallback 明示未证实。|旧物理 DeX/BLAST/stock/替代镜像、真实模式读回/锁定、旋转换屏须实测。原大块 SurfaceControl/WindowManager 后端仍未完整迁出；请求 accepted≠外屏真实帧。|
|F04 镜像/边栏/主题|部分：旧4 side mode 实际数值、fit/坐标、14 preset/主题/memo/速度/比例、Widget id/Dock prefs 迁入 domain/repo；四个原 View 与旧轮询 use case 分拆。|原 SidebarWidgets/AppWidgetHost、媒体/音频/日历/网络遥测、各类实际布局和恢复未验；复杂 View/Widget 生命周期剩余。|
|F05 工作台/任务/分屏/Dock|部分：任务 reflection/AndroidRepo、纯 TaskListDomain（running/recent按包合并、ext优先、top/freeform/split flags、最大10）与旧 Parcel 输出；应用规则CSV、split rect 主机黄金。|任务移动/重启/退出、Dock/Launcher/StageTransition、分屏完整 session 与原快照所有权仍经旧引擎；实体任务/布局待验。|
|F06 输入/触摸板/光标|部分：同一 mirror geometry 映射、原按钮语义；无有效legacy/stock未证实/目标失效时 fail-close，display lock+lease fence保护正在处理的输入及多个延迟回调；仅移除记录的 owned descriptor，失败保留，release/CANCEL不主动转向新屏。|v1无client generation，旧事件到达**新会话之后**不能识别来源；需完整 v2 session-bound input/action、Touchpad/Side/Accessibility/InputService分层；实体键鼠/拖动/滚轮/释放/撤权/OEM注入未测；其他进程 association 所有权不能凭旧API证明。|
|F07 主屏保护/系统权限|部分：仅旧 accepted path dim；journal fsync+atomic、兼容3列可追加applied level，恢复冲突检查、有可见设置读回才清、失败留存、拒symlink；daemon拒绝时撤销本地overlay，Presentation不主动请求特权。|设置level读回不是物理亮度观测；真实黑屏/锁屏/kill/撤权/恢复/系统快捷未验，跨进程旧全局设置完整恢复 journal未完成。|
|F08 设置/迁移/诊断|部分：旧8列CSV（启动mirror=0）、app mode1/2/512条、v340 preset迁移、颜色/ratio/slot/memo/speed/Dock、文件原子写，主机fixture通过，不跨包读私密配置。|完整 schema version、后端偏好、新/旧所有 prefs、统一结构化脱敏日志、实际数据升级/撤销未完成；旧日志导出前须审查。|
|F09 生命周期/多候选/错误|部分：ID reuse/代际、已挂窗口同实例 FPS/geometry 更新不重建、chooser 同 Adapter实时刷新、selection重读、lease fence、own VD退休/失败重试，关闭监听。|实际Android窗口/快速事件重排/daemon death、旧任务/Widget/输入完整session epoch未完；30循环/30分钟及真实恢复/可见帧待验。|
|F10 完整重构/构建/安全|部分：54迁移文件导入门禁+4负例；实际 daemon 同API编译、Helper全APK、独立fixture；旧36 dispatcher源码保持，新 v2 Controller/Service/Domain/Repo；独立cert pin/hash；CI仅无签名。|**整仓四层未达标**，旧 giant classes/跨层静态调用尚未全部拆、没有完整旧bytecode gate；36实际IPC bytes/权限/错误/设备黄金待验；禁止发布/自动合并。|

## 3. S0–S5 分阶段独立交付

|阶段|当前完成证据|剩余关闭条件|
|---|---|---|
|S0 冻结基线|固定 SHA、旧 daemon 同 JDK21/API37 javac、源定 36 branches、side mode/CSV/task flags 黄金。|没有原始整 APK+同设备实际功能/性能黄金或旧 Android Parcel 对照。部分。|
|S1 纯值/组装/安全身份|独立包/进程/socket/文件/pin/JAR stamp，多个四层 typed DTO，AGENTS。|activation/配对全量拆分、实际独立签名/升级/并存；部分。|
|S2 发现/Public Presentation|主链代码、独立入口/实时chooser、挂载窗口同实例更新、owner registry、非本应用 fixture 编译；主机policy通过。|目标屏和 fixture 真实可见/画面、双屏与热插拔、权限/OEM、偏好；实机待验。|
|S3 legacy projection/session/config|VD owners、target pinning、v2、failed request guard、settings、task list、亮度journal、lease fence。|旧隐式投影/系统mode/Task action完整迁移与旧物理设备行为，部分。|
|S4 input/task/mirror/UI/restore|镜像几何、association、任务list、4渲染器、prefs/poll、主屏保护。|全量输入session v2、Widget/Task/Telemetry/Overlay/Compose与系统恢复所有权；部分。|
|S5 full gates/integration|主机、实际编译与制品、局部gate、CI、fixture、此验收清单。|全量旧代码 architecture/bytecode 与真实Android Binder/window、物理屏、旧功能与恢复、性能。未完成。|

### 3.1 剩余明确文件、职责及落地顺序

1. `bridge/src/com/extbridge/daemon/SkyBridgeDaemon.java`（6264行）：原兼容入口、36 Binder dispatcher、安全/bootstrap、SurfaceControl/BLAST/Mirror Surface/physical mode 反射、config rebuild、任务启动/移动/分屏/snapshot、input injection/capture、系统settings。已迁出 Display catalog/lease/v2/VD manager、settings/rules、brightness journal、任务list/flags/query/reflection、shell runner、mirror geometry。下一步把 projection/restore、task action 和 snapshots、input state 与 system-control adapter 分成 `repo/manager/projection`、`repo/manager/task`、`repo/manager/input`、`repo/manager/control`；domain typed state，service唯一lease编排；旧36 binder仅编解码和进service。须真实旧设备 golden 后分小步进行，不把旧巨类改名字当重构。
2. `helper/src/com/extbridge/helper/sky0458/BridgeService.java`（6400行）：Android FGS仍管理Dock/Task panel/窗口、Widget host/mount、stage transition、cursor/edge/capture、媒体音频日历网络、本地metric、系统快捷/blackout。已迁四View、prefs/旧poll、Presentation controller。下一步 WindowLease、Dock/Task、WidgetHostRepo/TelemetryRepo、CaptureController/Restore UI，旧静态面只做薄适配。
3. `BridgeClient.java`（约1271行）、`BridgeProvider.java`、`ControlReceiver.java`：旧 raw v1、Binder death、socket/Provider跨静态入口；拆 codec/transport/auth ingress，保留实际36 Parcel黄金，v2 input/action携 epoch/generation/request sequence。
4. `AdbBootstrap.java`（约1255行）、`ShizukuBootstrap.java`（362）、`AdbPairingReceiver.java`：发现/配对/凭据/通知/shell staging混合；抽 ActivationService/ConnectionSessionService、确定取消/重试预算/唯一实例，ADB IO和授权适配入repo。
5. `MainActivity.kt`（约2520行）、`LauncherActivity.java`（1000）、`TouchpadActivity.kt`（995）、`StageTransitionView.java`（645）、`SideControlActivity.java`（544）、`SideMouseCaptureActivity.java`（244）、`HyperUi.java`（488）、`NavAssistService.java`、`ui/MainSheets.kt` 等仍有旧控制器直连/状态组合。逐一迁 controller/service/model，View只展示/上报，不改变合法行为。
6. 最后强制全仓源码/import/构造/actual-call、bytecode architecture gate；现在 check-architecture.py 只涵盖迁移部分导入和4反例，不能把存量当新增豁免。真实 Android fixture/物理旧设备逐项独立验收；无设备保持 BLOCKED。

### 3.2 明确安全差异与待审假设

- 公共 Presentation 自己窗口，不启动shell、任意第三方Activity、不请求额外悬浮/亮度/全局系统注入；独立launcher和原控制台入口。窗口创建不等于外屏真实画面。
- 旧 hidden API 与 Surface transaction accepted 只表示请求提交。初始化失败、reassert拒绝停止，不无限重试；用户重新选。旧 NATIVE_MIRROR_STOCK 显式未验证fallback，不能用于未经确认的输入；设备兼容待审。
- OFF/DOZE/拔除/切换/epoch失效不转向他屏，同实例ON保留选择。旧 code/字段仍保留，但 v1 跨新会话晚到 request 尚不可彻底识别，需 v2完整session控制。
- 从全量设备清关联收窄至本进程记录；失败 retained/no retarget。不声称能读回其他进程关联。旧主动 reset-all 事务33仍保留，fork冷启动不扫描重置其他App。
- 亮度旧3列 journal 可选第4列 applied level；后续可见变化不覆盖，失败留journal；logical settings不是物理亮度证据。
- Own VD pending/active/retiring/retired，name仅隔离嫌疑不定身份；反射uniqueId不可读时依赖remove/可见 identity，漏事件+同名同ID待设备实证。两套特权控制器不得同时运行；正式fork pin须用户另批准，不读取官方私密数据。

## 4. 实际验证及独立验收入口

### 4.1 主机/编译

- 最终代码 `fb05cc011028e5d49178b1fd72b6b4648dd4a44d`。`bash scripts/test-policy.sh`：**47 catalog/选择/几何 + 36 legacy/policy = 83 个主机检查点**；54迁移文件导入 gate、4故意反例、旧36 Binder branches source parity（只归一类/包名）。不是下述83项完整真机测试过关。
- 官方 JDK21 21.0.13.1+2 依据 Adoptium metadata 校验 SHA256；Gradle9.7.1 pinned SHA256 `acd53f1edaf02f1a8ff99879f8a34b302661a057d9b063ae9e35b552f804d20a`；官方SDK Platform37.0 r02、Build-tools37.0.0 校验 metadata SHA1；平台JAR SHA256 `bf1b4387cc7ca94fc6ef684f040d9d16fbf16248e181819f020736ea2053f177`。本地默认 JRE 无 javac；补官方JDK/SDK；最新版SDK manager委托CLI网络失败，使用官方19.0校验包。
- 以 javac --release11 + D8 --min-api30 编译实际daemon/common；完整Gradle :helper Kotlin/Java/R8/lintVital APK；badging 两 launcher、fork appId/version/target35；APK内 JAR 与构建JAR逐字节一致；apksigner判未签（预期），独立fixture unsigned build。真实安装/真实画面未执行。
- **最终固定证据**：最终本地冻结代码构建成功（Gradle 1m06s；49 tasks，14 executed/35 up-to-date；daemon javac/D8、helper Kotlin/Java/R8/lintVital、fixture、badging、pair cmp、unsigned预期拒签成功）；本地 APK SHA256 `2d1ed0618db8905fe3d0b411e5bb02f65cbe4e2ebda78d2d7e3e4de992057673`，JAR `17cf221a476cd0fc2e99153d88fbfcd0c2f6846521818cfed4e4706304458163`，fixture unsigned APK `16d426e3239ec61d688040c216cd6b44a7f5c5e0dfc7f09248fae699df0fd092`；[GitHub Actions 52876720478](https://github.com/sky0458/ExtBridge/actions/runs/52876720478) exact code SHA fb05cc01，completed/success，job 163695237649，83 host检查+54文件/4反例+36 Binder source parity、官方SDK下载校验、完整 unsigned helper与fixture、APK identity及paired JAR均success；远端 clean Gradle BUILD SUCCESSFUL 2m38s，JAR SHA256同本地 `17cf221a476cd0fc2e99153d88fbfcd0c2f6846521818cfed4e4706304458163`，跨环境逐字节hash一致；apksigner故意验证 unsigned 失败（预期）。
- 已观测 CI 7244f3fe run [52875810210](https://github.com/sky0458/ExtBridge/actions/runs/52875810210) host gate成功，SDK步骤失败 `sdkmanager: command not found` exit127，APK验证跳过。已推441e58b7显式下载/校验工具、安装平台/构建工具、校验路径、独立fixture编译。不可用旧失败或 queued 代替最终CI结论。

### 4.2 真实独立 fixture 步骤（先取得授权）

1. 核对SHA、工具链；执行 `bash scripts/test-policy.sh`、`bash scripts/build-unsigned.sh`、`bash scripts/build-presentation-fixture.sh`。后者是单独 test-only `com.sky0458.extbridge.fixture`，不属于生产 `:helper`。
2. 实际测试签名需所有者另批准独立key，pin注入 `EXTBRIDGE_FORK_CERT_SHA256`，同次生成APK/JAR；错误 pin/UID/provider owner拒绝；正确签名与同签升级实际测试。当前未签制品不可安装/发布。
3. 合法授权的测试机，Fixture App ProducerActivity 手动 Create public Presentation-only fixture，public VirtualDisplay PUBLIC|PRESENTATION|OWN_CONTENT_ONLY，实际 ImageReader surface，无隐藏API/MediaProjection/屏幕采集权限。两App保持分屏活动；App展示分配 ID，preview 展示真实像素、不保存或伪造画面。系统拒绝或其他App看不见记录 DENIED，不是正例。
4. ExtBridge独立“外屏选择”（不激活daemon、不授overlay/注入）或原控制台选同ID。确认真实公开类别、独立第三方 owner、非type2（不能只凭名称），外屏/fixture preview 出现同ID文本和彩条非主屏镜像。另真实OPPO接入方式须人工确认与实测，不能用fixture代替物理屏/完整DeX。
5. **D14**：fixture点 Resize，使同 VirtualDisplay resize 1280×720↔960×540 / DPI160↔180，先新建compatible ImageReader Surface再 resize/setSurface，保留ID，失败回滚/释放。实际 preview、挂载窗metrics同instance更新，chooser打开时同一Adapter live更新，旧gen点击拒绝；refresh-only需合法真实档位/设备，逻辑FPS刷新文本而不是重建/截断旧手势。旧DisplayListener + watchdog覆盖API36；物理面板/刷新率不作未观测声称。OS主动dismiss记真实结果；当前未上机。
6. Release、重复Create、同ID reuse、两个候选及旧type2与两个own VD共存。验证没有误选自己/自环，拔屏旧输入冻结，主屏恢复。至少30次热插拔、10次异常、30分钟闲置与连续输入，记录时间、资源、真实Frame/输入。
7. 所有真实操作须授权。记录设备型号/OS/API/ROM、安全补丁、屏接入方式、category/flags/type等可观察字段、真实画面与权限、恢复、APK/JAR SHA，日志脱敏。不同OEM/许可差异保持 BLOCKED，不提拔到默认屏或新增特权。

## 5. 设计全部用例：独立验收勾选

以下按固定设计 §10.2 原始用例逐项列出。H=有主机/源码局部证据但完整测试待做；B=已真实构建，相关签名/真机仍待；P=必须进一步真实Android/物理或尚未完成接口/行为回归。所有用例不勾选；验收者填实际结果、代码/制品SHA、测试机、证据、PASS/FAIL/BLOCKED。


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
|B04|H 部分；真实验收待做|跨层/同层、反射/Android types/构造依赖及旧静态 facade违规 fixture|门禁实际拒绝并 CI失败，源码+bytecode；F10|

**共 83 个设计验收用例，均未勾选全量真机验收。**

## 6. 合并与签名发布硬门禁（当前全未关闭）

- [ ] 83 条独立验收实际结果与证据完整；尤其 D02/W07 非type2真实画面、D06/D07/D08 自有排除、D14 刷新/几何分离、L00/L01 旧物理DeX/镜像、I/R 主屏输入/恢复。
- [ ] 用户所需基础 Presentation 或完整独立桌面明确；后者没有合法能力证据不能列已实现。
- [ ] 旧巨类剩余职责迁完，源码/actual-call/bytecode全量 gate 与行为 regression 通过。当前54文件迁移 gate 不满足此条。
- [ ] 批准独立fork证书、实际错签/同签升级、真实 Android IPC 36 code黄金及旧配置迁移，无授权不得安装或签名发布。
- [ ] 安全行为差异独立审阅：不抢屏、无效输入fail-close、owned association、stock未验证禁注入、journal/readback；安全失败时无资源残留、主屏真实可交互。
- [ ] 用户批准最终合并与发布，独立验收员提供可追溯证据。当前只代码/文档推进，不自动合并/部署。

### 6.1 后续完整迁移是否可继续

**可以继续在同一 `feat/presentation-refactor-v0.1` 分支以独立小提交进行；不需要等待所有硬件才做架构工作。** 保留当前已验证代码 SHA 与此 handoff 作为不可变阶段基线，后续每个 commit 重跑主机/全 APK/fixture/CI。优先把旧实际源码可机械提取的只读数据查询、codec/DTO、Activity/overlay纯渲染与明确 repo 适配进一步拆出，借助 host fake port/真实浮点和任务规则 golden 保持行为。再把 `SkyBridgeDaemon` 的旧静态状态按投影、任务、输入、系统恢复、信任/IPC 收敛到独立 owner；`BridgeService` 类按 Window/Dock/Task/Widget/Telemetry/blackout 拆；逐个 old facade 只代理邻层，建立逐包全量依赖扫描 + bytecode negative fixtures。该结构迁移本身并非因没有物理设备而停滞，可以直接继续编码/编译/主机回归。

**真正的剩余难点**：旧两巨类静态状态与几十个异步路径共用 Android 隐式 SurfaceControl/WindowManager、输入关联及亮度/任务系统资源；迁移成 service/domain/adapter 时需先冻结可复现的各旧 observable behavior 和 ownership 约束。将共享可变状态直接复制进多个 service、跨层透传或盲改 hidden API 会破坏既有手势/窗口/恢复，不能为降低行数代价冒充原行为一致。旧实际 Binder bytes、Android Presentation跨进程权限、OEM物理接管、系统输入与恢复无法只靠JVM观察，须设备/签名独立验证。对于纯结构迁移先补替身测试再做；只有确需真实系统操作才能证实的行为门禁等待授权硬件，而不是将实机作为全部代码架构进展的阻断理由。当前结论：P0发现/基础Presentation代码与多项明确 legacy 纵切已落地；**原始完整重构目标仍未完成**。

推荐后续独立提交序列：
- T1：旧 v1/Provider/ControlReceiver/ADB/Root/Shizuku 的 ingress/类型化 repo 与 activation state machine，保留语法/权限/旧36 code，补假的合法wire/取消/重复op test；先不做发布或连接。
- T2：Projection Surface/VirtualDisplay/WMS/config 资源 owner → 4层，typed generation 与能力/可见证据分离，mock adapter 验证 add/release/failure/retry；随后独立真实旧type2，对比状态与 frame。
- T3：Task action/split/snapshot 与 actual task scope、InputSessionService/v2 带epoch/ID/lease/input sequence，主机负例错目标和按键释放；实体键鼠待独立设备。
- T4：Helper Window/Dock/Task/Widget/Telemetry/Launcher/Compose/Touchpad 迁入组件，原渲染/布局保持，主机数据golden + APK/Robolectric可先验，物理设备最终核。
- T5：去除巨类剩余共享可变状态/直接越层调用，完整 architecture/actual-call/bytecode gate，跨模块integration，最后真实83项和发布独立批准。

## 7. 固定源码索引

- [Daemon](https://github.com/sky0458/ExtBridge/tree/fb05cc011028e5d49178b1fd72b6b4648dd4a44d/bridge/src/com/extbridge/daemon)
- [Common](https://github.com/sky0458/ExtBridge/tree/fb05cc011028e5d49178b1fd72b6b4648dd4a44d/common/src/com/extbridge/common)
- [Helper](https://github.com/sky0458/ExtBridge/tree/fb05cc011028e5d49178b1fd72b6b4648dd4a44d/helper/src/com/extbridge/helper/sky0458)
- [Host tests 与独立实际 fixture](https://github.com/sky0458/ExtBridge/tree/fb05cc011028e5d49178b1fd72b6b4648dd4a44d/tests)
- [Build scripts](https://github.com/sky0458/ExtBridge/tree/fb05cc011028e5d49178b1fd72b6b4648dd4a44d/scripts)
- [最终 CI Workflow run 52876720478](https://github.com/sky0458/ExtBridge/actions/runs/52876720478)
