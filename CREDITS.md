# CREDITS · 上游来源与许可

C优化（`com.copt.optimize`）是一个**整合工程**，代码来自以下三个以 GPL-3.0 发布的上游项目。
按 GPL-3.0 第 5 条要求，此处保留全部上游版权声明与修改说明。

## 上游项目

### 1. LuckyTool

- 作者：luckyzyx 及贡献者
- 仓库：https://github.com/luckyzyx/LuckyTool
- 许可：GPL-3.0
- 使用范围：系统框架、音量阶数、应用保活、核心破解等功能的 Hook 实现与设置项定义
- 修改：包名沿用 `com.luckyzyx.luckytool`，作为 `:core-lucky` 模块接入；移除更新检查、Telegram 跳转与外部链接

### 2. ONextBox

- 作者：MiToverG422 及贡献者
- 仓库：https://github.com/MiToverG422/ONextBox
- 许可：GPL-3.0
- 使用范围：COUI 界面体系（`third_party/coui`）、浏览器净化、控制中心玻璃质感等
- 修改：包名沿用 `com.mi.onextbox`，作为 `:core-onext` 模块接入；移除更新检查、Telegram、捐赠与作者个人页面跳转

### 3. Status C17

- 作者：aiingjie（GitHub: sanwu5）
- 仓库：https://github.com/SANWU5/c17-statusbar
- 许可：GPL-3.0-only（Copyright (C) 2026 aiingjie）
- 使用范围：状态栏定制、控制中心编辑、液态玻璃（`dev/puitheme/liquid`）、
  附属优化模块（`assets/performance-module`，模块 id `c17_performance`）
- 修改：包名沿用 `dev.puitheme`，作为 `:core-c17` 模块接入；移除反馈、捐赠、作者联系方式与外部链接

## 第三方组件

上游项目引用的第三方库（Jetpack Compose、Material 3、COUI、libxposed API、libsu、DexKit 等）
保留各自原有许可，本文件不改变其授权条款。详见各上游仓库的 `THIRD_PARTY_NOTICES.md`。

## 本工程的修改

- 新增统一外壳 `:app`（包名 `com.copt.optimize`）：整合三套功能的设置入口，按来源标注（L / O / C17）
- 取消桌面图标，改为注入 ColorOS 设置页的入口
- 对外部跳转、更新检查、捐赠入口做移除
- 其余功能实现改动记录在各模块的提交说明中

## 许可

本工程整体以 **GNU General Public License v3.0** 发布，完整条款见 [LICENSE](LICENSE)。
分发二进制时须同时提供对应源代码。