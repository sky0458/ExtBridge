# 非默认屏输入必须能明确标记 displayId

- 日期：2026-12-31
- 范围：原设计 P0 F07 非目标输入拒绝/选中 lease 安全。执行已授权的设计安全边界，不增加系统权限或设备能力。
- 旧静态证据：原 Android `invokeInjectInputMode` 对非负 target，在 `sMSetDisplayId == null` 时仍可能直接调用 `sMInjectInput`。若 ROM 缺失此隐藏 API，可能未标记目标、走默认屏；这是源代码推导的风险，未在真实设备复现。
- 决策：`targetDisplayId>0` 且无可用 stamp method 明确失败，返回旧失败类型 -2 / 日志 `EXTBRIDGE_INJECT_DISPLAY_ID_UNAVAILABLE`，不调用 Android inject；合法 target0 原行为不变。每次 invocation 捕获同一 stamp 方法，避免先检查后读取不同引用。已有 setter 抛异常时沿用旧拒绝及 mode 0 fallback，任何实际 fallback 仍需标记同一个明确 target，不能回落到默认屏。
- 依据：用户已批准的 Presentation 重构设计要求禁止旧输入、非目标输入和不具备能力时猜测接管；协调确认该 fail-closed 修复在本次执行范围。
- 实现：`InputTargetDomain`、`AndroidInputEventRepository`、`InputEventGraph`，实际旧事件构造与 recycle 源 golden。测试 `InputTargetAdapterTest` 使用隔离 host Android stubs 驱动真实 adapter 代码（不含系统调用），覆盖 missing setter target>0 无调用、target0 旧行为、正确标记、setter 抛异常、原 mode fallback 与非法负 target。
- 实机验收：未完成。独立测试在受支持的 ROM/实际 USB-C 等已知测试组合上记录目标屏、实际触点、失败/拒绝、控制台错误码；不接入未获授权真实设备，不用 host mock 声称错屏已复现或修复实机。
