# 2026-12-31：Presentation 发现、单活动输出、独立 fork 身份

- 所有者在审阅设计提交 `0cffad0e` 后指示「子龙听令，执行」（北京时间 08:37）。这是开发授权，非真实设备安装、签名发布、root/OEM 特权授权。
- 采用设计 P0 推荐：公共 Presentation 与旧 type2 路径分开，单活动输出、多候选手动选择；已有唯一可信 type2 自动选择；拔除、ID 重用、进程 epoch 变化后不把输入自动交给其他输出。普通 Presentation 使用自家非焦点窗口，不声称第三方桌面或镜像。
- fork 包名 `com.extbridge.helper.sky0458`、版本 `3.5.6-fork.sky0458.1`、daemon `com.extbridge.daemon.SkyBridgeDaemon`、socket `com.extbridge.daemon.sky0458.ctl`、运行文件 `/data/local/tmp/extbridge_sky0458*`；独立 pin，未获正式证书参数不激活。旧 upstream Binder descriptor/36 transaction 保留，v2 100–102 协商增加；设置只读本 fork 路径。
- 安全差异：自有 VD 排除创建 pending、ID 注册及 name quarantine；旧全设备 input association 清除收窄为本进程记录的 owned descriptors；启动不再扫描和重置其他 App 的兼容覆盖，旧用户主动 reset-all 事务 33 保留。切换/清理优先旧 lease；无 legacy 输出时不执行旧镜像输入。D14 geometry 与逻辑 refresh 独立；watchdog 补足旧版 listener/API36 refresh-only 差异。
- 验证等级：代码与主机测试/构建另见验收报告；真正设备、签名、系统 restore 仍未验证，不表示完整重构全部旧组件完成或实机通过。
