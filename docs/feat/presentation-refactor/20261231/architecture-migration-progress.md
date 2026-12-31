# ExtBridge Presentation 重构增量迁移进度及独立验收补充

**状态：阶段性已交付，完整四层架构仍未验收通过。** 本文补充 [P0 独立验收与剩余工作清单](acceptance-and-remaining-work.md)，不覆盖原 F01–F10 与 §10 的 83 个独立验收项目。业务保持基线是 [fork main ee4eca4b](https://github.com/sky0458/ExtBridge/tree/ee4eca4b793311d1f41e10fb0c38b0ba3155e369)，授权设计为 [0cffad0e](https://github.com/sky0458/ExtBridge/blob/0cffad0edaab4287c772b4e8cc15ed78b9c6c030/docs/design/20261231/presentation-refactor-requirements.md)，结构参考 [oppo-pad-mini 17c43667](https://github.com/sky0458/oppo-pad-mini/tree/17c43667a5b1abd79f2ca4033b07543d73566345)。执行范围是用户已批准的 P0 与可逆结构迁移，不含实机安装、签名、部署或合并 main。

## 1. 固定交付与 CI 证据

开发分支 `feat/presentation-refactor-v0.1`，所有代码按节点独立提交，保留旧节点。下方 host 数量是自动化断言数，不是物理设备测试数。实际 APK 编译均使用 JDK21、API37、D8 与 Gradle/R8，嵌入的 daemon JAR 字节一致，独立 fixture APK 仅编译。各节点均使用独立 fork 身份，**未签名，未安装至任何设备**。

| 节点 | 固定提交 | 远端 CI | 实际推进 | host 断言 |
|---|---|---|---|---:|
| P0 | [fb05cc01](https://github.com/sky0458/ExtBridge/commit/fb05cc011028e5d49178b1fd72b6b4648dd4a44d) | [52876720478](https://github.com/sky0458/ExtBridge/actions/runs/52876720478) 成功 | 公共 Presentation 发现、选择、实例生命周期；旧 privileged 路径隔离和 fork 安全 | 83 |
| T1-a | [47f43dbb](https://github.com/sky0458/ExtBridge/commit/47f43dbb71cbdb6d4e55bcd984958d2988c94a0b) | [52879562523](https://github.com/sky0458/ExtBridge/actions/runs/52879562523) 成功 | 无线/root/Shizuku 真实激活流程、mDNS、偏好、Binder connection lease、状态解码 | 126 |
| T1-b | [b91c10d2](https://github.com/sky0458/ExtBridge/commit/b91c10d2e01c66fb78e87764bca842c2435b4a0c) | [52880415303](https://github.com/sky0458/ExtBridge/actions/runs/52880415303) 成功 | 客户端全部 39 个旧 raw wire 方法按职责入 repo，daemon 10 个输入 opcode 实际走分层 | 141 |
| T2 | [86956bb3](https://github.com/sky0458/ExtBridge/commit/86956bb3471878dbeab294a757e8ffba5a11eef9) | [52881179943](https://github.com/sky0458/ExtBridge/actions/runs/52881179943) 成功 | 显示 mode 状态机、恢复顺序、报告模式择优；8 个输出 opcode 包括 31 字段 status/99 shutdown | 181 |
| T3 | [5a40a8fa](https://github.com/sky0458/ExtBridge/commit/5a40a8fa25e0f3d14165d80e1fb7a64b06abafc0) | [52881806767](https://github.com/sky0458/ExtBridge/actions/runs/52881806767) 成功 | 剩余任务、应用兼容、分屏、系统/遥测、图像 18 个 opcode 分层，36 个全部迁移 | 210 |
| T4 | [1459f6a0](https://github.com/sky0458/ExtBridge/commit/1459f6a031c42d1218fd59c8fcc32b14a3edb019) | [52882569750](https://github.com/sky0458/ExtBridge/actions/runs/52882569750) 成功 | Helper overlay 状态机、Dock、主题与 Compose/View 组件、输入 capture epoch/worker ticket；真实 classfile 审计 | 249 |
| T5-a | [a55f6a0c](https://github.com/sky0458/ExtBridge/commit/a55f6a0c310698c04806966080fe4002e8e08ee1) | [52883214570](https://github.com/sky0458/ExtBridge/actions/runs/52883214570) 成功 | verified UID/cert 策略、7 个真实 Helper transport bodies、3 个 Surface 反射例程/78 条实际调用 | 264 |
| T5-b | [b3b27237](https://github.com/sky0458/ExtBridge/commit/b3b27237dc4d76e7e0b48bd5fd2ecc6e68ad0f63) | [52883693308](https://github.com/sky0458/ExtBridge/actions/runs/52883693308) 成功 | wallpaper repo、Helper local metrics 与 blackout 申请/旧拒绝回调隔离 | 278 |
| T5-c | [0d909b3c](https://github.com/sky0458/ExtBridge/commit/0d909b3c252d400203795728d0d7b153fd664b1b) | [52884203846](https://github.com/sky0458/ExtBridge/actions/runs/52884203846) 成功 | 19 个实际 VD/Surface/BBQ/镜像层句柄私有 owner，释放顺序，独立黑屏窗口与图标标签缓存 | 278 |
| T5-d | [370f7ac5](https://github.com/sky0458/ExtBridge/commit/370f7ac5d6c28c4b4c153ab52ee9f0aa7f63441f) | [52884556721](https://github.com/sky0458/ExtBridge/actions/runs/52884556721) 成功 | 实际桌面/mirror/sidebar/cursor 7 组创建/fallback 方法入 owner，保留原旗标及独占资源注册，完整本地编译 | 278 |
| T5-e | [444aa8dd](https://github.com/sky0458/ExtBridge/commit/444aa8ddcbdad63601de2345280f965c9158a54c) | [52884930139](https://github.com/sky0458/ExtBridge/actions/runs/52884930139) 成功 | mirror clipping、desktop Matrix transform、reassert 平台所有权；旧选择 lease guard 保留 | 278 |
| T5-f/B04 | [2a0907a1](https://github.com/sky0458/ExtBridge/commit/2a0907a1608b1f13eacdfd66dc73caccfe011889) | [52886199881](https://github.com/sky0458/ExtBridge/actions/runs/52886199881) 2026-12-31 10:30 CST 查询时运行中 | Helper 42 客户端调用完整 inward 路由与真实 Application 早期组装；B04 真实 repo 子层/组件 owner 门禁与依赖修复 | 320 |

## 2. 已实现边界及新增验证

### 2.1 T1：激活、IPC 与信任边界
- 原 `AdbBootstrap` 大约 1255 行降至 355 行；真实业务请求进入 `ActivationRunService`，以单活动 worker、attempt epoch、终态、取消处理 UI/stale callback。配对成功与可信 Binder 连通分别表示。
- `ActivationFlowService` 经 Wireless/Privileged Domain 及 typed ports 访问 Android IO，保留私有 ADB server、原 USB/无线/Root/Shizuku 互斥激活路线与验证顺序。仅本机数值地址可进入本地连接判定；拒绝缺失 SHA、日志隐藏配对码。停止仅能取消本地未发出的工作，不承诺撤销已由远端执行的命令。
- `BinderConnectionRepository` 管理现有描述符、进程死亡、socket、listener；旧 binder death/失效探测不清新连接。v1 status 可选尾部保持，必需字段截断不宣称连通。Peer trust 仍验证现有 fork pin 与当前 helper UID，原 5 秒同 UID 缓存；错误/空 pin 拒绝。公共 Presentation 无需获得这些 privileged 权限。
- 客户端 39 个旧直接 Parcel 方法分别放入 Input、Display、Task、System、Graphics、Transport 仓储；以固定 T1 树 `cc485ce8` 为 golden，只有 DTO factory 与静态限定符规范化。旧 UI Java/Kotlin 调用入口仍兼容。

### 2.2 T2/T5：显示识别、投影与恢复
- `LegacyProjectionDomain` 执行旧 mirror/desktop 模式状态机，使用动作端口实时读取 cleanup 后的资源事实；FPS 单变更不强制 geometry/VD 重建，仍发送旧刷新通知。
- `LegacyRestoreDomain` 执行 lease 失效、主屏亮度、旧手势释放/本地清除、输入解绑、资源解绑释放、分屏与全局设置恢复。保留旧系统调用的异常处理及原重建/拔除差异；真实 Windows/Surface 释放失败仍需设备验收。
- `NativeModeDomain` 仅择优平台报告模式，保留旧 49.5Hz、120Hz 分数封顶、0.2Hz tie 规则，不把报告模式推断为物理链路。
- `AndroidSurfaceTransactions` 独立真实旧非 SDK Method discovery/调用，并通过 78 条实际调用顺序 golden。无新增 hidden API/权限。
- `AndroidProjectionResources` 私有 19 个实际句柄；创建与清理依然在旧 display lease 锁内、使用原 OwnedDisplays/VirtualDisplayResources 防自环注册。原 BLAST/SurfaceTexture fallback、side 两组 flags、旧资源释放失败保留处理；不存在将已编译的操作解释为设备可支持的结论。

### 2.3 T3：完整旧 v1 IPC 与平台适配
- 36 个原 Binder transaction 10–44、99 按 Input、Output、Task、System、Graphics 五个 controller 分发；`BridgeBinder.onTransact` 保留 caller trust 与 descriptor enforcement，再进行 v1/v2 分发；未增改 v1 transaction 编号、flags、协议协商与可选尾部设计。
- 36 个 opcode 请求读取/响应写入字段形状 golden + 真实 pure service/fake repo 测试；不能把它当真实 Android Binder 回环或旧对端集成的替代。
- 15 号 status 31 字段原顺序/类型；16 号旧 5 字段/可选 rotation；23 号任务行/flags；35 号 13 字段 split；26/39 系统与遥测；99 号 cleanup→reply→schedule exit。部分 status 从旧的逐字段写入变为先收集同一份 DTO，再按原序写，仍需并发真实设备 comparator 验证观测一致性。
- 44 号 snapshot 真实 Android repo 保持 bounds、HardwareBuffer、JPEG fallback 与 finally recycle/close 源码 golden；synchronous typed sink 保留 marshal 在资源释放前。host 的 hardware buffer 是 mock，不是真实 FD/跨进程 handle。
- 真正 Task/split/fullscreen/app compat 执行、系统动作与 media/calendar 采样的旧 Android 适配仍有待迁移；现有调用走 port，不把它视为整个实现已四层化。

### 2.4 T4/T5：Helper 显示与触控
- `LegacyOverlayDomain` 决定离线/镜像/桌面合法窗口的挂载、更新与撤下；sidebar signature 含几何、权限、widget/preset/memo/theme/ratio，不含 FPS；保持旧 Dock 自动隐藏状态机。
- 独立 `BlackoutDomain` 与 `BlackoutWindow`：确认 DeX 后原屏幕提示/触摸窗口、老双击和 hint timing、串行 dim 命令。拒绝的当前请求清窗口，已过时否定响应不清新请求；off 请求不会被丢弃。真实亮度 journal/恢复仍需实机。
- `CapturedPointerController`/Service/Domain 对旧 motion 输入使用相同 action 和增益；capture epoch 与独立 worker ticket 避免 reset 前旧 queued move/click、旧 finally 与延迟 UI exit 干扰新 capture；已经进入 v1 IPC 的命令不能凭本地 epoch 撤销，须继续执行真实 daemon 代际验收。
- Compose sheets、vector、View tokens、StageTransitionView 已归 controller；UI theme 的真实 SharedPreferences 保持名称、key、默认值。已拆出本地 RAM/网络/存储/亮度数据及应用图标标签缓存，不读取外部用户数据。系统 telemetry 仍使用旧权限。

## 3. F01–F10 当前状态

| 功能 | 代码证据（增量状态） | 独立验收义务 |
|---|---|---|
| F01 激活 | 真实旧四路线分离、证书/UID/私有 socket 及单活动 attempt；原 PC 命令保留 | 实机无线配对/取消、Root/Shizuku/PC 权限、签名 pin、两 fork 共存，不得以 host mock 代替 |
| F02 Presentation 发现 | 公共分类、default/Activity/自有 VD 排除、第三方 virtual 保留 | 实际第三方 producer + physical/虚拟枚举与重连身份 |
| F03 选择与生命周期 | 单活动选择，epoch/generation，OFF/DOZE suspend，原目标回来才复用 | 真实同 ID 重建、拔插、快速 A→B、daemon 重启，不向错误目标继续输入 |
| F04 普通 Presentation | 独立入口/自有窗口与真实渲染 fixture 已编译，普通与 privileged 分离 | fixture 实机 show、原生可见帧、resize/reopen、权限拒绝；不承诺 DeX |
| F05 privileged DeX/镜像 | mode/restore/资源 owner/实际创建与 flags、非 SDK adapter 迁移持续 | 真机控制可用性及黑屏/镜像接管、外屏分辨率/FPS/失败回滚 |
| F06 sidebar/widgets/14 presets | 旧签名、主题偏好、组件、telemetry 分层；实际 Widget/布局还需迁移 | 实机 14 种布局、文字/媒体/时钟、权限拒绝及横竖屏 sidebar 视觉 |
| F07 输入/亮度 | 所有 v1 输入 wire 分层，原 gain/动作、capture epoch/ticket，黑屏请求和窗口 owner，旧 journal | 实机鼠标键盘/撤下旧 drag/释放关联/亮度真实回读，已进入 v1 的请求跨 generation 严格验证 |
| F08 launcher/task/split | 全部旧 wire 字段与 TaskListDomain，旧 app modes 序列、split 响应、snapshot/JPEG 真实 Android repo | 实际 task 启动、切换、双槽、无权限任务拒绝、原窗口模式、截图、Dock 动画；未完全迁移旧 ATM 逻辑 |
| F09 设置/诊断 | 旧设置/偏好，主题、真实 metrics 与 reported mode、纯 Domain 计算；独立视图组件 | 实机原设置读写、重启、权限变化、诊断精确与终端状态 |
| F10 fork 构建/安全 | 已独立 namespace/authority/socket，签名契约，完整无签名 APK/JAR/fixture；源+bytecode gate | 真实 fork 证书 pin 按单独审批签名、旧协议回环测试、安装/升级/回退、同级和反射架构严格验收 |

## 4. 全仓架构门禁与剩余代码

**不允许用通过的增量 CI 代替完整架构验收。**
- `bash scripts/test-policy.sh`：纯 JVM 真实 domain/service/fake port 断言、已迁移包依赖、旧协议与迁移源 golden。T5-f 新增 42 项 Helper client typed route 断言，累计 320 host。
- `python3 scripts/audit-full-architecture.py --require-full`：枚举真实 shipped Java/Kotlin 源（不隐藏存量），严格模式有任何不归层/非法边必须失败。生成 Android R 由实际 Gradle namespace 识别，只允许 app/controller，不是旧模块免责。
- `python3 scripts/audit-compiled-architecture.py --require-full`：完整编译后读真实 daemon Java/Helper Java+Kotlin classfile 常量池与描述符，检查实际依赖，包含真实 javac 负例。不能证明反射和组件级同层调用；需要独立审计。
- T5-f/B04 当前经本地实际编译的统计为 227 个 shipped 源文件、13 个未归层源、0 个缺 owner、0 个已归层可静态识别非法文件；392 个实际 class（daemon 135、Helper Java 199、Helper Kotlin 58），14 个未归层 outer 类（含未迁移 Compose 生成类），0 个缺 owner、其余 classfile 可识别非法边为 0。两个 strict 脚本实际退出 1。**不声称全仓四层达标。**

### B04 独立审查后的实际修正
- 原两审计将 `repo.manager/database` 合并为 repo，不能正确拒绝 domain→具体 manager 或 manager→database / 跨同层 feature；旧报告不得解释成 B04 验收成功。
- 新 `architecture-owners.json` 是逐类业务组件职责声明，不是依赖 allowlist；Repo 根必须实际 interface，manager/database 分开，Domain 仅可调用 contract。同层业务组件只允许同 owner 协作；model/protocol 仍只承载共享值。
- 新增真实 source+Java 编译 classfile 9 项门禁 fixture：**5负例**（manager→database、domain→concrete manager、domain 跨独立 owner、manager 跨独立 owner、具体类藏 contract package）与 **4正例**（domain→contract、manager implements own contract、同 owner domain 协作、同 owner manager 协作）。
- 对旧编译产物实际发现 10 个违规 outer class（以及 3 个缺 owner Kotlin top-level types）；未做白名单，改实际调用：Activation 注入偏好契约和 Binder 读写接口、Captured/Poll 由 app 组装实际 wire adapters、Settings 使用原 DisplaySettings 规则注入、BridgeClient 只留 wire，UI 文案/主题移至渲染 owner。重新编译后 0 可识别非法边/0 缺 owner，但依然 13 源/14 outer 未归层，**完整 B04 仍不通过**。
- 反射、Android Manifest 入口、实际设备生命周期单独验证；不把 lexical/classfile 通过等价为全量运行时证明。

### 明确剩余清单（可在同一分支继续，非全部依赖实机）

1. `bridge/src/com/extbridge/daemon/SkyBridgeDaemon.java`：P0 后原 6264 行降至 T5-e 5228 行；仍承担 main、Shell/Root 启动/单实例 control socket、Display target/lease 配置、部分平台反射、物理 mode 实际设置、VD resize/BBQ swap、pointer/键盘注入与全局 focus、ATM task/split/compat/windowing、系统设置及媒体/日历读取。已分离资源所有权、实际创建/释放/变换/接管适配与 36 Binder wire controller，但须继续把剩余状态与平台行为分别放入对应 repo / domain / app，并对实际调用图和反射入口审计。
2. `helper/src/com/extbridge/helper/sky0458/BridgeService.java`：原 6400 行降至 T5-c 6016；仍有 Android 生命周期/前台通知、Dock/Flyout/任务气泡/分屏 View 构造、launcher host/WindowManager、sidebar 14 widget 的实际组合、WidgetHost、pointer sensor/capture view、动画编排等。域与关键窗口/资源已分开，不是整个巨类已拆；可先按 UI feature 提取真实 owner 与 callback，逐块使用 APK/独立 UI 入口验收。
3. `controller/BridgeClient.java` 已归 controller：原约 1288 行大幅收缩，所有旧 Parcel 读写具体转至仓储，42 入口已接 typed service/domain，真实 APK Manifest 检查 `HelperApplication`，通过 `attachBaseContext` 安装依赖；应用实际进程启动与 Provider 调用前初始化仍待独立实机验收。UI 标签/preset/配色移至独立 UI rendering owner。
4. `AdbBootstrap.java` / `ShizukuBootstrap.java`：实际启动流程和 IO 已剥离，尚有静态 UI façade、通知、permission listener / 生命周期与兼容入口。
5. `AdbPairingReceiver.java` / `BridgeProvider.java` / `ControlReceiver.java`：原组件名/authority/签名权限要保持；把实际命令事件映射、actor trust 与 service 编排完整迁移后，再确认薄兼容入口不再含独立业务职责。
6. `MainActivity.kt`、`LauncherActivity.java`、`NavAssistService.java`、`SideControlActivity.java`、`SideMouseCaptureActivity.java`、`TouchpadActivity.kt`：继续拆分真正 UI 输入生命周期、导航、状态/偏好和 domain service 接口，不能通过简单改包、白名单或忽略旧组件来让 strict 变绿。公共 Android 入口仍保留其兼容行为。
7. 到达结构完成条件后，将源/编译严格模式纳入 release CI 必须成功；补同一层中跨业务模块不允许直调的实际依赖规则、反射契约、Manifest/旧协议/真实 fixture 与设备验收，分阶段无降级。若仅有未归层薄兼容 wrapper，应证明它确实只有兼容入口、无业务行为，不能靠自称 wrapper 放行。

## 5. 独立执行命令及负向验收

```sh
bash scripts/test-policy.sh
bash scripts/build-unsigned.sh
bash scripts/build-presentation-fixture.sh
python3 scripts/audit-full-architecture.py
python3 scripts/audit-compiled-architecture.py
python3 scripts/audit-full-architecture.py --require-full  # 当前仍应返回非零
python3 scripts/audit-compiled-architecture.py --require-full  # 当前仍应返回非零
```

- 独立验收固定某一 SHA，不使用滚动 branch 作为实际测试证据。必须检查实际远端 workflow 的完整步骤与 daemon/JAR 内嵌 SHA，不只看绿色徽章，记录 unsigned 与签名/真实安装独立。
- 验证原 83 项 acceptance checklist；新增 source golden/42 route/host check 数均不是 83 个真实设备 case。针对 stale activate/capture/blackout/old Binder death 与失败恢复提供实际竞态设备 case；不能以 host 上无设备拒绝验证推出硬件行为。对任何实机所见与已授权设计的偏差单独报告、待所有者决定。
- 基础 Presentation 不启动 privileged daemon、不默认授予任何输入/亮度/接管权限；第三方 logical display 可发现，但是否适用 privileged backend 须真实能力验证。未批准的 OEM 支持、隐式权限变更、签名、部署、合并 main 均不得执行。

### 下一轮当前工作及安全说明
- 单独已获设计范围确认的 non-default input stamp fail-closed：原非 SDK `setDisplayId` 缺失时，不允许继续执行 target>0 的 unmarked 注入；target0 合法旧流程不变。已在本地通过真实 adapter + 隔离 host stub 的缺失 setter/错误 target/正确 stamp/原 mode fallback 等 case，待本轮实际完整构建与远端 commit 后记录独立验收。未声称真实设备上出现过错屏。
- 以上状态为固定点的进度交付，后续实现继续推进，不掩盖尚未达到完整需求设计之处。
