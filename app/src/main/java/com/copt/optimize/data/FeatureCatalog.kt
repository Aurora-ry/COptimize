package com.copt.optimize.data

/** 功能来源，用于界面标注与开源许可说明。 */
enum class FeatureSource(val label: String, val fullName: String, val license: String) {
    LUCKY("L", "LuckyTool", "GPL-3.0"),
    ONEXT("O", "ONextBox", "GPL-3.0"),
    C17("C17", "Status C17", "GPL-3.0"),
}

data class CoptFeature(
    val id: String,
    val title: String,
    val summary: String,
    val source: FeatureSource,
    val enabledByDefault: Boolean = false,
)

data class FeatureGroup(
    val title: String,
    val features: List<CoptFeature>,
)

/**
 * 整合版功能总览：每一项都标注了在三源中实际的实现归属（L / O / C17）。
 * 具体开关仍在各来源模块自己的页面里调整，此处用于统一索引与来源追溯。
 */
object FeatureCatalog {

    val groups: List<FeatureGroup> = listOf(
        FeatureGroup(
            title = "状态栏",
            features = listOf(
                CoptFeature("sb_clock_format", "时钟格式与双排时钟", "自定义时间格式、秒显示与双排布局", FeatureSource.C17),
                CoptFeature("sb_battery_icon", "电池图标与充电动画", "图标样式、内显电量与充电动效", FeatureSource.C17),
                CoptFeature("sb_icon_order", "状态栏图标顺序", "调整左右两侧图标的排列", FeatureSource.C17),
                CoptFeature("sb_native_notify_icon", "原生通知图标", "统一为 AOSP 通知小图标风格", FeatureSource.ONEXT),
                CoptFeature("sb_hide_roaming", "隐藏漫游与网络活动指示", "去掉信号旁的漫游标记与上下行箭头", FeatureSource.ONEXT),
                CoptFeature("sb_network_speed", "网速显示", "状态栏实时上下行速率", FeatureSource.LUCKY),
            ),
        ),
        FeatureGroup(
            title = "控制中心与通知",
            features = listOf(
                CoptFeature("cc_edit", "控制中心编辑增强", "磁贴行列、圆角、卡片尺寸可调", FeatureSource.C17),
                CoptFeature("cc_glass", "液态玻璃材质", "控制中心与通知面板的玻璃折射效果", FeatureSource.C17),
                CoptFeature("cc_hide_entries", "精简控制中心入口", "隐藏编辑开关、设置按钮与更多入口", FeatureSource.ONEXT),
                CoptFeature("cc_fluid_cloud", "流体云卡片统一材质", "统一流体云卡片配色与电量外显", FeatureSource.ONEXT),
                CoptFeature("notify_sections", "通知分类分区", "启用置顶与静默通知分区", FeatureSource.ONEXT),
            ),
        ),
        FeatureGroup(
            title = "外观与主题",
            features = listOf(
                CoptFeature("ui_capsule", "胶囊 / 灵动岛", "状态栏胶囊交互与动效", FeatureSource.C17),
                CoptFeature("ui_font", "字体与字重", "系统字体替换与字重微调", FeatureSource.C17),
                CoptFeature("ui_icon_shape", "图标形状与尺寸", "桌面图标形状、大小与圆角", FeatureSource.C17),
                CoptFeature("ui_wallpaper", "壁纸与主屏卡片", "主屏卡片背景与壁纸模糊", FeatureSource.C17),
                CoptFeature("ui_monet", "动态取色规范", "修正 SystemUI 的 Monet 取色规格", FeatureSource.ONEXT),
                CoptFeature("ui_native_power", "原生电源菜单", "替换为 AOSP 风格电源菜单", FeatureSource.ONEXT),
            ),
        ),
        FeatureGroup(
            title = "系统框架",
            features = listOf(
                CoptFeature("sys_corepatch", "核心破解", "降级安装、签名校验与 digest 绕过", FeatureSource.ONEXT),
                CoptFeature("sys_corepatch_l", "核心破解（L 侧开关）", "YukiHook 实现的一套等价补丁入口", FeatureSource.LUCKY),
                CoptFeature("sys_hidden_api", "放开隐藏 API", "允许系统应用访问隐藏接口", FeatureSource.ONEXT),
                CoptFeature("sys_multiapp", "应用双开增强", "解除双开数量与白名单限制", FeatureSource.LUCKY),
                CoptFeature("sys_external_storage", "外部存储访问", "恢复 Android/data 目录读写", FeatureSource.LUCKY),
                CoptFeature("sys_permission", "权限管理增强", "权限控制器与监控提示调整", FeatureSource.LUCKY),
                CoptFeature("sys_keep_alive", "后台保活", "减少后台应用被清理", FeatureSource.LUCKY),
                CoptFeature("sys_volume_steps", "音量阶数", "自定义媒体与通话音量级数", FeatureSource.LUCKY),
            ),
        ),
        FeatureGroup(
            title = "系统界面",
            features = listOf(
                CoptFeature("sysui_fingerprint", "指纹动效", "解锁动画与高亮样式", FeatureSource.LUCKY),
                CoptFeature("sysui_gesture", "手势与导航", "返回手势、侧滑与导航条行为", FeatureSource.LUCKY),
                CoptFeature("sysui_lockscreen", "锁屏定制", "锁屏时钟、通知与快捷入口", FeatureSource.LUCKY),
                CoptFeature("sysui_dialog", "系统弹窗样式", "统一系统对话框外观", FeatureSource.LUCKY),
                CoptFeature("sysui_autostart", "自启动管理", "自启动与关联启动控制", FeatureSource.LUCKY),
            ),
        ),
        FeatureGroup(
            title = "应用增强",
            features = listOf(
                CoptFeature("app_browser", "浏览器净化", "去除资讯流、广告与推荐位", FeatureSource.LUCKY),
                CoptFeature("app_gallery", "相册增强", "解锁隐藏相册与编辑能力", FeatureSource.LUCKY),
                CoptFeature("app_weather", "天气增强", "去除推广与冗余卡片", FeatureSource.LUCKY),
                CoptFeature("app_filemanager", "文件管理增强", "显示隐藏目录与高级操作", FeatureSource.LUCKY),
                CoptFeature("app_games", "游戏助手增强", "性能面板与免打扰选项", FeatureSource.LUCKY),
                CoptFeature("app_sidebar", "智能侧边栏", "扩展侧边栏应用与手势", FeatureSource.LUCKY),
                CoptFeature("app_themestore", "主题商店", "去除付费限制与推广", FeatureSource.LUCKY),
                CoptFeature("app_screenshot", "截图增强", "长截图与编辑入口调整", FeatureSource.LUCKY),
            ),
        ),
        FeatureGroup(
            title = "性能与显示",
            features = listOf(
                CoptFeature("perf_refresh", "全局高刷", "165Hz 极速刷新开关", FeatureSource.ONEXT),
                CoptFeature("perf_mode", "性能模式", "高性能与旁路供电策略", FeatureSource.LUCKY),
                CoptFeature("perf_permission_monitor", "恢复权限监控开关", "找回开发者选项里被隐藏的监控项", FeatureSource.ONEXT),
                CoptFeature("perf_cache_module", "SystemUI 性能缓存模块", "需另刷 c17_performance（KSU 模块）", FeatureSource.C17),
            ),
        ),
    )

    val all: List<CoptFeature> = groups.flatMap { it.features }
}