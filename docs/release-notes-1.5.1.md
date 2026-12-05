# C优化 1.5.1

1.5.0 把界面换成了 ONextBox 的组件体系，这一版是把它收干净。

## 修正

- C17 数值项按 `Float` 写入（宿主就是 `getFloat` 读的），读的时候兼容历史 `Int`，滑块按 0.1 吸附，小数项显示一位小数
- 分组分隔线改用行内的 `hasDividerBelow`，不再是另外插一条分割线，行距与 ONextBox 的设置页一致
- `applicationId com.copt.optimize` 的 `CoptApplication` 在 `core-lucky` 里，release 的 lint 会误报 `Instantiatable`，已按实际情况关掉该检查，两个构建类型都能出包
- release 的 `mergeDexRelease` 曾因 `androidx.navigation3` 被 coui 与外部 aar 各带一份而报重复类，现在在 app 侧排掉该 group，并让 coui 组件只经 `core-onext` 包装暴露

## 界面

- 主视觉卡：大圆角色块 + 应用名 + 版本号 + 三模块署名
- 搜索框、来源筛选胶囊、功能分组都走 ONextBox 的 `SettingsSection` / `SettingsGroup` / `SettingsToggleRow` / `SettingsCardRow`
- 搜索无结果时给空态提示
- 关于页重写：一段整合说明 + 三条鸣谢（LuckyTool / ONextBox / StatusC17）+ 许可与整合声明
- 桌面出现图标；LSPosed 仍按 `MODULE_SETTINGS` 打开同一个界面

## 仍未解决

- 无 ColorOS 真机：LSPosed 激活、设置页注入、各 Hook 实效、KSU 写入 `/data/adb/modules` 都只做到构建层与静态验证
- 三套上游界面代码仍编译在包内（`exported=false`、无入口），彻底剥离会牵动它们的资源与导航
- StatusC17 的颜色/字体/图片三类需要资源选择器，暂未提供编辑入口