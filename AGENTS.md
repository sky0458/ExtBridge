# ExtBridge (Sky0458) 协作规范

适用于本仓。参考 [oppo-pad-mini 固定规范](https://github.com/sky0458/oppo-pad-mini/blob/17c43667a5b1abd79f2ca4033b07543d73566345/AGENTS.md) 与 [已授权的设计基线](docs/design/20261231/presentation-refactor-requirements.md)。保留 MIT、上游版权与第三方声明；不使用 Codex Work 额度。

## 工程与分层
- 一份 APK（原 `:helper`）、一份内嵌 daemon dex JAR；保持既有 Java/Kotlin/Compose，daemon/common Java 11 compatible，API 30+，SDK 37.0/JDK21/固定 Gradle，以构建脚本为准。
- 业务调用 **Controller → Service → Domain → Repo**；同级跨独立业务组件、跨层、反向依赖禁止。`repo` 根是契约，`repo/manager` 与 `repo/database` 分别是平台/存储实现，不可互调；Domain 只能依赖 Repo 契约，管理器实现所属契约，同层同一组件内部可协作。组件归属由 `scripts/architecture-owners.json` 明确声明，不允许把独立业务归为一个泛 owner 来绕过门禁；app 组合注入，Model/Protocol 仅共享值。Controller 接 Android 生命周期、窗口、Binder 和输入；Service 编排事务/取消；Domain 保持纯 JVM 并使用 Repo 契约；Repo 实现 Android 适配、文件、IPC。Model/Protocol 只承载值；app 只组装依赖。
- 新代码与已迁移部分必须通过 `scripts/test-policy.sh` 的层级门禁（含负例）。旧大型组件是明确的迁移债务，不能用其存量作为新增跨层依赖理由；未完成全量依赖迁移时不得声称“完全四层达标”。`scripts/audit-full-architecture.py` 逐仓枚举 shipped Java/Kotlin 源码和可静态识别的依赖；`--require-full` 对未归层、禁止依赖非零退出，不作存量白名单。自完整归层交付起，CI 的命名阻断步骤 `Blocking strict source and compiled architecture (B04)` 必须先后执行两项 `--require-full`，任一非零退出即失败；制品证据脚本也须失败，不得回退为仅报告债务。负例与同级组件门禁必须保留；另独立验证反射和真实设备运行时。完整构建后运行 `scripts/audit-compiled-architecture.py`，枚举实际 daemon Java、Helper Java/Kotlin classfiles 的类型依赖与禁止边（含真实编译负例）；`--require-full` 任一未归层/禁止边非零。不将生成的匿名/Compose 类排除，不以静态字节码门禁代替运行时权限验证。
- 保持现有 36 Binder transaction code 10–44、99 的原始字段、optional tail、flags、权限/错误行为；v2 独立协商，epoch/generation 无效时拒绝，不回退到非授权目标。旧兼容行为差异单独记录与验收。
- 本地 display、发现候选、当前活动 lease、传输连通、能力及真实画面分别表示。Presentation category 不代表物理/HDMI/DeX/全局输入权限。排除 default、本 Activity display、自有 VD 与未确认 ownership；不因 type=virtual 全部排除他人 Presentation。生命周期先注册监听再快照，移除后 generation 作废，release 前清除旧手势，刷新率单变更不引发几何重建。
- 独立 fork appId、包名/authority、 socket、进程、运行文件和标识一致。签名公钥指纹必须由批准的 fork 证书显式配置，错误或空 pin 不激活特权 daemon；不接受官方证书、不读取官方私有文件、不得混用两个控制器。CI 只做无签名验证，禁止自动发布或安装到真实设备。
- 业务资源由唯一会话/实例持有，旧回调不能关新对象，输入只针对旧 lease，必要时本地清除；全局设置只针对本次授权旧功能，基础 Presentation 不触发全局注入/亮度/任务接管。日志不含配对凭据、输入文本或私钥。

## 构建、验收与交付
- `bash scripts/test-policy.sh`；Linux/CI：`bash scripts/build-unsigned.sh`；Windows：`build_v3.ps1`，无签名验证需显式 `EXTBRIDGE_ALLOW_UNSIGNED_RELEASE=1`。
- 原始候选、旧协议、纯 JVM/Android 构建、合法真实 Android fixture、物理设备验收分别报告。任何 mock 不代表真实屏幕、键鼠、OEM 支持或安装结果。必须按设计 §10 的完整矩阵独立验收；尚未满足则报告 BLOCKED/FAIL，不自动合并。
- 决策记录 `.agents/notes/<status>/<category>/YYYY-MM-DD-<topic>.md`；标注所有者批准范围、证据、差异、待确认与回滚。未经批准不连接或安装真实设备，不开启新系统权限，不发布签名版。分支开发，提交使用 feat/fix/test/docs 前缀。
