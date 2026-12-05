# C优化

面向 ColorOS 的系统优化整合模块，把三个 GPL-3.0 上游项目合并为一个 LSPosed 模块。

- 适用：ColorOS 17（OPPO / 一加 / realme），需 Root + LSPosed（Modern Xposed API 101+）
- 形态：单个 APK，**无桌面图标**，入口在系统设置内
- 框架：libxposed API 102，多入口注册

## 来源

| 标记 | 上游 |
|---|---|
| L | [LuckyTool](https://github.com/luckyzyx/LuckyTool) |
| O | [ONextBox](https://github.com/MiToverG422/ONextBox) |
| C17 | [Status C17](https://github.com/SANWU5/c17-statusbar) |

设置界面中每个功能项都带来源角标，完整版权与许可见 [CREDITS.md](CREDITS.md)。

## 构建

```powershell
# 环境：JDK 21、Android SDK 37（compileSdk 37.1）
.\gradlew.bat :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

首次构建需联网下载依赖。Gradle 发行版使用腾讯镜像（见 `gradle/wrapper/gradle-wrapper.properties`），
如需官方源可自行改回 `services.gradle.org`。

签名：本地开发使用 `app/copt-local.jks`（仅供调试安装）；发布请自行替换签名配置。

## 目录

```
app/                     统一外壳：设置界面、来源标注、入口
docs/冲突与整合报告.md     三工程冲突审计（类名/Hook 目标/资源/版本）
CREDITS.md               上游来源与 GPL 合规声明
```

## 状态

- [x] 工程骨架、libxposed 入口、无图标配置、来源标注界面
- [x] 三工程源码冲突审计
- [ ] CorePatch 重复类去重
- [ ] 169 个重合 Hook 目标的方法级仲裁
- [ ] 三套设置界面统一到 COUI 外壳
- [ ] 设置页注入式入口
- [ ] 附属模块 `c17_performance` 随版本分发

## 许可

GPL-3.0，见 [LICENSE](LICENSE)。