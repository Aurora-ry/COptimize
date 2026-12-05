# C优化 1.5.0

## 界面换成 ONextBox 的那套设计体系

1.5.0 之前的功能列表是自写的一套 Compose 卡片，观感和 ONextBox 差得远。这一版直接把 ONextBox 自己的 UI 组件搬进来用：

- 主题外壳用 `COUITheme` + ColorOS 17 应用样式，和 ONextBox 的设置页同一套配色与圆角
- 列表项统一用 `SettingsSection` / `SettingsGroup` / `SettingsDivider` / `SettingsToggleRow` / `SettingsCardRow`，分组标题、行内边距、开关样式与 ONextBox 完全一致
- 顶部改成 ONextBox 风格的大色块主视觉卡（应用名 + 版本号 + 三模块署名），下面才是搜索与分组列表
- 弹窗、滑块、底部导航都用同一套圆角卡片，不再混用 Material3 组件

补上了一个真正会导致崩溃的问题：清单里引用了 `com.copt.optimize.CoptApplication`，但类在 `core-lucky` 里，release 的 lint 校验看不到（误报 `Instantiatable`），现在已按实际情况处理，两个构建类型都能出包。

## 数值写入修正

StatusC17 的数值项（偏移、字距、粗细、大小比例等）宿主是按 `Float` 读的，之前统一写 `Int`，会出现「界面改了、状态栏没变」。现在：

- C17 数值按 `Float` 写入，读取同时兼容历史的 `Int`
- 滑块按 0.1 吸附，小数项显示一位小数，整数项仍显示整数
- LuckyTool 的数值项保持 `Int`，不受影响

## 其它

- 桌面出现图标，可以直接点开；LSPosed 里仍通过 `MODULE_SETTINGS` 类别进入同一界面
- 内置 KSU 性能模块仍在「模块」页一键释放到 `/data/adb/modules/copt_performance`，可移除、可重启系统界面
- 功能目录 684 条：LuckyTool 477、ONextBox 207，另有 StatusC17 运行时目录（已滤掉颜色/字体/图片三类需要资源选择器的项）

## 已知限制

- 没有 ColorOS 真机做验证：LSPosed 激活、设置页注入、各 Hook 的实际效果、KSU 写入都只做了静态与构建层验证
- 三套上游模块自带的界面代码仍编译在 APK 内（已全部 `exported=false` 且无入口），彻底剥离会牵动它们的资源与导航，容易引入崩溃，暂时保留
- GPL-3.0 要求保留原作者署名，因此「鸣谢」页与仓库 `CREDITS.md` 保留三个项目的作者与协议，应用名与图标已换成 C优化

## 校验信息

- 包名 `com.copt.optimize`，版本 1.5.0（versionCode 7）
- 签名：项目自带 `copt-local.jks`
- 模块入口：`CoptEntry`、`dev.puitheme.StatusBarModule`、`dev.puitheme.C17Module`、`com.luckyzyx.luckytool.hook.Entry`