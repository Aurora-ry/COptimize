# C优化

把三个 ColorOS 优化类 LSPosed 模块整合进一个 APK：**LuckyTool（L）**、**ONextBox（O）**、**Status C17（C17）**。
界面统一采用 ONextBox 的 COUI 风格，入口注入到 ColorOS 系统设置，桌面不出现图标。

- 包名 / applicationId：`com.copt.optimize`
- 版本：`1.1.0`（versionCode 2）
- 最低支持：ColorOS 12 / Android 12（minSdk 35，targetSdk 37，arm64-v8a）

## 已实现

**三源同包共存**：三个上游以独立 library 模块接入（`:core-lucky`、`:core-onext`、`:core-c17`），各自保留资源命名空间与 Hook 实现，通过 `META-INF/xposed/java_init.list` 注册四个入口：

```
com.copt.optimize.lsp.CoptEntry      # 本工程：设置页入口注入 + 外链拦截
dev.puitheme.StatusBarModule         # C17
dev.puitheme.C17Module               # C17
com.luckyzyx.luckytool.hook.Entry    # LuckyTool（YukiHook KSP 生成）
```

**一个 Application**：`com.copt.optimize.CoptApplication` 继承 LuckyTool 的 `ModuleApplication`，再串行初始化 ONextBox 的诊断、日志与偏好同步。

**无桌面图标**：三个上游的 `LAUNCHER` activity-alias 全部删除，改为由 ColorOS 设置首页注入的「C优化」条目进入；`CoptEntry` 通过 hook `TopLevelSettings#onCreatePreferences` 反射插入 `Preference`。

**清空对外跳转**：`openUrl(...)` 与 `*_URL` 常量中的 GitHub / Telegram / QQ 群 / 爱发电链接被置空，并在 `CoptEntry` 里加了进程级拦截（`Activity#startActivity`），`http/https/tg/mailto/market` 等隐式跳转一律丢弃。

**功能来源标注**：`FeatureCatalog` 把 40 项功能按「状态栏 / 控制中心 / 外观 / 系统框架 / 系统界面 / 应用增强 / 性能」分组，每项带 `L` `O` `C17` 角标，可直接看到该功能来自哪个上游。

## 冲突处理记录

| 冲突 | 处理 |
| --- | --- |
| COUI 命名空间重复（本地源码 vs Maven 1.1.0） | 统一改用本地 `third_party/coui` 八个子模块，C17 改依赖本地项目 |
| 三份 `<application android:name>` | 合成 `CoptApplication`，`tools:replace` 覆盖 |
| `allowBackup` / `roundIcon` / `hasFragileUserData` | 外壳清单 `tools:replace` 显式接管 |
| KSP 生成的 `META-INF/xposed/*` 与外壳重复 | 库模块侧排除，只保留外壳一份 |
| 两份 `androidx.core.content.FileProvider` 节点 | ONextBox 改用 `com.copt.optimize.CompatFileProvider` 子类 |
| **两份内嵌 CorePatch（20 个同名类）** | ONextBox 那份迁到 `org.lsposed.corepatchx`，两份互不覆盖，各自开关独立 |
| 169 个双方同时 Hook 的系统类 | 由各模块自己的偏好开关控制，默认全关；同一功能不会双开 |

## 安装

1. 安装 `COptimize_v1.1.0.apk`，在 LSPosed 里勾选作用域（`scope.list` 已内置 14 项）。
2. 重启系统；打开「设置」→ 首屏会多一项 **C优化**（无桌面图标）。
3. 三项内容各自从入口卡片进入：状态栏与下拉（C17）、系统工具箱（O）、系统框架（L）。
4. 可选：`c17_performance.zip` 是 C17 打包的 SystemUI 性能缓存模块，**需要用 KernelSU / Magisk 在手机上刷入**，不是装在电脑上。

## 构建

```powershell
$env:JAVA_HOME='<JDK21>'
$env:ANDROID_HOME='<Android SDK>'
.\gradlew.bat :app:assembleDebug
```

- AGP 9.1.0 / Gradle 9.9.2 / Kotlin 2.4.10 / JDK 21 / compileSdk 37.1
- NDK ABI 只保留 `arm64-v8a`

## 目录

```
app/                外壳：入口 UI、设置页注入、外链拦截
core-lucky/         LuckyTool 源码（library）
core-onext/         ONextBox 源码（library）
core-c17/           Status C17 源码（library）
hidden-api-stub/    LuckyTool 需要的隐藏 API 桩
third_party/coui/   COUI 组件源码（8 个子模块）
docs/               冲突审计与整合说明
```

## 许可证

三个上游均为 GPL-3.0，本项目同样以 **GPL-3.0** 分发，全文见 `LICENSE`，来源与版权归属见 `CREDITS.md`。
界面上的作者页、捐赠入口、社群跳转已移除，但 GPL 要求的版权与许可声明必须保留在仓库中。