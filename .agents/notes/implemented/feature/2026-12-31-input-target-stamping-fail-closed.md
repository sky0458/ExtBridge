# 非默认屏输入必须能明确标记 displayId

- 日期：2026-12-31
- 范围：原设计 P0 F07 非目标输入拒绝/选中 lease 安全。执行已授权的设计安全边界，不增加系统权限或设备能力。
- 旧静态证据：原 Android `invokeInjectInputMode` 对非负 target，在 `sMSetDisplayId == null` 时仍可能直接调用 `sMInjectInput`。若 ROM 缺失此隐藏 API，可能未标记目标、走默认屏；这是源代码推导的风险，未在真实设备复现。
- 决策：`targetDisplayId>0` 且无可用 stamp method 明确失败，返回旧失败类型 -2 / 日志 `EXTBRIDGE_INJECT_DISPLAY_ID_UNAVAILABLE`，不调用 Android inject；合法 target0 原行为不变。每次 invocation 捕获同一 stamp 方法，避免先检查后读取不同引用。已有 setter 抛异常时沿用旧拒绝及 mode 0 fallback，任何实际 fallback 仍需标记同一个明确 target，不能回落到默认屏。
- 依据：用户已批准的 Presentation 重构设计要求禁止旧输入、非目标输入和不具备能力时猜测接管；协调确认该 fail-closed 修复在本次执行范围。
- 实现：`InputTargetDomain`、`AndroidInputEventRepository`、`InputEventGraph`，实际旧事件构造与 recycle 源 golden。测试 `InputTargetAdapterTest` 使用隔离 host Android stubs 驱动真实 adapter 代码（不含系统调用），覆盖 missing setter target>0 无调用、target0 旧行为、正确标记、setter 抛异常、原 mode fallback 与非法负 target。
- 实机验收：未完成。独立测试在受支持的 ROM/实际 USB-C 等已知测试组合上记录目标屏、实际触点、失败/拒绝、控制台错误码；不接入未获授权真实设备，不用 host mock 声称错屏已复现或修复实机。

### 后续实际键盘/ASCII 路由补齐（T5y）
原已批准的「非默认目标无法显式标记即拒绝、不回落默认屏」现在覆盖同一个实际 event adapter 的详细结果、键盘按下/抬起与 ASCII 转换：
- 一次 non-default stamp 不可用或反射失败时，不向默认屏发事件，不向后续文本后缀/抬起继续注入，不调用 Back 的 shell fallback。
- 只有已显式标记目标的旧 Back 注入失败保留 cmd input -d <同一目标>；合法 display 0 原 Back/ASCII 行为保留。
- 不是新权限或新的系统接管能力。真实 API/OEM 的反射结果、键/鼠/触屏联动仍需独立设备验收。
- 隔离 host 采用真正 AndroidKeyboardEvents / AndroidInputEventRepository 编译配合明确 host-only stubs，11 项键盘/显式目标验证；旧 6 项 input adapter guard 继续通过。
