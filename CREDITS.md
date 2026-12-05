# 来源与版权归属

C优化 是对以下三个 GPL-3.0 项目的整合发行。代码版权归各上游作者所有，本项目只做合并、界面统一与去外部跳转处理。

## LuckyTool

- 模块内标注：`L`
- 作用域：系统框架、系统界面、桌面、应用增强
- 代码位置：`core-lucky/`
- 许可：GPL-3.0
- 说明：Hook 由 YukiHookAPI + libxposed 运行时承载，入口类 `com.luckyzyx.luckytool.hook.Entry` 由 KSP 生成。其内嵌的 LSPosed CorePatch 保留在 `org.lsposed.corepatch` 包，供其自身「核心破解」开关使用。
- 依赖的隐藏 API 桩：`hidden-api-stub/`（同源）

## ONextBox

- 模块内标注：`O`
- 作用域：SystemUI、设置、桌面等
- 代码位置：`core-onext/`
- 许可：GPL-3.0
- 说明：界面采用其 COUI 风格。其内嵌 CorePatch 为独立实现，为与 LuckyTool 版本共存已迁至 `org.lsposed.corepatchx` 包。COUI 组件源码位于 `third_party/coui/`。

## Status C17

- 模块内标注：`C17`
- 作用域：SystemUI、设置
- 代码位置：`core-c17/`
- 许可：GPL-3.0
- 说明：状态栏、控制中心、液态玻璃（`dev/puitheme/liquid/`）、胶囊与字体等实现均来自此项目；入口类 `dev.puitheme.StatusBarModule`、`dev.puitheme.C17Module`。可选附属 KSU 模块 `c17_performance` 保留在 `core-c17/src/main/assets/performance-module`，并以 `c17_performance.zip` 单独发布。

## 第三方组件

| 组件 | 许可 | 用途 |
| --- | --- | --- |
| COUI（`third_party/coui`） | 见各模块 LICENSE | ONextBox / C17 的界面组件 |
| AndroidLiquidGlass（Kyant0） | Apache-2.0 | C17 液态玻璃着色器实现 |
| libxposed API | Apache-2.0 | 模块加载接口 |
| YukiHookAPI / KavaRef | Apache-2.0 | LuckyTool 的 Hook 框架 |
| LSPosed CorePatch | GPL-2.0 | 安装校验绕过 |

整合版的界面修改：删除/置空了上游的「关于作者」「捐赠」「Telegram / QQ / GitHub」入口与其跳转链接，作者署名统一显示为「C优化项目组」。按要求未删除仓库内的版权与许可声明。