# C优化

把三个 ColorOS 优化类 LSPosed 模块的**功能**合并进一个 APK：**LuckyTool**、**ONextBox**、**Status C17**。
一套权限、一份功能列表、一个界面；入口注入 ColorOS 系统设置，桌面不出现图标。

- 包名 / applicationId：`com.copt.optimize`
- 版本：`1.2.0`（versionCode 3）
- 目标：ColorOS 16 / Android 16 起（minSdk 35，targetSdk 37，arm64-v8a）

## 这一版的形态

不再是「三个模块各带一套界面、外壳只做入口」。功能列表由一份统一目录驱动：

- **700+ 项功能在同一个列表里**，按来源（LuckyTool / ONextBox / StatusC17）和生效范围（状态栏、桌面、电池、系统框架……）分组，可搜索键名。
- **没有嵌套 app**：进入 C优化 后不会再跳进 LuckyTool、ONextBox、StatusC17 的界面。
- **配置写到各模块原本的键**：界面是新的，键名与偏好文件保持上游原样，宿主 Hook 不需要改逻辑就能读到，因此开关立刻生效。
- **权限只有一份**：LSPosed 里只有 `com.copt.optimize` 一个模块，root 只授权给它。

## 功能目录从哪里来

| 来源 | 目录 | 数量 |
| --- | --- | --- |
| LuckyTool | 解析其页面 DSL（`switch` / `list` / `slider`），导出键、类型、默认值、作用包；`key = KEY_X` 这种常量键按文件内的 `const val` 还原 | 484 |
| ONextBox | 解析 `ColorOs16FeatureRegistry`，取 id、标题资源、作用包 | 207 |
| StatusC17 | 运行时读取其 `SettingsCatalog.allItems()`（公开 API），标题、类型、取值范围都取上游定义 | 运行时 |

LuckyTool 与 ONextBox 的目录在构建前由 `docs/gen-catalog.ps1` 生成到 `app/src/main/assets/copt_catalog.json`；C17 不预生成，避免与上游定义漂移。

## 界面

- 启动动画：渐变圆徽 + 「C优化」+ 一行说明这是三个模块的整合；进首页后顶部是一张 ONextBox 风格的大色块主视觉卡。
- 主列表：搜索框、来源筛选、按「来源 · 作用范围」分组；分组与行样式直接用 ONextBox 的 `SettingsSection` / `SettingsGroup` / `SettingsToggleRow` / `SettingsCardRow`，主题走它的 `COUITheme` + ColorOS 17 样式，分隔线用行内 `hasDividerBelow`。
- 开关：写回对应模块偏好并 `commit()`，宿主进程下一次读取即生效。
- 关于页：整合说明、三条鸣谢（三个上游项目、作者、许可证）、许可与整合声明。

## 入口

桌面有图标可直接打开；同时也注册 LSPosed 的 `MODULE_SETTINGS` 类别，在 LSPosed 里点设置进同一个界面。`CoptEntry` hook `com.android.settings.homepage.TopLevelSettings#onCreatePreferences`，在设置首页插入「C优化」条目进入本应用；同时拦截本进程内对 http / https / tg / mailto / market 等外部链接的跳转。

## 重名功能怎么处理

三套模块有 21 组功能是同一件事（例如「禁用 APK 签名验证」「移除充电完成通知」）。这类条目在列表里只出现一行，副标题标出来源（`LuckyTool + ONextBox`），开关状态取「任一来源已开启」，拨动时同时写进两边各自的偏好键，不需要再分辨该用哪一个模块。

控制中心编辑、液态玻璃这类重交互界面不搬进列表，保留在应用内部（模块页 → 控制中心与液态玻璃编辑）；改完开关可在同一页一键重启系统界面。
## 交互与模块安装

- 开关型条目直接切换；下拉型（Lucky `list` / C17 `options`）弹出单选项；数值型（Lucky `slider` / C17 `numeric`）弹出滑块；文本型弹出输入框。改动立刻写回对应模块的偏好。
- 「模块」页装的是 StatusC17 随包带的那个 KernelSU / APatch 附属模块（`core-c17` 的 `assets/performance-module`，模块 id `c17_performance`，显示名已改成「C优化 性能模块」）。安装、重装、移除、立即优化都调 `RootPerformanceModule.submit(...)`：它把资产打成 zip，用 root 解到 `/data/adb/modules/c17_performance`，顺手清掉旧的 `c17_resident_cache`，重启后由模块自己的 `service.sh` 接管。模块本体只有一份，不会出现「APK 里一份、模块目录里一份」版本对不上的情况。

## 构建

```powershell
$env:JAVA_HOME='D:\AndroidDev\jdk-21'
$env:ANDROID_HOME='D:\AndroidDev\Sdk'
.\gradlew.bat :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`。

重新生成功能目录：

```powershell
.\docs\parse-lucky.ps1   # 解析 LuckyTool 页面 DSL
.\docs\gen-catalog.ps1   # 生成 assets/copt_catalog.json
```

## 许可证

GPL-3.0。上游归属见 [CREDITS.md](CREDITS.md)。