# C优化 v1.7.1

这一版修的是「功能没少写，但根本跑不到」的问题：作用域清单只有 15 个包，被 LSPosed 挡在外面。

## 作用域

- 之前 `scope.list` 只有 15 项，LSPosed 里能勾选的应用就那么几个，三个模块在其余应用里的 Hook 全部落空。
- 现在按上游合并成 **92 项**：
  - LuckyTool 的 `@YukiHookLibXposedEntry(scope = [...])` 72 项 + `loadApp(...)` 的全部 60 个目标包；
  - ONextBox 的 52 项；
  - StatusC17 的 `com.android.systemui`；
  - 以及本应用自己的 `com.copt.optimize`（设置页入口与内链拦截要在本进程生效）。
- 合并去重后写进 APK 的 `META-INF/xposed/scope.list`，已核对包内为 92 行。

## 更新后要做的事

1. 覆盖安装；
2. 进 LSPosed → 模块 → C优化 → 作用域，重新勾选（新装才会带出完整清单），建议全选；
3. 重启手机或重启系统界面。

## 其余

- 版本号 1.7.1（versionCode 12）。
- 界面与功能条目与 1.7.0 一致：引导、功能/首页/关于三页、分类图标、C17 取色、极暗模式。