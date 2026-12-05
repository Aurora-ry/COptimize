# C优化 1.6.0

这一版修的是一个会直接让功能失效的问题。

## 内置模块之前是空壳

1.3.0 起「模块」页就有一个「安装模块」按钮，但它去 `app/src/main/assets/performance-module` 解包，而这个目录从来没被创建过 —— 点下去只会得到「解包失败」，随包模块等于不存在。

现在的做法换了：模块本体就用 StatusC17 随包带的 `core-c17/assets/performance-module`（`module.prop`、`customize.sh`、`service.sh`、`action.sh`、`bin/c17cached-*`、WebUI 全套都在），安装/重装/移除/立即优化统一走它自己的 `RootPerformanceModule.submit(...)`：打包成 zip → root 解到 `/data/adb/modules/c17_performance` → 清掉旧的 `c17_resident_cache` → 重启后 `service.sh` 接管。

模块本体只有一份，不会出现「APK 里写一个版本、模块目录里是另一个版本」的情况。

## 模块页重写

- 状态行显示 C17 给的 `homeStatus()`：未安装 / 待重启 / 已安装 / 已激活 / 待更新 / 已停用 / 待卸载
- 显示模块管理器（KernelSU / APatch / Magisk）、模块版本号、安装目标路径
- 新增「立即优化一次」，手动触发系统界面预编译，不等息屏与充电条件
- 新增「模块运行情况」：本机状态、核对进度（已核对多少组件）、常驻缓存命中情况、上次没跑完的原因（温度、电量、锁、超时等原文说明）
- 「重启系统界面」仍保留，只做 `killall com.systemui`

## 模块显示名

模块 `module.prop` 的 `name` 改成「C优化 性能模块」、`author` 改成「C优化」，WebUI 的标题与页脚同步换掉，`id=c17_performance` 保持不变 —— 上游的 `valid()` 是按 id 认模块的，改 id 会让状态检测全部失效。

## 其它

- 桌面图标可直接打开，LSPosed 里仍按 `MODULE_SETTINGS` 进入同一界面
- 关于页：整合说明 + 三条鸣谢 + 许可声明
- 功能列表：分组与行样式全部走 ONextBox 的组件，分隔线改行内 `hasDividerBelow`
- C17 数值项按 `Float` 写入，滑块 0.1 吸附

## 仍未解决

- 没有 ColorOS 真机，LSPosed 激活、设置页注入、Hook 实效、模块写入都只做到构建层与静态验证
- 三套上游界面代码仍在包内（`exported=false`、无入口），彻底剥离会牵动其资源与导航
- StatusC17 的颜色/字体/图片三类需要资源选择器，暂未提供编辑入口